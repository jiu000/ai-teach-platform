-- 创建数据库
CREATE DATABASE IF NOT EXISTS `ai_teach_platform`
DEFAULT CHARACTER SET utf8mb4
DEFAULT COLLATE utf8mb4_unicode_ci;

USE `ai_teach_platform`;

-- 设置时区
SET time_zone = '+08:00';

-- 1. 用户表 (使用软删除)
CREATE TABLE `user` (
                        `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '用户ID，主键',
                        `username` VARCHAR(50) NOT NULL COMMENT '用户名，唯一标识',
                        `email` VARCHAR(100) NOT NULL COMMENT '邮箱，用于登录和通知',
                        `phone` VARCHAR(20) COMMENT '手机号',
                        `password_hash` VARCHAR(255) NOT NULL COMMENT '加密后的密码',
                        `real_name` VARCHAR(50) NOT NULL COMMENT '真实姓名',
                        `avatar_url` VARCHAR(500) COMMENT '头像URL地址',
                        `user_type` ENUM('STUDENT', 'TEACHER', 'ADMIN', 'SUPER_ADMIN') NOT NULL DEFAULT 'STUDENT' COMMENT '用户类型',
                        `status` ENUM('ACTIVE', 'INACTIVE', 'SUSPENDED') NOT NULL DEFAULT 'ACTIVE' COMMENT '账户状态',
                        `last_login_at` DATETIME COMMENT '最后登录时间',
                        `last_login_ip` VARCHAR(45) COMMENT '最后登录IP地址',
                        `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '记录创建时间',
                        `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '记录最后更新时间',
                        `deleted_at` DATETIME COMMENT '软删除时间，NULL表示未删除',
                        `deleted_by` BIGINT UNSIGNED COMMENT '执行软删除操作的用户ID',
                        PRIMARY KEY (`id`),
                        UNIQUE KEY `uk_username_deleted` (`username`, `deleted_at`),
                        UNIQUE KEY `uk_email_deleted` (`email`, `deleted_at`),
                        KEY `idx_user_type_status` (`user_type`, `status`),
                        KEY `idx_created_at` (`created_at`),
                        KEY `idx_deleted_at` (`deleted_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户信息表';

-- 2. 角色表
CREATE TABLE `role` (
                        `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '角色ID',
                        `role_code` VARCHAR(50) NOT NULL COMMENT '角色代码，如ROLE_STUDENT',
                        `role_name` VARCHAR(100) NOT NULL COMMENT '角色显示名称',
                        `description` VARCHAR(500) COMMENT '角色描述',
                        `is_system` TINYINT(1) NOT NULL DEFAULT 0 COMMENT '是否为系统内置角色，1=是，0=否',
                        `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
                        `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
                        `deleted_at` DATETIME COMMENT '软删除时间',
                        `deleted_by` BIGINT UNSIGNED,
                        PRIMARY KEY (`id`),
                        UNIQUE KEY `uk_role_code_deleted` (`role_code`, `deleted_at`),
                        KEY `idx_is_system` (`is_system`),
                        KEY `idx_deleted_at` (`deleted_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='系统角色表';

-- 3. 权限表
CREATE TABLE `permission` (
                              `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '权限ID',
                              `perm_code` VARCHAR(100) NOT NULL COMMENT '权限代码，如user:create',
                              `perm_name` VARCHAR(100) NOT NULL COMMENT '权限名称',
                              `module` VARCHAR(50) NOT NULL COMMENT '所属模块，如user、course',
                              `resource_type` VARCHAR(50) NOT NULL COMMENT '资源类型，如MENU、API、BUTTON',
                              `resource_url` VARCHAR(500) COMMENT '资源URL或路径',
                              `description` VARCHAR(500) COMMENT '权限描述',
                              `parent_id` BIGINT UNSIGNED COMMENT '父权限ID',
                              `sort_order` INT NOT NULL DEFAULT 0 COMMENT '排序序号',
                              `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
                              `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
                              `deleted_at` DATETIME,
                              `deleted_by` BIGINT UNSIGNED,
                              PRIMARY KEY (`id`),
                              UNIQUE KEY `uk_perm_code_deleted` (`perm_code`, `deleted_at`),
                              KEY `idx_module_resource` (`module`, `resource_type`),
                              KEY `idx_parent_id` (`parent_id`),
                              KEY `idx_sort_order` (`sort_order`),
                              KEY `idx_deleted_at` (`deleted_at`),
                              CONSTRAINT `fk_permission_parent` FOREIGN KEY (`parent_id`) REFERENCES `permission` (`id`) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='系统权限表';

-- 4. 用户角色关联表
CREATE TABLE `user_role` (
                             `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '关联ID',
                             `user_id` BIGINT UNSIGNED NOT NULL COMMENT '用户ID',
                             `role_id` BIGINT UNSIGNED NOT NULL COMMENT '角色ID',
                             `assigned_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '分配时间',
                             `assigned_by` BIGINT UNSIGNED COMMENT '分配操作人',
                             `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
                             `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
                             `deleted_at` DATETIME,
                             `deleted_by` BIGINT UNSIGNED,
                             PRIMARY KEY (`id`),
                             UNIQUE KEY `uk_user_role_deleted` (`user_id`, `role_id`, `deleted_at`),
                             KEY `idx_user_id` (`user_id`),
                             KEY `idx_role_id` (`role_id`),
                             KEY `idx_deleted_at` (`deleted_at`),
                             CONSTRAINT `fk_user_role_user` FOREIGN KEY (`user_id`) REFERENCES `user` (`id`) ON DELETE CASCADE,
                             CONSTRAINT `fk_user_role_role` FOREIGN KEY (`role_id`) REFERENCES `role` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户角色关联表';

-- 5. 角色权限关联表
CREATE TABLE `role_permission` (
                                   `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '关联ID',
                                   `role_id` BIGINT UNSIGNED NOT NULL COMMENT '角色ID',
                                   `permission_id` BIGINT UNSIGNED NOT NULL COMMENT '权限ID',
                                   `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
                                   `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
                                   `deleted_at` DATETIME,
                                   `deleted_by` BIGINT UNSIGNED,
                                   PRIMARY KEY (`id`),
                                   UNIQUE KEY `uk_role_permission_deleted` (`role_id`, `permission_id`, `deleted_at`),
                                   KEY `idx_role_id` (`role_id`),
                                   KEY `idx_permission_id` (`permission_id`),
                                   KEY `idx_deleted_at` (`deleted_at`),
                                   CONSTRAINT `fk_role_permission_role` FOREIGN KEY (`role_id`) REFERENCES `role` (`id`) ON DELETE CASCADE,
                                   CONSTRAINT `fk_role_permission_perm` FOREIGN KEY (`permission_id`) REFERENCES `permission` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='角色权限关联表';

-- 6. 课程表
CREATE TABLE `course` (
                          `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '课程ID',
                          `course_code` VARCHAR(50) NOT NULL COMMENT '课程代码',
                          `course_name` VARCHAR(200) NOT NULL COMMENT '课程名称',
                          `description` TEXT COMMENT '课程描述',
                          `subject` VARCHAR(50) NOT NULL DEFAULT 'C_LANGUAGE' COMMENT '科目，如C_LANGUAGE、JAVA等',
                          `credit` DECIMAL(3,1) NOT NULL DEFAULT 2.0 COMMENT '学分',
                          `total_hours` INT NOT NULL DEFAULT 32 COMMENT '总学时',
                          `cover_image` VARCHAR(500) COMMENT '课程封面图URL',
                          `teacher_id` BIGINT UNSIGNED NOT NULL COMMENT '主讲教师ID',
                          `assistant_ids` JSON COMMENT '助教ID数组',
                          `status` ENUM('DRAFT', 'PUBLISHED', 'ARCHIVED') NOT NULL DEFAULT 'DRAFT' COMMENT '课程状态',
                          `start_date` DATE COMMENT '开课日期',
                          `end_date` DATE COMMENT '结课日期',
                          `settings` JSON COMMENT '课程配置JSON',
                          `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
                          `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
                          `deleted_at` DATETIME,
                          `deleted_by` BIGINT UNSIGNED,
                          PRIMARY KEY (`id`),
                          UNIQUE KEY `uk_course_code_deleted` (`course_code`, `deleted_at`),
                          KEY `idx_subject_status` (`subject`, `status`),
                          KEY `idx_teacher_id` (`teacher_id`),
                          KEY `idx_dates` (`start_date`, `end_date`),
                          KEY `idx_deleted_at` (`deleted_at`),
                          CONSTRAINT `fk_course_teacher` FOREIGN KEY (`teacher_id`) REFERENCES `user` (`id`) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='课程信息表';

-- 7. 班级表
CREATE TABLE `class` (
                         `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '班级ID',
                         `class_code` VARCHAR(50) NOT NULL COMMENT '班级代码',
                         `class_name` VARCHAR(200) NOT NULL COMMENT '班级名称',
                         `course_id` BIGINT UNSIGNED NOT NULL COMMENT '所属课程ID',
                         `teacher_id` BIGINT UNSIGNED NOT NULL COMMENT '班级负责教师ID',
                         `academic_year` VARCHAR(20) NOT NULL COMMENT '学年，如2024-2025',
                         `semester` ENUM('FIRST', 'SECOND', 'SUMMER', 'WINTER') NOT NULL COMMENT '学期',
                         `max_students` INT NOT NULL DEFAULT 50 COMMENT '最大学生数',
                         `current_students` INT NOT NULL DEFAULT 0 COMMENT '当前学生数',
                         `class_time` VARCHAR(100) COMMENT '上课时间安排',
                         `location` VARCHAR(200) COMMENT '上课地点',
                         `status` ENUM('PLANNING', 'ENROLLING', 'ONGOING', 'ENDED') NOT NULL DEFAULT 'PLANNING' COMMENT '班级状态',
                         `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
                         `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
                         `deleted_at` DATETIME,
                         `deleted_by` BIGINT UNSIGNED,
                         PRIMARY KEY (`id`),
                         UNIQUE KEY `uk_class_code_deleted` (`class_code`, `deleted_at`),
                         KEY `idx_course_id` (`course_id`),
                         KEY `idx_teacher_id` (`teacher_id`),
                         KEY `idx_academic_semester` (`academic_year`, `semester`),
                         KEY `idx_status` (`status`),
                         KEY `idx_deleted_at` (`deleted_at`),
                         CONSTRAINT `fk_class_course` FOREIGN KEY (`course_id`) REFERENCES `course` (`id`) ON DELETE CASCADE,
                         CONSTRAINT `fk_class_teacher` FOREIGN KEY (`teacher_id`) REFERENCES `user` (`id`) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='班级信息表';

-- 8. 学生班级关联表
CREATE TABLE `student_class` (
                                 `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '关联ID',
                                 `student_id` BIGINT UNSIGNED NOT NULL COMMENT '学生ID',
                                 `class_id` BIGINT UNSIGNED NOT NULL COMMENT '班级ID',
                                 `enrollment_status` ENUM('APPLIED', 'ENROLLED', 'WITHDRAWN', 'COMPLETED') NOT NULL DEFAULT 'APPLIED' COMMENT '选课状态',
                                 `enrolled_at` DATETIME COMMENT '正式选课时间',
                                 `final_score` DECIMAL(5,2) COMMENT '最终成绩',
                                 `grade_point` DECIMAL(3,2) COMMENT '绩点',
                                 `ranking` INT COMMENT '班级排名',
                                 `feedback` TEXT COMMENT '课程反馈',
                                 `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
                                 `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
                                 `deleted_at` DATETIME,
                                 `deleted_by` BIGINT UNSIGNED,
                                 PRIMARY KEY (`id`),
                                 UNIQUE KEY `uk_student_class_deleted` (`student_id`, `class_id`, `deleted_at`),
                                 KEY `idx_student_id` (`student_id`),
                                 KEY `idx_class_id` (`class_id`),
                                 KEY `idx_enrollment_status` (`enrollment_status`),
                                 KEY `idx_final_score` (`final_score`),
                                 KEY `idx_deleted_at` (`deleted_at`),
                                 CONSTRAINT `fk_student_class_student` FOREIGN KEY (`student_id`) REFERENCES `user` (`id`) ON DELETE CASCADE,
                                 CONSTRAINT `fk_student_class_class` FOREIGN KEY (`class_id`) REFERENCES `class` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='学生班级关联表';

-- 9. 编程题目表（C语言重点）
CREATE TABLE `programming_question` (
                                        `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '题目ID',
                                        `question_code` VARCHAR(50) NOT NULL COMMENT '题目唯一代码',
                                        `title` VARCHAR(500) NOT NULL COMMENT '题目标题',
                                        `description` TEXT NOT NULL COMMENT '题目详细描述',
                                        `difficulty` ENUM('EASY', 'MEDIUM', 'HARD', 'VERY_HARD') NOT NULL DEFAULT 'MEDIUM' COMMENT '难度等级',
                                        `subject` VARCHAR(50) NOT NULL DEFAULT 'C_LANGUAGE' COMMENT '所属科目',
                                        `knowledge_tags` JSON COMMENT '知识点标签数组',
                                        `template_code` TEXT COMMENT '初始代码模板',
                                        `constraints` JSON COMMENT '约束条件，如禁止使用的函数、必须使用的算法等',
                                        `input_format` TEXT COMMENT '输入格式描述',
                                        `output_format` TEXT COMMENT '输出格式描述',
                                        `sample_input` TEXT COMMENT '样例输入',
                                        `sample_output` TEXT COMMENT '样例输出',
                                        `hint` TEXT COMMENT '解题提示',
                                        `time_limit` INT NOT NULL DEFAULT 2000 COMMENT '时间限制(毫秒)',
                                        `memory_limit` INT NOT NULL DEFAULT 256 COMMENT '内存限制(MB)',
                                        `source` ENUM('AI_GENERATED', 'TEACHER_CREATED', 'SYSTEM', 'IMPORTED') NOT NULL DEFAULT 'TEACHER_CREATED' COMMENT '题目来源',
                                        `ai_generation_params` JSON COMMENT 'AI生成时的参数',
                                        `is_public` TINYINT(1) NOT NULL DEFAULT 0 COMMENT '是否公开，1=是，0=否',
                                        `creator_id` BIGINT UNSIGNED NOT NULL COMMENT '创建者ID',
                                        `course_id` BIGINT UNSIGNED COMMENT '所属课程ID',
                                        `usage_count` INT NOT NULL DEFAULT 0 COMMENT '使用次数统计',
                                        `avg_score` DECIMAL(5,2) COMMENT '平均得分',
                                        `avg_time_spent` INT COMMENT '平均耗时(秒)',
                                        `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
                                        `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
                                        `deleted_at` DATETIME,
                                        `deleted_by` BIGINT UNSIGNED,
                                        PRIMARY KEY (`id`),
                                        UNIQUE KEY `uk_question_code_deleted` (`question_code`, `deleted_at`),
                                        KEY `idx_difficulty_subject` (`difficulty`, `subject`),
                                        KEY `idx_creator_id` (`creator_id`),
                                        KEY `idx_course_id` (`course_id`),
                                        KEY `idx_is_public` (`is_public`),
                                        KEY `idx_usage_count` (`usage_count`),
                                        KEY `idx_deleted_at` (`deleted_at`),
                                        FULLTEXT KEY `ft_title_description` (`title`, `description`),
                                        CONSTRAINT `fk_question_creator` FOREIGN KEY (`creator_id`) REFERENCES `user` (`id`) ON DELETE RESTRICT,
                                        CONSTRAINT `fk_question_course` FOREIGN KEY (`course_id`) REFERENCES `course` (`id`) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='编程题目表';

-- 10. 题目测试用例表
CREATE TABLE `question_test_case` (
                                      `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '测试用例ID',
                                      `question_id` BIGINT UNSIGNED NOT NULL COMMENT '关联的题目ID',
                                      `case_name` VARCHAR(100) NOT NULL COMMENT '用例名称',
                                      `input_data` TEXT NOT NULL COMMENT '输入数据',
                                      `expected_output` TEXT NOT NULL COMMENT '期望输出',
                                      `is_hidden` TINYINT(1) NOT NULL DEFAULT 0 COMMENT '是否为隐藏用例，1=是，0=否',
                                      `weight` INT NOT NULL DEFAULT 10 COMMENT '用例权重(分值)',
                                      `timeout` INT COMMENT '单独的超时设置(毫秒)，NULL则使用题目默认',
                                      `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
                                      `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
                                      `deleted_at` DATETIME,
                                      `deleted_by` BIGINT UNSIGNED,
                                      PRIMARY KEY (`id`),
                                      KEY `idx_question_id` (`question_id`),
                                      KEY `idx_is_hidden` (`is_hidden`),
                                      KEY `idx_deleted_at` (`deleted_at`),
                                      CONSTRAINT `fk_test_case_question` FOREIGN KEY (`question_id`) REFERENCES `programming_question` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='题目测试用例表';

-- 11. 代码提交表
CREATE TABLE `code_submission` (
                                   `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '提交ID',
                                   `submission_code` VARCHAR(50) NOT NULL COMMENT '提交唯一代码',
                                   `user_id` BIGINT UNSIGNED NOT NULL COMMENT '提交用户ID',
                                   `question_id` BIGINT UNSIGNED NOT NULL COMMENT '题目ID',
                                   `class_id` BIGINT UNSIGNED COMMENT '所属班级ID',
                                   `assignment_id` BIGINT UNSIGNED COMMENT '作业ID',
                                   `source_code` TEXT NOT NULL COMMENT '源代码',
                                   `language` VARCHAR(20) NOT NULL DEFAULT 'C' COMMENT '编程语言',
                                   `status` ENUM('PENDING', 'COMPILING', 'RUNNING', 'JUDGING', 'COMPLETED', 'FAILED') NOT NULL DEFAULT 'PENDING' COMMENT '判题状态',
                                   `compile_result` JSON COMMENT '编译结果',
                                   `run_result` JSON COMMENT '运行结果',
                                   `score` DECIMAL(5,2) COMMENT '得分',
                                   `time_used` INT COMMENT '时间消耗(毫秒)',
                                   `memory_used` INT COMMENT '内存消耗(KB)',
                                   `passed_cases` INT COMMENT '通过的测试用例数',
                                   `total_cases` INT COMMENT '总测试用例数',
                                   `ai_review_status` ENUM('PENDING', 'PROCESSING', 'COMPLETED', 'FAILED') NOT NULL DEFAULT 'PENDING' COMMENT 'AI批改状态',
                                   `submitted_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '提交时间',
                                   `judged_at` DATETIME COMMENT '判题完成时间',
                                   `reviewed_at` DATETIME COMMENT 'AI批改完成时间',
                                   `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
                                   `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
                                   `deleted_at` DATETIME,
                                   `deleted_by` BIGINT UNSIGNED,
                                   PRIMARY KEY (`id`),
                                   UNIQUE KEY `uk_submission_code` (`submission_code`),
                                   KEY `idx_user_question` (`user_id`, `question_id`),
                                   KEY `idx_question_status` (`question_id`, `status`),
                                   KEY `idx_class_assignment` (`class_id`, `assignment_id`),
                                   KEY `idx_submitted_at` (`submitted_at`),
                                   KEY `idx_status` (`status`),
                                   KEY `idx_score` (`score`),
                                   KEY `idx_deleted_at` (`deleted_at`),
                                   CONSTRAINT `fk_submission_user` FOREIGN KEY (`user_id`) REFERENCES `user` (`id`) ON DELETE CASCADE,
                                   CONSTRAINT `fk_submission_question` FOREIGN KEY (`question_id`) REFERENCES `programming_question` (`id`) ON DELETE CASCADE,
                                   CONSTRAINT `fk_submission_class` FOREIGN KEY (`class_id`) REFERENCES `class` (`id`) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='代码提交记录表';

-- 12. AI代码批改报告表
CREATE TABLE `code_review_report` (
                                      `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '报告ID',
                                      `submission_id` BIGINT UNSIGNED NOT NULL COMMENT '关联的提交ID',
                                      `overall_score` DECIMAL(5,2) COMMENT '总体评分(百分制)',
                                      `correctness_score` DECIMAL(5,2) COMMENT '正确性评分',
                                      `efficiency_score` DECIMAL(5,2) COMMENT '效率评分',
                                      `readability_score` DECIMAL(5,2) COMMENT '可读性评分',
                                      `robustness_score` DECIMAL(5,2) COMMENT '健壮性评分',
                                      `style_score` DECIMAL(5,2) COMMENT '代码风格评分',
                                      `compilation_errors` JSON COMMENT '编译错误信息',
                                      `runtime_errors` JSON COMMENT '运行时错误信息',
                                      `static_analysis` JSON COMMENT '静态分析结果',
                                      `complexity_metrics` JSON COMMENT '复杂度指标',
                                      `ai_feedback` TEXT COMMENT 'AI生成的自然语言反馈',
                                      `improvement_suggestions` JSON COMMENT '改进建议数组',
                                      `common_mistakes` JSON COMMENT '常见错误分析',
                                      `similar_solutions` JSON COMMENT '相似解决方案',
                                      `reviewed_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '批改时间',
                                      `ai_model_version` VARCHAR(50) COMMENT '使用的AI模型版本',
                                      `processing_time` INT COMMENT '处理耗时(毫秒)',
                                      `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
                                      `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
                                      `deleted_at` DATETIME,
                                      `deleted_by` BIGINT UNSIGNED,
                                      PRIMARY KEY (`id`),
                                      UNIQUE KEY `uk_submission_id` (`submission_id`),
                                      KEY `idx_overall_score` (`overall_score`),
                                      KEY `idx_reviewed_at` (`reviewed_at`),
                                      KEY `idx_deleted_at` (`deleted_at`),
                                      CONSTRAINT `fk_review_submission` FOREIGN KEY (`submission_id`) REFERENCES `code_submission` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='AI代码批改报告表';

-- 13. 作业表
CREATE TABLE `assignment` (
                              `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '作业ID',
                              `assignment_code` VARCHAR(50) NOT NULL COMMENT '作业代码',
                              `title` VARCHAR(200) NOT NULL COMMENT '作业标题',
                              `description` TEXT COMMENT '作业描述',
                              `class_id` BIGINT UNSIGNED NOT NULL COMMENT '所属班级ID',
                              `type` ENUM('HOMEWORK', 'QUIZ', 'EXAM', 'PROJECT') NOT NULL DEFAULT 'HOMEWORK' COMMENT '作业类型',
                              `status` ENUM('DRAFT', 'PUBLISHED', 'IN_PROGRESS', 'SUBMISSION_CLOSED', 'GRADING', 'COMPLETED') NOT NULL DEFAULT 'DRAFT' COMMENT '作业状态',
                              `publish_at` DATETIME COMMENT '发布时间',
                              `start_at` DATETIME NOT NULL COMMENT '开始时间',
                              `end_at` DATETIME NOT NULL COMMENT '截止时间',
                              `allow_late_submission` TINYINT(1) NOT NULL DEFAULT 0 COMMENT '是否允许迟交',
                              `late_submission_deadline` DATETIME COMMENT '迟交截止时间',
                              `late_penalty_rate` DECIMAL(5,2) DEFAULT 0.0 COMMENT '迟交扣分比例',
                              `total_points` DECIMAL(5,2) NOT NULL DEFAULT 100.0 COMMENT '总分',
                              `question_ids` JSON COMMENT '题目ID数组',
                              `grading_rubric` JSON COMMENT '评分细则',
                              `ai_grading_enabled` TINYINT(1) NOT NULL DEFAULT 1 COMMENT '是否启用AI批改',
                              `creator_id` BIGINT UNSIGNED NOT NULL COMMENT '创建者ID',
                              `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
                              `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
                              `deleted_at` DATETIME,
                              `deleted_by` BIGINT UNSIGNED,
                              PRIMARY KEY (`id`),
                              UNIQUE KEY `uk_assignment_code_deleted` (`assignment_code`, `deleted_at`),
                              KEY `idx_class_id_status` (`class_id`, `status`),
                              KEY `idx_dates` (`start_at`, `end_at`),
                              KEY `idx_creator_id` (`creator_id`),
                              KEY `idx_deleted_at` (`deleted_at`),
                              CONSTRAINT `fk_assignment_class` FOREIGN KEY (`class_id`) REFERENCES `class` (`id`) ON DELETE CASCADE,
                              CONSTRAINT `fk_assignment_creator` FOREIGN KEY (`creator_id`) REFERENCES `user` (`id`) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='作业表';

-- 14. 学生能力画像表
CREATE TABLE `student_competency_profile` (
                                              `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '画像ID',
                                              `student_id` BIGINT UNSIGNED NOT NULL COMMENT '学生ID',
                                              `subject` VARCHAR(50) NOT NULL DEFAULT 'C_LANGUAGE' COMMENT '科目',
                                              `overall_level` ENUM('BEGINNER', 'INTERMEDIATE', 'ADVANCED', 'EXPERT') NOT NULL DEFAULT 'BEGINNER' COMMENT '总体水平',
                                              `knowledge_mastery` JSON COMMENT '知识点掌握度',
                                              `skill_metrics` JSON COMMENT '技能指标',
                                              `learning_patterns` JSON COMMENT '学习模式分析',
                                              `weak_areas` JSON COMMENT '薄弱领域',
                                              `strength_areas` JSON COMMENT '优势领域',
                                              `recommended_topics` JSON COMMENT '推荐学习主题',
                                              `predicted_score` DECIMAL(5,2) COMMENT '预测成绩',
                                              `last_updated` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '最后更新时间',
                                              `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
                                              `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
                                              `deleted_at` DATETIME,
                                              `deleted_by` BIGINT UNSIGNED,
                                              PRIMARY KEY (`id`),
                                              UNIQUE KEY `uk_student_subject_deleted` (`student_id`, `subject`, `deleted_at`),
                                              KEY `idx_overall_level` (`overall_level`),
                                              KEY `idx_last_updated` (`last_updated`),
                                              KEY `idx_deleted_at` (`deleted_at`),
                                              CONSTRAINT `fk_profile_student` FOREIGN KEY (`student_id`) REFERENCES `user` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='学生能力画像表';

-- 15. 操作日志表
CREATE TABLE `operation_log` (
                                 `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '日志ID',
                                 `trace_id` VARCHAR(100) NOT NULL COMMENT '请求跟踪ID',
                                 `user_id` BIGINT UNSIGNED COMMENT '操作用户ID',
                                 `operation_type` VARCHAR(50) NOT NULL COMMENT '操作类型',
                                 `operation_target` VARCHAR(100) NOT NULL COMMENT '操作目标',
                                 `operation_detail` TEXT COMMENT '操作详情',
                                 `request_method` VARCHAR(10) COMMENT 'HTTP请求方法',
                                 `request_url` VARCHAR(500) COMMENT '请求URL',
                                 `request_params` JSON COMMENT '请求参数',
                                 `user_agent` VARCHAR(500) COMMENT '用户代理',
                                 `client_ip` VARCHAR(45) COMMENT '客户端IP',
                                 `status_code` INT COMMENT '响应状态码',
                                 `response_time` INT COMMENT '响应时间(毫秒)',
                                 `error_message` TEXT COMMENT '错误信息',
                                 `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
                                 PRIMARY KEY (`id`),
                                 KEY `idx_user_id` (`user_id`),
                                 KEY `idx_operation_type` (`operation_type`),
                                 KEY `idx_operation_target` (`operation_target`),
                                 KEY `idx_created_at` (`created_at`),
                                 KEY `idx_trace_id` (`trace_id`),
                                 CONSTRAINT `fk_log_user` FOREIGN KEY (`user_id`) REFERENCES `user` (`id`) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='系统操作日志表';

-- 初始化数据：系统内置角色
INSERT INTO `role` (`role_code`, `role_name`, `description`, `is_system`, `created_at`, `updated_at`) VALUES
                                                                                                          ('ROLE_SUPER_ADMIN', '超级管理员', '系统最高权限管理员，可管理所有功能和用户', 1, NOW(), NOW()),
                                                                                                          ('ROLE_ADMIN', '系统管理员', '管理系统用户、角色、权限等基础数据', 1, NOW(), NOW()),
                                                                                                          ('ROLE_TEACHER', '教师', '可创建课程、班级，布置作业，批改作业', 1, NOW(), NOW()),
                                                                                                          ('ROLE_STUDENT', '学生', '可学习课程，完成作业，查看学习报告', 1, NOW(), NOW());

-- 初始化数据：超级管理员用户（密码：Admin123456）
INSERT INTO `user` (`username`, `email`, `password_hash`, `real_name`, `user_type`, `status`, `created_at`, `updated_at`) VALUES
    ('superadmin', 'admin@aiteach.com', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iM6lF7QBUghSUt6g8W3B5lJp9Q1q', '系统管理员', 'SUPER_ADMIN', 'ACTIVE', NOW(), NOW());

-- 为超级管理员分配角色
SET @super_admin_id = LAST_INSERT_ID();
SET @super_admin_role_id = (SELECT id FROM `role` WHERE role_code = 'ROLE_SUPER_ADMIN');

INSERT INTO `user_role` (`user_id`, `role_id`, `assigned_at`, `assigned_by`) VALUES
    (@super_admin_id, @super_admin_role_id, NOW(), @super_admin_id);

-- 创建存储过程：软删除相关数据清理
DELIMITER $$

CREATE PROCEDURE `cleanup_soft_deleted_data`()
BEGIN
    -- 清理30天前软删除的数据
DELETE FROM `user` WHERE `deleted_at` IS NOT NULL AND `deleted_at` < DATE_SUB(NOW(), INTERVAL 30 DAY);
DELETE FROM `role` WHERE `deleted_at` IS NOT NULL AND `deleted_at` < DATE_SUB(NOW(), INTERVAL 30 DAY);
DELETE FROM `permission` WHERE `deleted_at` IS NOT NULL AND `deleted_at` < DATE_SUB(NOW(), INTERVAL 30 DAY);
DELETE FROM `course` WHERE `deleted_at` IS NOT NULL AND `deleted_at` < DATE_SUB(NOW(), INTERVAL 30 DAY);
DELETE FROM `class` WHERE `deleted_at` IS NOT NULL AND `deleted_at` < DATE_SUB(NOW(), INTERVAL 30 DAY);
DELETE FROM `programming_question` WHERE `deleted_at` IS NOT NULL AND `deleted_at` < DATE_SUB(NOW(), INTERVAL 30 DAY);
DELETE FROM `assignment` WHERE `deleted_at` IS NOT NULL AND `deleted_at` < DATE_SUB(NOW(), INTERVAL 30 DAY);

SELECT '软删除数据清理完成' AS message;
END$$

DELIMITER ;

-- 创建事件：定期清理软删除数据（每天凌晨3点执行）
CREATE EVENT `event_cleanup_soft_deleted`
ON SCHEDULE EVERY 1 DAY
STARTS CONCAT(CURDATE() + INTERVAL 1 DAY, ' 03:00:00')
DO
CALL cleanup_soft_deleted_data();

-- 创建视图：活跃用户视图
CREATE VIEW `v_active_users` AS
SELECT
    u.id,
    u.username,
    u.email,
    u.real_name,
    u.user_type,
    u.status,
    u.last_login_at,
    COUNT(DISTINCT sc.class_id) AS enrolled_classes_count,
    COUNT(DISTINCT cs.id) AS total_submissions
FROM `user` u
         LEFT JOIN `student_class` sc ON u.id = sc.student_id AND sc.enrollment_status = 'ENROLLED' AND sc.deleted_at IS NULL
         LEFT JOIN `code_submission` cs ON u.id = cs.user_id AND cs.deleted_at IS NULL
WHERE u.deleted_at IS NULL
GROUP BY u.id;

-- 创建视图：题目统计视图
CREATE VIEW `v_question_statistics` AS
SELECT
    pq.id,
    pq.question_code,
    pq.title,
    pq.difficulty,
    pq.subject,
    pq.usage_count,
    pq.avg_score,
    pq.avg_time_spent,
    COUNT(DISTINCT cs.id) AS recent_submissions,
    AVG(cs.score) AS recent_avg_score,
    SUM(CASE WHEN cs.score >= 60 THEN 1 ELSE 0 END) / COUNT(*) * 100 AS pass_rate
FROM `programming_question` pq
         LEFT JOIN `code_submission` cs ON pq.id = cs.question_id
    AND cs.submitted_at >= DATE_SUB(NOW(), INTERVAL 30 DAY)
    AND cs.deleted_at IS NULL
WHERE pq.deleted_at IS NULL
GROUP BY pq.id;