package com.teach.teach.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.teach.teach.common.RC;
import com.teach.teach.dto.SubjectDTO.SubjectDTO;
import com.teach.teach.entity.Subject;
import com.teach.teach.exception.BusinessException;
import com.teach.teach.mapper.SubjectMapper;
import com.teach.teach.service.SubjectService;
import com.teach.teach.utils.JsonUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.teach.teach.dto.SubjectDTO.SubjectQueryDTO;
import com.teach.teach.vo.SubjectVO;
import org.springframework.beans.BeanUtils;
import org.springframework.util.StringUtils;

/**
 * 学科管理服务实现类
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class SubjectServiceImpl extends ServiceImpl<SubjectMapper, Subject> implements SubjectService {
    private final RedisTemplate<String,Object> redisTemplate;
    private final RabbitTemplate rabbitTemplate;
    private final RedissonClient redissonClient;;
    private final SubjectMapper subjectMapper;
    private static final String SUBJECT_CACHE_KEY = "cache:subject:list:active:v2";
    private static final String SUBJECT_LOCK_KEY = "lock:subject:operation";

    @Override
    public Page<SubjectVO> getPage(SubjectQueryDTO queryDTO) {
        Page<Subject> page = new Page<>(queryDTO.getPage(), queryDTO.getSize());
        LambdaQueryWrapper<Subject> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(queryDTO.getKeyword())) {
            String keyword = queryDTO.getKeyword();
            wrapper.and(w -> w.like(Subject::getSubjectName, keyword)
                    .or().like(Subject::getSubjectCode, keyword)
                    .or().like(Subject::getDescription, keyword));
        }
        wrapper.orderByDesc(Subject::getCreatedAt);

        Page<Subject> subjectPage = this.page(page, wrapper);
        
        Page<SubjectVO> voPage = new Page<>();
        BeanUtils.copyProperties(subjectPage, voPage, "records");
        voPage.setRecords(subjectPage.getRecords().stream().map(this::convertToVO).collect(Collectors.toList()));
        
        return voPage;
    }

    private SubjectVO convertToVO(Subject subject) {
        SubjectVO vo = new SubjectVO();
        BeanUtils.copyProperties(subject, vo);
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteSubject(Long id) {
        if (id == null) {
            throw new BusinessException(RC.PARAM_ERROR);
        }
        this.removeById(id);
        clearSubjectCache();
    }

    /**
     * 创建新学科
     *
     * @param dto
     * @return
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createSubject(SubjectDTO dto) {
        //1.参数校验
        if (dto==null){
            throw new BusinessException(RC.PARAM_ERROR.getCode(),"传入学科参数为空");
        }

        //2.业务唯一性检验
        long count = this.count(new LambdaQueryWrapper<Subject>().eq(Subject::getSubjectCode, dto.subjectCode()));

        if(count>0){
            throw new BusinessException(RC.SUBJECT_CODE_DUPLICATE);
        }


        Subject subject = Subject.builder()
                .subjectName(dto.subjectName())
                .subjectCode(dto.subjectCode())
                .description(dto.description())
                .build();
        this.save(subject);
        clearSubjectCache();
        log.info("成功创建学科: {}, ID: {}", subject.getSubjectCode(), subject.getId());
        return subject.getId();
    }

    /**
     * 更新学科信息
     * @param id
     * @param dto
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateSubject(Long id, SubjectDTO dto) {
        if(id==null||id<=0||dto==null){
            throw new BusinessException(RC.PARAM_ERROR.getCode(),"更新学科信息参数错误");
        }
        Subject existingSubject = this.getById(id);
        if(existingSubject==null){
            throw new BusinessException(RC.SUBJECT_NOT_EXISTING);
        }
        if(!existingSubject.getSubjectCode().equals(dto.subjectCode())){
            long count = this.count(new LambdaQueryWrapper<Subject>().eq(Subject::getSubjectCode, dto.subjectCode()));
            if(count>0){
                throw new BusinessException(RC.SUBJECT_CODE_DUPLICATE);
            }
        }
        existingSubject.setSubjectName(dto.subjectName());
        existingSubject.setSubjectCode(dto.subjectCode());
        existingSubject.setDescription(dto.description());

        this.updateById(existingSubject);
        clearSubjectCache();
    }



    /**
     * 根据 code获取学科
     *
     * @param code
     * @return
     */
    @Override
    public SubjectDTO getSubjectByCode(String code) {
        Subject subject = this.getOne(new LambdaQueryWrapper<Subject>().eq(Subject::getSubjectCode, code));
        if (subject == null) {
            throw new BusinessException(RC.SUBJECT_NOT_EXISTING);
        }
        return new SubjectDTO(subject.getId(), subject.getSubjectName(), subject.getSubjectCode(), subject.getDescription());
    }

    /**
     * 获取所有活跃学科
     *
     * @return
     */
    @Override
    public List<SubjectDTO> listActiveSubjectWithCache() {
        // 1. 尝试从缓存获取
        String cacheData = (String) redisTemplate.opsForValue().get(SUBJECT_CACHE_KEY);
        if (cacheData != null) {
            log.info("从缓存中获取学科列表成功");
            return JsonUtil.parseList(cacheData, SubjectDTO.class);
        }
        //2.缓存击穿保护
        RLock lock = redissonClient.getLock(SUBJECT_LOCK_KEY);
        try{
            if(lock.tryLock(10,5, TimeUnit.SECONDS)){
                cacheData =(String)redisTemplate.opsForValue().get(SUBJECT_CACHE_KEY);
                if(cacheData!=null){
                    log.info("从缓存中获取学科列表成功");
                    return JsonUtil.parseList(cacheData,SubjectDTO.class);
                }
                log.info("从缓存中获取学科列表失败，从数据库中获取");
                // 4. 查询数据库
                List<SubjectDTO> list = this.list().stream()
                        .map(s -> new SubjectDTO(s.getId(), s.getSubjectName(), s.getSubjectCode(), s.getDescription()))
                        .collect(Collectors.toList());

                // 5. 写入缓存 (12小时过期)
                redisTemplate.opsForValue().set(SUBJECT_CACHE_KEY, JsonUtil.toJSONString(list), 12, TimeUnit.HOURS);
                return list;

            }

        }catch (InterruptedException e) {
            throw new RuntimeException(e);
        }finally {
            if (lock.isHeldByCurrentThread()) {
                lock.unlock();
            }
        }
        return List.of();
    }

    /**
     * 删除学科相关缓存
     */
    @Override
    public void clearSubjectCache() {
        redisTemplate.delete(SUBJECT_CACHE_KEY);
    }
}
