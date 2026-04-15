# 学科层（Subject Layer）Controller 设计与实现指南

## 1. 概述
`SubjectController` 作为学科管理模块的 API 入口，负责处理外部 HTTP 请求并将其转发至 `SubjectService`。本模块遵循 RESTful 风格设计，并集成 Spring Security 的方法级安全校验（Method Security），确保不同角色（STUDENT, TEACHER, ADMIN, SUPER_ADMIN）拥有正确的操作权限。

## 2. 接口设计矩阵

| 接口描述 | 请求方式 | 路径 | 权限要求 | 备注 |
| :--- | :--- | :--- | :--- | :--- |
| 获取所有活跃学科 | GET | `/api/subjects/active` | `authenticated` | 带缓存查询，全角色开放 |
| 获取特定学科详情 | GET | `/api/subjects/code/{code}` | `authenticated` | 通过学科代码查询 |
| 创建新学科 | POST | `/api/subjects` | `hasAnyRole('ADMIN', 'SUPER_ADMIN')` | 仅限管理员以上权限 |
| 更新学科信息 | PUT | `/api/subjects/{id}` | `hasAnyRole('ADMIN', 'SUPER_ADMIN')` | 仅限管理员以上权限 |
| 逻辑删除学科 | DELETE | `/api/subjects/{id}` | `hasAnyRole('ADMIN', 'SUPER_ADMIN')` | 需执行关联性检查 |

---

## 3. SubjectController 完整实现代码

以下是 `SubjectController` 的实现参考，代码中统一使用 `R` 类返回结果，并利用 `SubjectDTO` 进行参数传输。

```java
package com.teach.teach.controller;

import com.teach.teach.common.R;
import com.teach.teach.dto.SubjectDTO.SubjectDTO;
import com.teach.teach.service.SubjectService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 学科管理控制器
 */
@RestController
@RequestMapping("/api/subjects")
@RequiredArgsConstructor
public class SubjectController {

    private final SubjectService subjectService;

    /**
     * 获取所有活跃学科（列表展示）
     * 场景：用户观看视频或选择练习题时展示学科列表
     */
    @GetMapping("/active")
    public R<List<SubjectDTO>> listActiveSubjects() {
        List<SubjectDTO> subjects = subjectService.listActiveSubjectsWithCache();
        return R.success(subjects);
    }

    /**
     * 根据代码获取学科详情
     */
    @GetMapping("/code/{code}")
    public R<SubjectDTO> getByCode(@PathVariable String code) {
        SubjectDTO subject = subjectService.getSubjectByCode(code);
        return R.success(subject);
    }

    /**
     * 创建学科
     * 权限：仅管理员及以上
     */
    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    public R<Long> createSubject(@Valid @RequestBody SubjectDTO dto) {
        Long id = subjectService.createSubject(dto);
        return R.success("学科创建成功", id);
    }

    /**
     * 更新学科
     * 权限：仅管理员及以上
     */
    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    public R<Void> updateSubject(@PathVariable Long id, @Valid @RequestBody SubjectDTO dto) {
        subjectService.updateSubject(id, dto);
        return R.success("学科更新成功", null);
    }

    /**
     * 删除学科（逻辑删除）
     * 权限：仅管理员及以上
     */
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    public R<Void> deleteSubject(@PathVariable Long id) {
        subjectService.deleteSubject(id);
        return R.success("学科删除成功", null);
    }
}
```

---

## 4. 设计关键点说明

### 4.1 权限控制策略
*   **读取操作 (`GET`)**: 设定为 `anyRequest().authenticated()`（在 `SecurityConfig` 中全局配置），意味着只要登录用户即可查看学科。这符合“用户自主学习”和“资源共享”的 V2 需求。
*   **写入操作 (`POST/PUT/DELETE`)**: 使用 `@PreAuthorize` 显式限定为 `ADMIN` 或 `SUPER_ADMIN`。普通学生和教师用户仅能消费学科内容，不能修改学科定义。

### 4.2 数据验证
*   使用 `@Valid` 注解配合 `SubjectDTO` 中的校验规则（如 `@NotBlank`），确保进入 Service 层的数据是合规的。

### 4.3 统一响应
*   所有接口均返回 `R<T>`，包含 `code`、`message`、`data` 和 `timestamp`，方便前端统一处理响应。

### 4.4 缓存联动
*   Controller 层不直接操作缓存，而是通过调用 Service 层带有缓存逻辑的方法（如 `listActiveSubjectsWithCache`）来实现高性能数据读取。

## 5. 前端集成建议
*   **缓存建议**: 前端在调用 `/api/subjects/active` 后，可将学科列表缓存在本地（如 Vuex 或 Pinia），直到页面刷新或用户重新进入模块，以减少不必要的 API 调用。
*   **错误处理**: 当前端收到非 200 状态码时，应根据 `R` 返回的 `message` 展示 Toast 提示。
