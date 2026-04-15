package com.teach.teach.controller;


import com.teach.teach.common.R;
import com.teach.teach.dto.SubjectDTO.SubjectDTO;
import com.teach.teach.service.SubjectService;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.teach.teach.dto.SubjectDTO.SubjectQueryDTO;
import com.teach.teach.vo.SubjectVO;

@RestController
@RequestMapping("/api/subjects")
@Slf4j
@RequiredArgsConstructor
public class SubjectController {
    private final SubjectService subjectService;

    /**
     * 分页查询学科（管理员）
     */
    @PostMapping("/page")
    @PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN')")
    @Schema(description = "分页查询学科")
    public R<Page<SubjectVO>> getSubjectPage(@RequestBody SubjectQueryDTO queryDTO) {
        return R.success(subjectService.getPage(queryDTO));
    }

    /**
     * 获取所有活跃学科
     */
    @GetMapping("/active")
    @Schema(description = "获取所有学科")
    public R<List<SubjectDTO>> listActiveSubject(){
        log.info("获取学科列表");
        List<SubjectDTO> subjects = subjectService.listActiveSubjectWithCache();
        return R.success(subjects);
    }

    /**
     * 根据学科代码代码获取学科详情
     */
    @GetMapping("/code/{code}")
    @Schema(description = "根据学科代码代码获取学科详情")
    public R<SubjectDTO> getByCode(@PathVariable String code){
        log.info("通过学科代码获取学科详情");
        SubjectDTO subject = subjectService.getSubjectByCode(code);
        return R.success(subject);
    }

    /**
     * 创建学科
     */
    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN')")
    public R<Long> createSubject(@Valid @RequestBody SubjectDTO dto){
        Long id = subjectService.createSubject(dto);
        return R.success("学科创建成功",id);
    }

    /**
     * 更新学科
     * @param id
     * @param dto
     * @return
     */
    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN')")
    public R<Void> updateSubject(@PathVariable Long id,
                                 @Valid @RequestBody SubjectDTO dto){
        log.info("更新学科请求--");
        subjectService.updateSubject(id,dto);
        return R.success("学科更新成功",null);
    }

    /**
     * 删除学科
     */
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN')")
    public R<Void> deleteSubject(@PathVariable Long id){
        subjectService.deleteSubject(id);
        return R.success("学科删除成功", null);
    }

}

