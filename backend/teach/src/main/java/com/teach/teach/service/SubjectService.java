package com.teach.teach.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.teach.teach.dto.SubjectDTO.SubjectDTO;
import com.teach.teach.entity.Subject;

import java.util.List;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.teach.teach.dto.SubjectDTO.SubjectQueryDTO;
import com.teach.teach.vo.SubjectVO;

/**
 * 学科管理服务接口
 */
public interface SubjectService extends IService<Subject> {

    /**
     * 分页查询学科
     */
    Page<SubjectVO> getPage(SubjectQueryDTO queryDTO);

    /**
     * 创建新学科
     * @param dto
     * @return
     */
    Long createSubject(SubjectDTO dto);

    /**
     *
     * @param id
     * @param dto
     */
    void updateSubject(Long id, SubjectDTO dto);

    /**
     * 删除学科
     * @param id
     */
    void deleteSubject(Long id);

    /**
     * 根据 code获取学科
     * @param code
     * @return
     */
    SubjectDTO getSubjectByCode(String code);


    /**
     * 获取所有活跃学科
     * @return
     */
    List<SubjectDTO> listActiveSubjectWithCache();


    /**
     * 抢出学科相关缓存
     */
    void clearSubjectCache();



}
