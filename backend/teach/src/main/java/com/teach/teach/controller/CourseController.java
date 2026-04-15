package com.teach.teach.controller;


import com.baomidou.mybatisplus.core.metadata.IPage;
import com.teach.teach.common.R;
import com.teach.teach.common.RC;
import com.teach.teach.dto.CourseDTO;
import com.teach.teach.dto.CourseDTO.*;
import com.teach.teach.dto.VO.CourseEpisodeVO;
import com.teach.teach.dto.VO.CourseVO;
import com.teach.teach.entity.CourseEpisode;
import com.teach.teach.exception.BusinessException;
import com.teach.teach.security.SecurityUser;
import com.teach.teach.service.CourseEnrollmentService;
import com.teach.teach.service.CourseService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/courses")
@RequiredArgsConstructor
@Tag(name = "课程管理",description = "课程的创建，修改，查询，发布等操作")
public class CourseController {
    private static final String LOG_PREFIX = "[CourseController]: ";
    private final CourseService courseService;

    @PostMapping
    @PreAuthorize("hasAnyRole('TEACHER','ADMIN','SUPER_ADMIN')")
    @Operation(summary = "创建课程",description = "教师或者管理员创建课程")
    public R<CourseVO> createCourse(@Valid @RequestBody CourseCreateDTO dto){
        Long userId = getCurrentUserId();
        log.info("{} 用户 {} 创建课程", LOG_PREFIX, userId);
        CourseVO course = courseService.createCourse(dto, userId);
        return R.success("课程创建成功",course);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('TEACHER','ADMIN','SUPER_ADMIN')")
    @Operation(summary = "更新课程",description = "更新课程信息")
    public R<CourseVO> updateCourse(@PathVariable Long id,
                                @Valid @RequestBody CourseUpdateDTO dto){
        Long userId = getCurrentUserId();
        CourseVO vo = courseService.updateCourse(id, dto, userId);
        log.info("{} 用户 {} 更新课程", LOG_PREFIX, userId);
        return R.success("课程更新成功",vo);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('TEACHER','ADMIN','SUPER_ADMIN')")
    @Operation(summary = "删除课程",description = "删除课程")
    public R<Void> deleteCourse(@PathVariable Long id){
        Long userId = getCurrentUserId();
        log.info("{} 用户{}删除课程",LOG_PREFIX,userId);
        courseService.deleteCourse(id,userId);
        return R.success("课程删除成功",null);
    }

    @GetMapping("/{id}")
    @Operation(summary = "获取课程详情", description = "根据用户角色校验访问权限：教师只能看自己的课程，学生需选课申请通过，管理员可看所有")
    public R<CourseVO> getCourseDetail(@PathVariable Long id){
        Long userId = getCurrentUserId();
        CourseVO courseDetail = courseService.getCourseDetail(id,userId);
        return R.success(courseDetail);
    }

    @GetMapping
    @Operation(summary = "分页查询课程列表")
    public R<IPage<CourseVO>>pageCourses(CourseQueryDTO query){
        IPage<CourseVO> courseVOIPage = courseService.pageCourses(query);
        return R.success(courseVOIPage);
    }

    @PutMapping("/{id}/publish")
    @PreAuthorize("hasAnyRole('TEACHER','ADMIN','SUPER_ADMIN')")
    @Operation(summary = "发布课程")
    public R<Void> publishCourse(@PathVariable Long id){
        Long userId = getCurrentUserId();
        courseService.publishCourse(id,userId);
        log.info("{} 用户{}发布课程",LOG_PREFIX,userId);
        return R.success("课程发布成功",null);
    }

    @PutMapping("/{id}/archive")
    @PreAuthorize("hasAnyRole('TEACHER','ADMIN','SUPER_ADMIN')")
    @Operation(summary = "归档课程")
    public R<Void> archiveCourse(@PathVariable Long id) {
        courseService.archiveCourse(id, getCurrentUserId());
        return R.success("课程归档成功", null);
    }

    @PostMapping("/{courseId}/episodes")
    @PreAuthorize("hasAnyRole('TEACHER','ADMIN','SUPER_ADMIN')")
    @Operation(summary = "添加集数")
    public R<CourseEpisodeVO> addEpisodeId(
            @PathVariable Long courseId,
            @Valid @RequestBody EpisodeAddDTO dto
            ){
        Long userId = getCurrentUserId();
        CourseEpisodeVO vo = courseService.addEpisode(courseId, dto, userId);
        return R.success("添加成功", vo);
    }

    @DeleteMapping("/{courseId}/episodes/{episodeId}")
    @PreAuthorize("hasAnyRole('TEACHER','ADMIN','SUPER_ADMIN')")
    @Operation(summary = "删除集数")
    public R<Void> removeEpisode(
            @PathVariable Long courseId,
            @PathVariable Long episodeId
    ){
        Long userId = getCurrentUserId();
        courseService.removeEpisode(courseId,episodeId,userId);
        return R.success("删除成功", null);
    }

    @PutMapping("/{courseId}/episodes/{episodeId}")
    @PreAuthorize("hasAnyRole('TEACHER','ADMIN','SUPER_ADMIN')")
    @Operation(summary = "更新集数信息")
    public R<CourseEpisodeVO> updateEpisode(
            @PathVariable Long courseId,
            @PathVariable Long episodeId,
            @Valid @RequestBody EpisodeUpdateDTO dto
    ) {
        Long userId = getCurrentUserId();
        CourseEpisodeVO vo = courseService.updateEpisode(courseId, episodeId, dto, userId);
        return R.success("更新成功",vo);
    }

    @GetMapping("/{courseId}/episodes")
    @Operation(summary = "获取课程集数列表")
    public R<List<CourseEpisodeVO>> getEpisodes(@PathVariable Long courseId) {
        List<CourseEpisodeVO> episodes = courseService.getEpisodes(courseId);
        return R.success(episodes);
    }

    @GetMapping("/{courseId}/episodes/{episodeId}")
    @Operation(summary = "获取单集详情", description = "懒加载：仅在用户点击某一集时获取完整视频信息（含 videoUrl）")
    public R<CourseEpisodeVO> getEpisodeDetail(
            @PathVariable Long courseId,
            @PathVariable Long episodeId
    ) {
        Long userId = getCurrentUserId();
        CourseEpisodeVO vo = courseService.getEpisodeDetail(courseId, episodeId, userId);
        return R.success(vo);
    }

    //私有方法
    private Long getCurrentUserId(){
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof SecurityUser) {
            SecurityUser securityUser = (SecurityUser) authentication.getPrincipal();
            return securityUser.getUser().getId();
        }
        throw new BusinessException(RC.USER_NOT_LOGIN);
    }
}