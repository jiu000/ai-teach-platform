/*
 Navicat Premium Data Transfer

 Source Server         : 火山
 Source Server Type    : MySQL
 Source Server Version : 80036
 Source Host           : 115.191.0.168:3306
 Source Schema         : ai_teach_platform

 Target Server Type    : MySQL
 Target Server Version : 80036
 File Encoding         : 65001

 Date: 13/02/2026 01:41:21
*/

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- ----------------------------
-- Table structure for article
-- ----------------------------
DROP TABLE IF EXISTS `article`;
CREATE TABLE `article`  (
  `id` bigint UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '文章ID',
  `title` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '文章标题',
  `content` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '文章内容 (Markdown或HTML)',
  `summary` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '文章摘要',
  `cover_url` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '文章封面图地址',
  `author_id` bigint UNSIGNED NOT NULL COMMENT '作者ID (关联user.id)',
  `subject_id` bigint UNSIGNED NULL DEFAULT NULL COMMENT '所属学科ID',
  `view_count` int UNSIGNED NOT NULL DEFAULT 0 COMMENT '阅读量',
  `status` enum('DRAFT','PUBLISHED','OFFLINE') CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'DRAFT' COMMENT '发布状态',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `deleted_at` datetime NULL DEFAULT NULL,
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_author`(`author_id`) USING BTREE,
  INDEX `idx_subject`(`subject_id`) USING BTREE,
  FULLTEXT INDEX `ft_article_search`(`title`, `content`) WITH PARSER `ngram` COMMENT '全文搜索索引',
  INDEX `idx_status_subject`(`status`, `subject_id`) USING BTREE,
  INDEX `idx_author_status`(`author_id`, `status`) USING BTREE,
  CONSTRAINT `fk_article_author` FOREIGN KEY (`author_id`) REFERENCES `user` (`id`) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT `fk_article_subject` FOREIGN KEY (`subject_id`) REFERENCES `subject` (`id`) ON DELETE SET NULL ON UPDATE RESTRICT
) ENGINE = InnoDB AUTO_INCREMENT = 2 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '文章知识中心表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of article
-- ----------------------------
INSERT INTO `article` VALUES (1, '王者荣耀', '111', '', 'https://ai-teach-1398174647.cos.ap-nanjing.myqcloud.com/article/cover/d3e27a91-fbf9-43f2-b060-f9136faa9194.png', 4, 1, 0, 'PUBLISHED', '2026-02-05 00:35:18', '2026-02-05 00:35:18', NULL);

-- ----------------------------
-- Table structure for article_tag
-- ----------------------------
DROP TABLE IF EXISTS `article_tag`;
CREATE TABLE `article_tag`  (
  `id` bigint UNSIGNED NOT NULL AUTO_INCREMENT,
  `article_id` bigint UNSIGNED NOT NULL COMMENT '文章ID',
  `tag_name` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '标签名称',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_article`(`article_id`) USING BTREE,
  INDEX `idx_tag_name`(`tag_name`) USING BTREE,
  CONSTRAINT `fk_tag_article` FOREIGN KEY (`article_id`) REFERENCES `article` (`id`) ON DELETE CASCADE ON UPDATE RESTRICT
) ENGINE = InnoDB AUTO_INCREMENT = 1 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '文章标签表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of article_tag
-- ----------------------------

-- ----------------------------
-- Table structure for assignment
-- ----------------------------
DROP TABLE IF EXISTS `assignment`;
CREATE TABLE `assignment`  (
  `id` bigint UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '作业ID',
  `assignment_code` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '作业代码',
  `title` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '作业标题',
  `description` text CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL COMMENT '作业描述',
  `class_id` bigint UNSIGNED NOT NULL COMMENT '所属班级ID',
  `type` enum('HOMEWORK','QUIZ','EXAM','PROJECT') CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'HOMEWORK' COMMENT '作业类型',
  `status` enum('DRAFT','PUBLISHED','IN_PROGRESS','SUBMISSION_CLOSED','GRADING','COMPLETED') CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'DRAFT' COMMENT '作业状态',
  `publish_at` datetime NULL DEFAULT NULL COMMENT '发布时间',
  `start_at` datetime NOT NULL COMMENT '开始时间',
  `end_at` datetime NOT NULL COMMENT '截止时间',
  `allow_late_submission` tinyint(1) NOT NULL DEFAULT 0 COMMENT '是否允许迟交',
  `late_submission_deadline` datetime NULL DEFAULT NULL COMMENT '迟交截止时间',
  `late_penalty_rate` decimal(5, 2) NULL DEFAULT 0.00 COMMENT '迟交扣分比例',
  `total_points` decimal(5, 2) NOT NULL DEFAULT 100.00 COMMENT '总分',
  `question_ids` json NULL COMMENT '题目ID数组',
  `grading_rubric` json NULL COMMENT '评分细则',
  `ai_grading_enabled` tinyint(1) NOT NULL DEFAULT 1 COMMENT '是否启用AI批改',
  `creator_id` bigint UNSIGNED NOT NULL COMMENT '创建者ID',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `deleted_at` datetime NULL DEFAULT NULL,
  `deleted_by` bigint UNSIGNED NULL DEFAULT NULL,
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_assignment_code_deleted`(`assignment_code`, `deleted_at`) USING BTREE,
  INDEX `idx_class_id_status`(`class_id`, `status`) USING BTREE,
  INDEX `idx_dates`(`start_at`, `end_at`) USING BTREE,
  INDEX `idx_creator_id`(`creator_id`) USING BTREE,
  INDEX `idx_deleted_at`(`deleted_at`) USING BTREE,
  CONSTRAINT `fk_assignment_class` FOREIGN KEY (`class_id`) REFERENCES `class` (`id`) ON DELETE CASCADE ON UPDATE RESTRICT,
  CONSTRAINT `fk_assignment_creator` FOREIGN KEY (`creator_id`) REFERENCES `user` (`id`) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE = InnoDB AUTO_INCREMENT = 1 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '作业表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of assignment
-- ----------------------------

-- ----------------------------
-- Table structure for class
-- ----------------------------
DROP TABLE IF EXISTS `class`;
CREATE TABLE `class`  (
  `id` bigint UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '班级ID',
  `class_code` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '班级代码',
  `class_name` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '班级名称',
  `course_id` bigint UNSIGNED NOT NULL COMMENT '所属课程ID',
  `teacher_id` bigint UNSIGNED NOT NULL COMMENT '班级负责教师ID',
  `academic_year` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '学年，如2024-2025',
  `semester` enum('FIRST','SECOND','SUMMER','WINTER') CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '学期',
  `max_students` int NOT NULL DEFAULT 50 COMMENT '最大学生数',
  `current_students` int NOT NULL DEFAULT 0 COMMENT '当前学生数',
  `class_time` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '上课时间安排',
  `location` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '上课地点',
  `status` enum('PLANNING','ENROLLING','ONGOING','ENDED') CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'PLANNING' COMMENT '班级状态',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `deleted_at` datetime NULL DEFAULT NULL,
  `deleted_by` bigint UNSIGNED NULL DEFAULT NULL,
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_class_code_deleted`(`class_code`, `deleted_at`) USING BTREE,
  INDEX `idx_course_id`(`course_id`) USING BTREE,
  INDEX `idx_teacher_id`(`teacher_id`) USING BTREE,
  INDEX `idx_academic_semester`(`academic_year`, `semester`) USING BTREE,
  INDEX `idx_status`(`status`) USING BTREE,
  INDEX `idx_deleted_at`(`deleted_at`) USING BTREE,
  CONSTRAINT `fk_class_course` FOREIGN KEY (`course_id`) REFERENCES `course` (`id`) ON DELETE CASCADE ON UPDATE RESTRICT,
  CONSTRAINT `fk_class_teacher` FOREIGN KEY (`teacher_id`) REFERENCES `user` (`id`) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE = InnoDB AUTO_INCREMENT = 1 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '班级信息表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of class
-- ----------------------------

-- ----------------------------
-- Table structure for code_review_report
-- ----------------------------
DROP TABLE IF EXISTS `code_review_report`;
CREATE TABLE `code_review_report`  (
  `id` bigint UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '报告ID',
  `submission_id` bigint UNSIGNED NOT NULL COMMENT '关联的提交ID',
  `overall_score` decimal(5, 2) NULL DEFAULT NULL COMMENT '总体评分(百分制)',
  `correctness_score` decimal(5, 2) NULL DEFAULT NULL COMMENT '正确性评分',
  `efficiency_score` decimal(5, 2) NULL DEFAULT NULL COMMENT '效率评分',
  `readability_score` decimal(5, 2) NULL DEFAULT NULL COMMENT '可读性评分',
  `robustness_score` decimal(5, 2) NULL DEFAULT NULL COMMENT '健壮性评分',
  `style_score` decimal(5, 2) NULL DEFAULT NULL COMMENT '代码风格评分',
  `compilation_errors` json NULL COMMENT '编译错误信息',
  `runtime_errors` json NULL COMMENT '运行时错误信息',
  `static_analysis` json NULL COMMENT '静态分析结果',
  `complexity_metrics` json NULL COMMENT '复杂度指标',
  `ai_feedback` text CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL COMMENT 'AI生成的自然语言反馈',
  `improvement_suggestions` json NULL COMMENT '改进建议数组',
  `common_mistakes` json NULL COMMENT '常见错误分析',
  `similar_solutions` json NULL COMMENT '相似解决方案',
  `reviewed_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '批改时间',
  `ai_model_version` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '使用的AI模型版本',
  `processing_time` int NULL DEFAULT NULL COMMENT '处理耗时(毫秒)',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `deleted_at` datetime NULL DEFAULT NULL,
  `deleted_by` bigint UNSIGNED NULL DEFAULT NULL,
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_submission_id`(`submission_id`) USING BTREE,
  INDEX `idx_overall_score`(`overall_score`) USING BTREE,
  INDEX `idx_reviewed_at`(`reviewed_at`) USING BTREE,
  INDEX `idx_deleted_at`(`deleted_at`) USING BTREE,
  CONSTRAINT `fk_review_submission` FOREIGN KEY (`submission_id`) REFERENCES `code_submission` (`id`) ON DELETE CASCADE ON UPDATE RESTRICT
) ENGINE = InnoDB AUTO_INCREMENT = 1 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = 'AI代码批改报告表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of code_review_report
-- ----------------------------

-- ----------------------------
-- Table structure for code_submission
-- ----------------------------
DROP TABLE IF EXISTS `code_submission`;
CREATE TABLE `code_submission`  (
  `id` bigint UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '提交ID',
  `submission_code` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '提交唯一代码',
  `user_id` bigint UNSIGNED NOT NULL COMMENT '提交用户ID',
  `question_id` bigint UNSIGNED NOT NULL COMMENT '题目ID',
  `class_id` bigint UNSIGNED NULL DEFAULT NULL COMMENT '所属班级ID',
  `assignment_id` bigint UNSIGNED NULL DEFAULT NULL COMMENT '作业ID',
  `source_code` text CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '源代码',
  `language` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'C' COMMENT '编程语言',
  `status` enum('PENDING','COMPILING','RUNNING','JUDGING','COMPLETED','FAILED') CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'PENDING' COMMENT '判题状态',
  `compile_result` json NULL COMMENT '编译结果',
  `run_result` json NULL COMMENT '运行结果',
  `score` decimal(5, 2) NULL DEFAULT NULL COMMENT '得分',
  `time_used` int NULL DEFAULT NULL COMMENT '时间消耗(毫秒)',
  `memory_used` int NULL DEFAULT NULL COMMENT '内存消耗(KB)',
  `passed_cases` int NULL DEFAULT NULL COMMENT '通过的测试用例数',
  `total_cases` int NULL DEFAULT NULL COMMENT '总测试用例数',
  `ai_review_status` enum('PENDING','PROCESSING','COMPLETED','FAILED') CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'PENDING' COMMENT 'AI批改状态',
  `submitted_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '提交时间',
  `judged_at` datetime NULL DEFAULT NULL COMMENT '判题完成时间',
  `reviewed_at` datetime NULL DEFAULT NULL COMMENT 'AI批改完成时间',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `deleted_at` datetime NULL DEFAULT NULL,
  `deleted_by` bigint UNSIGNED NULL DEFAULT NULL,
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_submission_code`(`submission_code`) USING BTREE,
  INDEX `idx_user_question`(`user_id`, `question_id`) USING BTREE,
  INDEX `idx_question_status`(`question_id`, `status`) USING BTREE,
  INDEX `idx_class_assignment`(`class_id`, `assignment_id`) USING BTREE,
  INDEX `idx_submitted_at`(`submitted_at`) USING BTREE,
  INDEX `idx_status`(`status`) USING BTREE,
  INDEX `idx_score`(`score`) USING BTREE,
  INDEX `idx_deleted_at`(`deleted_at`) USING BTREE,
  CONSTRAINT `fk_submission_class` FOREIGN KEY (`class_id`) REFERENCES `class` (`id`) ON DELETE SET NULL ON UPDATE RESTRICT,
  CONSTRAINT `fk_submission_question` FOREIGN KEY (`question_id`) REFERENCES `programming_question` (`id`) ON DELETE CASCADE ON UPDATE RESTRICT,
  CONSTRAINT `fk_submission_user` FOREIGN KEY (`user_id`) REFERENCES `user` (`id`) ON DELETE CASCADE ON UPDATE RESTRICT
) ENGINE = InnoDB AUTO_INCREMENT = 1 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '代码提交记录表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of code_submission
-- ----------------------------

-- ----------------------------
-- Table structure for course
-- ----------------------------
DROP TABLE IF EXISTS `course`;
CREATE TABLE `course`  (
  `id` bigint UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '课程ID',
  `course_code` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '课程代码',
  `course_name` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '课程名称',
  `description` text CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL COMMENT '课程描述',
  `subject` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'C_LANGUAGE' COMMENT '科目，如C_LANGUAGE、JAVA等',
  `credit` decimal(3, 1) NOT NULL DEFAULT 2.0 COMMENT '学分',
  `total_hours` int NOT NULL DEFAULT 32 COMMENT '总学时',
  `cover_image` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '课程封面图URL',
  `teacher_id` bigint UNSIGNED NOT NULL COMMENT '主讲教师ID',
  `assistant_ids` json NULL COMMENT '助教ID数组',
  `status` enum('DRAFT','PUBLISHED','ARCHIVED') CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'DRAFT' COMMENT '课程状态',
  `start_date` date NULL DEFAULT NULL COMMENT '开课日期',
  `end_date` date NULL DEFAULT NULL COMMENT '结课日期',
  `settings` json NULL COMMENT '课程配置JSON',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `deleted_at` datetime NULL DEFAULT NULL,
  `deleted_by` bigint UNSIGNED NULL DEFAULT NULL,
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_course_code_deleted`(`course_code`, `deleted_at`) USING BTREE,
  INDEX `idx_subject_status`(`subject`, `status`) USING BTREE,
  INDEX `idx_teacher_id`(`teacher_id`) USING BTREE,
  INDEX `idx_dates`(`start_date`, `end_date`) USING BTREE,
  INDEX `idx_deleted_at`(`deleted_at`) USING BTREE,
  CONSTRAINT `fk_course_teacher` FOREIGN KEY (`teacher_id`) REFERENCES `user` (`id`) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE = InnoDB AUTO_INCREMENT = 1 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '课程信息表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of course
-- ----------------------------

-- ----------------------------
-- Table structure for exercise_question
-- ----------------------------
DROP TABLE IF EXISTS `exercise_question`;
CREATE TABLE `exercise_question`  (
  `id` bigint UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '练习题ID',
  `subject_id` bigint UNSIGNED NOT NULL COMMENT '所属学科ID',
  `title` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '题目标题/简述',
  `content` text CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '题目正文内容',
  `question_type` enum('SINGLE','MULTIPLE','FILL','ESSAY') CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'SINGLE' COMMENT '题目类型：单选、多选、填空、问答',
  `options` json NULL COMMENT '选择题选项 (JSON数组)',
  `answer` text CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL COMMENT '参考答案',
  `analysis` text CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL COMMENT '题目解析',
  `difficulty` enum('EASY','MEDIUM','HARD','VERY_HARD') CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'MEDIUM' COMMENT '难度等级',
  `creator_id` bigint UNSIGNED NOT NULL COMMENT '创建者ID',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `deleted_at` datetime NULL DEFAULT NULL,
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_subject`(`subject_id`) USING BTREE,
  INDEX `fk_exercise_creator`(`creator_id`) USING BTREE,
  CONSTRAINT `fk_exercise_creator` FOREIGN KEY (`creator_id`) REFERENCES `user` (`id`) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT `fk_exercise_subject` FOREIGN KEY (`subject_id`) REFERENCES `subject` (`id`) ON DELETE CASCADE ON UPDATE RESTRICT
) ENGINE = InnoDB AUTO_INCREMENT = 1 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '多学科综合练习题库表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of exercise_question
-- ----------------------------

-- ----------------------------
-- Table structure for exercise_submission
-- ----------------------------
DROP TABLE IF EXISTS `exercise_submission`;
CREATE TABLE `exercise_submission`  (
  `id` bigint UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '练习提交ID',
  `user_id` bigint UNSIGNED NOT NULL COMMENT '用户ID',
  `question_id` bigint UNSIGNED NOT NULL COMMENT '题目ID',
  `user_answer` text CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL COMMENT '用户提交的答案',
  `is_correct` tinyint(1) NULL DEFAULT NULL COMMENT '判题结果：1正确，0错误',
  `score` decimal(5, 2) NULL DEFAULT 0.00 COMMENT '得分',
  `submitted_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_user_question`(`user_id`, `question_id`) USING BTREE,
  INDEX `fk_submission_question_ex`(`question_id`) USING BTREE,
  CONSTRAINT `fk_submission_question_ex` FOREIGN KEY (`question_id`) REFERENCES `exercise_question` (`id`) ON DELETE CASCADE ON UPDATE RESTRICT,
  CONSTRAINT `fk_submission_user_ex` FOREIGN KEY (`user_id`) REFERENCES `user` (`id`) ON DELETE CASCADE ON UPDATE RESTRICT
) ENGINE = InnoDB AUTO_INCREMENT = 1 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '非编程类练习提交记录表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of exercise_submission
-- ----------------------------

-- ----------------------------
-- Table structure for file_record
-- ----------------------------
DROP TABLE IF EXISTS `file_record`;
CREATE TABLE `file_record`  (
  `id` bigint UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '文件记录ID',
  `file_name` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '原始文件名',
  `file_key` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT 'COS存储key',
  `file_url` varchar(1000) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '文件访问URL',
  `file_type` enum('IMAGE','VIDEO','DOCUMENT') CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '文件类型',
  `mime_type` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT 'MIME类型',
  `file_size` bigint NOT NULL COMMENT '文件大小(字节)',
  `md5_hash` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT 'MD5哈希值',
  `uploader_id` bigint UNSIGNED NOT NULL COMMENT '上传者ID',
  `module` enum('USER_AVATAR','ARTICLE_COVER','VIDEO_FILE','COURSE_MATERIAL','ASSIGNMENT_ATTACHMENT') CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '所属模块',
  `module_id` bigint UNSIGNED NULL DEFAULT NULL COMMENT '模块ID',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `deleted_at` datetime NULL DEFAULT NULL COMMENT '删除时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_uploader_id`(`uploader_id`) USING BTREE,
  INDEX `idx_module`(`module`, `module_id`) USING BTREE,
  INDEX `idx_created_at`(`created_at`) USING BTREE,
  INDEX `idx_deleted_at`(`deleted_at`) USING BTREE,
  CONSTRAINT `fk_file_uploader` FOREIGN KEY (`uploader_id`) REFERENCES `user` (`id`) ON DELETE CASCADE ON UPDATE RESTRICT
) ENGINE = InnoDB AUTO_INCREMENT = 16 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '文件上传记录表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of file_record
-- ----------------------------
INSERT INTO `file_record` VALUES (1, '1.png', 'article/cover/095d8f7f-f400-4135-a8b1-fe2da512fd57.png', 'https://ai-teach-1398174647.cos.ap-nanjing.myqcloud.com/article/cover/095d8f7f-f400-4135-a8b1-fe2da512fd57.png', 'IMAGE', 'image/png', 3443491, '0c5657286dab8bc6d276c3268c7d4f87', 4, 'ARTICLE_COVER', 4, '2026-02-03 03:17:49', NULL);
INSERT INTO `file_record` VALUES (2, '1.png', 'article/cover/3f5d5f88-02a4-47a9-b202-2ead3ffc9303.png', 'https://ai-teach-1398174647.cos.ap-nanjing.myqcloud.com/article/cover/3f5d5f88-02a4-47a9-b202-2ead3ffc9303.png', 'IMAGE', 'image/png', 3443491, '0c5657286dab8bc6d276c3268c7d4f87', 4, 'ARTICLE_COVER', 4, '2026-02-03 03:19:06', NULL);
INSERT INTO `file_record` VALUES (3, '1.png', 'avatar/29e371c7-92a1-486e-9670-de910adde0fd.png', 'https://ai-teach-1398174647.cos.ap-nanjing.myqcloud.com/avatar/29e371c7-92a1-486e-9670-de910adde0fd.png', 'IMAGE', 'image/png', 3443491, '0c5657286dab8bc6d276c3268c7d4f87', 4, 'USER_AVATAR', 4, '2026-02-03 03:22:50', NULL);
INSERT INTO `file_record` VALUES (4, '1.png', 'article/cover/150c55d7-5bb2-4d3a-ba69-3f9f29051f14.png', 'https://ai-teach-1398174647.cos.ap-nanjing.myqcloud.com/article/cover/150c55d7-5bb2-4d3a-ba69-3f9f29051f14.png', 'IMAGE', 'image/png', 3443491, '0c5657286dab8bc6d276c3268c7d4f87', 4, 'ARTICLE_COVER', 0, '2026-02-03 03:23:23', NULL);
INSERT INTO `file_record` VALUES (5, '屏幕录制 2026-02-05 000131.mp4', 'video/dc5a1d33-5414-4ddb-bf9a-380aee17eda3.mp4', 'https://ai-teach-1398174647.cos.ap-nanjing.myqcloud.com/video/dc5a1d33-5414-4ddb-bf9a-380aee17eda3.mp4', 'VIDEO', 'video/mp4', 1287160, '63076b5936a17a695363f9e502d2a4dc', 4, 'VIDEO_FILE', 0, '2026-02-05 00:06:16', NULL);
INSERT INTO `file_record` VALUES (6, '屏幕录制 2026-02-05 000131.mp4', 'video/507243aa-a97e-4cd4-9f90-3a58faf219ba.mp4', 'https://ai-teach-1398174647.cos.ap-nanjing.myqcloud.com/video/507243aa-a97e-4cd4-9f90-3a58faf219ba.mp4', 'VIDEO', 'video/mp4', 1287160, '63076b5936a17a695363f9e502d2a4dc', 4, 'VIDEO_FILE', 0, '2026-02-05 00:07:43', NULL);
INSERT INTO `file_record` VALUES (7, '屏幕录制 2026-02-05 000131.mp4', 'video/f843aeb7-00c3-4ed8-9d31-35b127bb4071.mp4', 'https://ai-teach-1398174647.cos.ap-nanjing.myqcloud.com/video/f843aeb7-00c3-4ed8-9d31-35b127bb4071.mp4', 'VIDEO', 'video/mp4', 1287160, '63076b5936a17a695363f9e502d2a4dc', 4, 'VIDEO_FILE', 0, '2026-02-05 00:11:33', NULL);
INSERT INTO `file_record` VALUES (8, '屏幕录制 2026-02-05 000131.mp4', 'video/648fc28a-a4e7-4f5f-88a4-4432678df4e6.mp4', 'https://ai-teach-1398174647.cos.ap-nanjing.myqcloud.com/video/648fc28a-a4e7-4f5f-88a4-4432678df4e6.mp4', 'VIDEO', 'video/mp4', 1287160, '63076b5936a17a695363f9e502d2a4dc', 4, 'VIDEO_FILE', 0, '2026-02-05 00:20:46', NULL);
INSERT INTO `file_record` VALUES (9, '1.png', 'article/cover/d3e27a91-fbf9-43f2-b060-f9136faa9194.png', 'https://ai-teach-1398174647.cos.ap-nanjing.myqcloud.com/article/cover/d3e27a91-fbf9-43f2-b060-f9136faa9194.png', 'IMAGE', 'image/png', 3443491, '0c5657286dab8bc6d276c3268c7d4f87', 4, 'ARTICLE_COVER', 0, '2026-02-05 00:24:40', NULL);
INSERT INTO `file_record` VALUES (10, '1.png', 'article/cover/95a7b67c-f8c7-43f9-853d-674e19876c55.png', 'https://ai-teach-1398174647.cos.ap-nanjing.myqcloud.com/article/cover/95a7b67c-f8c7-43f9-853d-674e19876c55.png', 'IMAGE', 'image/png', 3443491, '0c5657286dab8bc6d276c3268c7d4f87', 4, 'ARTICLE_COVER', 0, '2026-02-05 00:35:21', NULL);
INSERT INTO `file_record` VALUES (11, '屏幕录制 2026-02-05 000131.mp4', 'video/78f0249e-4188-40ac-8eaa-6191fb940ea1.mp4', 'https://ai-teach-1398174647.cos.ap-nanjing.myqcloud.com/video/78f0249e-4188-40ac-8eaa-6191fb940ea1.mp4', 'VIDEO', 'video/mp4', 1287160, '63076b5936a17a695363f9e502d2a4dc', 4, 'VIDEO_FILE', 0, '2026-02-05 00:35:37', NULL);
INSERT INTO `file_record` VALUES (12, '屏幕录制 2026-02-05 000131.mp4', 'video/389e1ea1-6971-4116-baca-e2f24f3c37f6.mp4', 'https://ai-teach-1398174647.cos.ap-nanjing.myqcloud.com/video/389e1ea1-6971-4116-baca-e2f24f3c37f6.mp4', 'VIDEO', 'video/mp4', 1287160, '63076b5936a17a695363f9e502d2a4dc', 1, 'VIDEO_FILE', 0, '2026-02-05 01:27:46', NULL);
INSERT INTO `file_record` VALUES (13, '屏幕截图 2024-11-10 213645 - 副本.png', 'article/cover/a929cf59-31b8-4d50-94e9-8f1762dc1184.png', 'https://ai-teach-1398174647.cos.ap-nanjing.myqcloud.com/article/cover/a929cf59-31b8-4d50-94e9-8f1762dc1184.png', 'IMAGE', 'image/png', 502423, '2a7d126263ea732dd8f07cb5728f01cb', 1, 'ARTICLE_COVER', 0, '2026-02-05 01:27:56', NULL);
INSERT INTO `file_record` VALUES (14, 'c92b503f4c8fc4de9c8556b741f59c8d.mp4', 'video/92bf9d2c-0957-44f7-94c2-8b7bcbccaf8c.mp4', 'https://ai-teach-1398174647.cos.ap-nanjing.myqcloud.com/video/92bf9d2c-0957-44f7-94c2-8b7bcbccaf8c.mp4', 'VIDEO', 'video/mp4', 3178904, '24ffbc6d9dece290f838c372d29dbafd', 4, 'VIDEO_FILE', 0, '2026-02-05 02:16:51', NULL);
INSERT INTO `file_record` VALUES (15, 'ff63edc3-5aa7-4b67-955a-afabf355a37d.png', 'avatar/1962275c-7ff0-4bc1-b6a0-3e16333d67c3.png', 'https://ai-teach-1398174647.cos.ap-nanjing.myqcloud.com/avatar/1962275c-7ff0-4bc1-b6a0-3e16333d67c3.png', 'IMAGE', 'image/png', 87186, '200e0bd75b0150893f627c70d525778c', 5, 'USER_AVATAR', 5, '2026-02-05 03:54:26', NULL);

-- ----------------------------
-- Table structure for operation_log
-- ----------------------------
DROP TABLE IF EXISTS `operation_log`;
CREATE TABLE `operation_log`  (
  `id` bigint UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '日志ID',
  `trace_id` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '请求跟踪ID',
  `user_id` bigint UNSIGNED NULL DEFAULT NULL COMMENT '操作用户ID',
  `operation_type` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '操作类型',
  `operation_target` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '操作目标',
  `operation_detail` text CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL COMMENT '操作详情',
  `request_method` varchar(10) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT 'HTTP请求方法',
  `request_url` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '请求URL',
  `request_params` json NULL COMMENT '请求参数',
  `user_agent` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '用户代理',
  `client_ip` varchar(45) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '客户端IP',
  `status_code` int NULL DEFAULT NULL COMMENT '响应状态码',
  `response_time` int NULL DEFAULT NULL COMMENT '响应时间(毫秒)',
  `error_message` text CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL COMMENT '错误信息',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_user_id`(`user_id`) USING BTREE,
  INDEX `idx_operation_type`(`operation_type`) USING BTREE,
  INDEX `idx_operation_target`(`operation_target`) USING BTREE,
  INDEX `idx_created_at`(`created_at`) USING BTREE,
  INDEX `idx_trace_id`(`trace_id`) USING BTREE,
  CONSTRAINT `fk_log_user` FOREIGN KEY (`user_id`) REFERENCES `user` (`id`) ON DELETE SET NULL ON UPDATE RESTRICT
) ENGINE = InnoDB AUTO_INCREMENT = 1 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '系统操作日志表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of operation_log
-- ----------------------------

-- ----------------------------
-- Table structure for permission
-- ----------------------------
DROP TABLE IF EXISTS `permission`;
CREATE TABLE `permission`  (
  `id` bigint UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '权限ID',
  `perm_code` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '权限代码，如user:create',
  `perm_name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '权限名称',
  `module` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '所属模块，如user、course',
  `resource_type` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '资源类型，如MENU、API、BUTTON',
  `resource_url` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '资源URL或路径',
  `description` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '权限描述',
  `parent_id` bigint UNSIGNED NULL DEFAULT NULL COMMENT '父权限ID',
  `sort_order` int NOT NULL DEFAULT 0 COMMENT '排序序号',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `deleted_at` datetime NULL DEFAULT NULL,
  `deleted_by` bigint UNSIGNED NULL DEFAULT NULL,
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_perm_code_deleted`(`perm_code`, `deleted_at`) USING BTREE,
  INDEX `idx_module_resource`(`module`, `resource_type`) USING BTREE,
  INDEX `idx_parent_id`(`parent_id`) USING BTREE,
  INDEX `idx_sort_order`(`sort_order`) USING BTREE,
  INDEX `idx_deleted_at`(`deleted_at`) USING BTREE,
  CONSTRAINT `fk_permission_parent` FOREIGN KEY (`parent_id`) REFERENCES `permission` (`id`) ON DELETE SET NULL ON UPDATE RESTRICT
) ENGINE = InnoDB AUTO_INCREMENT = 1 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '系统权限表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of permission
-- ----------------------------

-- ----------------------------
-- Table structure for programming_question
-- ----------------------------
DROP TABLE IF EXISTS `programming_question`;
CREATE TABLE `programming_question`  (
  `id` bigint UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '题目ID',
  `question_code` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '题目唯一代码',
  `title` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '题目标题',
  `description` text CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '题目详细描述',
  `difficulty` enum('EASY','MEDIUM','HARD','VERY_HARD') CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'MEDIUM' COMMENT '难度等级',
  `subject` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'C_LANGUAGE' COMMENT '所属科目',
  `knowledge_tags` json NULL COMMENT '知识点标签数组',
  `template_code` text CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL COMMENT '初始代码模板',
  `constraints` json NULL COMMENT '约束条件，如禁止使用的函数、必须使用的算法等',
  `input_format` text CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL COMMENT '输入格式描述',
  `output_format` text CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL COMMENT '输出格式描述',
  `sample_input` text CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL COMMENT '样例输入',
  `sample_output` text CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL COMMENT '样例输出',
  `hint` text CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL COMMENT '解题提示',
  `time_limit` int NOT NULL DEFAULT 2000 COMMENT '时间限制(毫秒)',
  `memory_limit` int NOT NULL DEFAULT 256 COMMENT '内存限制(MB)',
  `source` enum('AI_GENERATED','TEACHER_CREATED','SYSTEM','IMPORTED') CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'TEACHER_CREATED' COMMENT '题目来源',
  `ai_generation_params` json NULL COMMENT 'AI生成时的参数',
  `is_public` tinyint(1) NOT NULL DEFAULT 0 COMMENT '是否公开，1=是，0=否',
  `creator_id` bigint UNSIGNED NOT NULL COMMENT '创建者ID',
  `course_id` bigint UNSIGNED NULL DEFAULT NULL COMMENT '所属课程ID',
  `usage_count` int NOT NULL DEFAULT 0 COMMENT '使用次数统计',
  `avg_score` decimal(5, 2) NULL DEFAULT NULL COMMENT '平均得分',
  `avg_time_spent` int NULL DEFAULT NULL COMMENT '平均耗时(秒)',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `deleted_at` datetime NULL DEFAULT NULL,
  `deleted_by` bigint UNSIGNED NULL DEFAULT NULL,
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_question_code_deleted`(`question_code`, `deleted_at`) USING BTREE,
  INDEX `idx_difficulty_subject`(`difficulty`, `subject`) USING BTREE,
  INDEX `idx_creator_id`(`creator_id`) USING BTREE,
  INDEX `idx_course_id`(`course_id`) USING BTREE,
  INDEX `idx_is_public`(`is_public`) USING BTREE,
  INDEX `idx_usage_count`(`usage_count`) USING BTREE,
  INDEX `idx_deleted_at`(`deleted_at`) USING BTREE,
  FULLTEXT INDEX `ft_title_description`(`title`, `description`),
  CONSTRAINT `fk_question_course` FOREIGN KEY (`course_id`) REFERENCES `course` (`id`) ON DELETE SET NULL ON UPDATE RESTRICT,
  CONSTRAINT `fk_question_creator` FOREIGN KEY (`creator_id`) REFERENCES `user` (`id`) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE = InnoDB AUTO_INCREMENT = 1 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '编程题目表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of programming_question
-- ----------------------------

-- ----------------------------
-- Table structure for question_test_case
-- ----------------------------
DROP TABLE IF EXISTS `question_test_case`;
CREATE TABLE `question_test_case`  (
  `id` bigint UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '测试用例ID',
  `question_id` bigint UNSIGNED NOT NULL COMMENT '关联的题目ID',
  `case_name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '用例名称',
  `input_data` text CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '输入数据',
  `expected_output` text CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '期望输出',
  `is_hidden` tinyint(1) NOT NULL DEFAULT 0 COMMENT '是否为隐藏用例，1=是，0=否',
  `weight` int NOT NULL DEFAULT 10 COMMENT '用例权重(分值)',
  `timeout` int NULL DEFAULT NULL COMMENT '单独的超时设置(毫秒)，NULL则使用题目默认',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `deleted_at` datetime NULL DEFAULT NULL,
  `deleted_by` bigint UNSIGNED NULL DEFAULT NULL,
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_question_id`(`question_id`) USING BTREE,
  INDEX `idx_is_hidden`(`is_hidden`) USING BTREE,
  INDEX `idx_deleted_at`(`deleted_at`) USING BTREE,
  CONSTRAINT `fk_test_case_question` FOREIGN KEY (`question_id`) REFERENCES `programming_question` (`id`) ON DELETE CASCADE ON UPDATE RESTRICT
) ENGINE = InnoDB AUTO_INCREMENT = 1 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '题目测试用例表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of question_test_case
-- ----------------------------

-- ----------------------------
-- Table structure for role
-- ----------------------------
DROP TABLE IF EXISTS `role`;
CREATE TABLE `role`  (
  `id` bigint UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '角色ID',
  `role_code` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '角色代码，如ROLE_STUDENT',
  `role_name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '角色显示名称',
  `description` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '角色描述',
  `is_system` tinyint(1) NOT NULL DEFAULT 0 COMMENT '是否为系统内置角色，1=是，0=否',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `deleted_at` datetime NULL DEFAULT NULL COMMENT '软删除时间',
  `deleted_by` bigint UNSIGNED NULL DEFAULT NULL,
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_role_code_deleted`(`role_code`, `deleted_at`) USING BTREE,
  INDEX `idx_is_system`(`is_system`) USING BTREE,
  INDEX `idx_deleted_at`(`deleted_at`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 5 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '系统角色表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of role
-- ----------------------------
INSERT INTO `role` VALUES (1, 'ROLE_SUPER_ADMIN', '超级管理员', '系统最高权限管理员，可管理所有功能和用户', 1, '2026-01-25 20:44:19', '2026-01-25 20:44:19', NULL, NULL);
INSERT INTO `role` VALUES (2, 'ROLE_ADMIN', '系统管理员', '管理系统用户、角色、权限等基础数据', 1, '2026-01-25 20:44:19', '2026-01-25 20:44:19', NULL, NULL);
INSERT INTO `role` VALUES (3, 'ROLE_TEACHER', '教师', '可创建课程、班级，布置作业，批改作业', 1, '2026-01-25 20:44:19', '2026-01-25 20:44:19', NULL, NULL);
INSERT INTO `role` VALUES (4, 'ROLE_STUDENT', '学生', '可学习课程，完成作业，查看学习报告', 1, '2026-01-25 20:44:19', '2026-01-25 20:44:19', NULL, NULL);

-- ----------------------------
-- Table structure for role_permission
-- ----------------------------
DROP TABLE IF EXISTS `role_permission`;
CREATE TABLE `role_permission`  (
  `id` bigint UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '关联ID',
  `role_id` bigint UNSIGNED NOT NULL COMMENT '角色ID',
  `permission_id` bigint UNSIGNED NOT NULL COMMENT '权限ID',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `deleted_at` datetime NULL DEFAULT NULL,
  `deleted_by` bigint UNSIGNED NULL DEFAULT NULL,
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_role_permission_deleted`(`role_id`, `permission_id`, `deleted_at`) USING BTREE,
  INDEX `idx_role_id`(`role_id`) USING BTREE,
  INDEX `idx_permission_id`(`permission_id`) USING BTREE,
  INDEX `idx_deleted_at`(`deleted_at`) USING BTREE,
  CONSTRAINT `fk_role_permission_perm` FOREIGN KEY (`permission_id`) REFERENCES `permission` (`id`) ON DELETE CASCADE ON UPDATE RESTRICT,
  CONSTRAINT `fk_role_permission_role` FOREIGN KEY (`role_id`) REFERENCES `role` (`id`) ON DELETE CASCADE ON UPDATE RESTRICT
) ENGINE = InnoDB AUTO_INCREMENT = 1 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '角色权限关联表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of role_permission
-- ----------------------------

-- ----------------------------
-- Table structure for student_class
-- ----------------------------
DROP TABLE IF EXISTS `student_class`;
CREATE TABLE `student_class`  (
  `id` bigint UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '关联ID',
  `student_id` bigint UNSIGNED NOT NULL COMMENT '学生ID',
  `class_id` bigint UNSIGNED NOT NULL COMMENT '班级ID',
  `enrollment_status` enum('APPLIED','ENROLLED','WITHDRAWN','COMPLETED') CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'APPLIED' COMMENT '选课状态',
  `enrolled_at` datetime NULL DEFAULT NULL COMMENT '正式选课时间',
  `final_score` decimal(5, 2) NULL DEFAULT NULL COMMENT '最终成绩',
  `grade_point` decimal(3, 2) NULL DEFAULT NULL COMMENT '绩点',
  `ranking` int NULL DEFAULT NULL COMMENT '班级排名',
  `feedback` text CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL COMMENT '课程反馈',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `deleted_at` datetime NULL DEFAULT NULL,
  `deleted_by` bigint UNSIGNED NULL DEFAULT NULL,
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_student_class_deleted`(`student_id`, `class_id`, `deleted_at`) USING BTREE,
  INDEX `idx_student_id`(`student_id`) USING BTREE,
  INDEX `idx_class_id`(`class_id`) USING BTREE,
  INDEX `idx_enrollment_status`(`enrollment_status`) USING BTREE,
  INDEX `idx_final_score`(`final_score`) USING BTREE,
  INDEX `idx_deleted_at`(`deleted_at`) USING BTREE,
  CONSTRAINT `fk_student_class_class` FOREIGN KEY (`class_id`) REFERENCES `class` (`id`) ON DELETE CASCADE ON UPDATE RESTRICT,
  CONSTRAINT `fk_student_class_student` FOREIGN KEY (`student_id`) REFERENCES `user` (`id`) ON DELETE CASCADE ON UPDATE RESTRICT
) ENGINE = InnoDB AUTO_INCREMENT = 1 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '学生班级关联表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of student_class
-- ----------------------------

-- ----------------------------
-- Table structure for student_competency_profile
-- ----------------------------
DROP TABLE IF EXISTS `student_competency_profile`;
CREATE TABLE `student_competency_profile`  (
  `id` bigint UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '画像ID',
  `student_id` bigint UNSIGNED NOT NULL COMMENT '学生ID',
  `subject` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'C_LANGUAGE' COMMENT '科目',
  `overall_level` enum('BEGINNER','INTERMEDIATE','ADVANCED','EXPERT') CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'BEGINNER' COMMENT '总体水平',
  `knowledge_mastery` json NULL COMMENT '知识点掌握度',
  `skill_metrics` json NULL COMMENT '技能指标',
  `learning_patterns` json NULL COMMENT '学习模式分析',
  `weak_areas` json NULL COMMENT '薄弱领域',
  `strength_areas` json NULL COMMENT '优势领域',
  `recommended_topics` json NULL COMMENT '推荐学习主题',
  `predicted_score` decimal(5, 2) NULL DEFAULT NULL COMMENT '预测成绩',
  `last_updated` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '最后更新时间',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `deleted_at` datetime NULL DEFAULT NULL,
  `deleted_by` bigint UNSIGNED NULL DEFAULT NULL,
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_student_subject_deleted`(`student_id`, `subject`, `deleted_at`) USING BTREE,
  INDEX `idx_overall_level`(`overall_level`) USING BTREE,
  INDEX `idx_last_updated`(`last_updated`) USING BTREE,
  INDEX `idx_deleted_at`(`deleted_at`) USING BTREE,
  CONSTRAINT `fk_profile_student` FOREIGN KEY (`student_id`) REFERENCES `user` (`id`) ON DELETE CASCADE ON UPDATE RESTRICT
) ENGINE = InnoDB AUTO_INCREMENT = 1 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '学生能力画像表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of student_competency_profile
-- ----------------------------

-- ----------------------------
-- Table structure for subject
-- ----------------------------
DROP TABLE IF EXISTS `subject`;
CREATE TABLE `subject`  (
  `id` bigint UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '学科ID',
  `subject_name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '学科名称',
  `subject_code` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '学科代码，如 MATH, PHYSICS, PROG',
  `description` text CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL COMMENT '学科描述',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `deleted_at` datetime NULL DEFAULT NULL,
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_subject_code`(`subject_code`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 6 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '学科管理表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of subject
-- ----------------------------
INSERT INTO `subject` VALUES (1, '计算机科学', 'PROG', '包含编程语言、算法、数据结构等', '2026-02-05 00:18:54', '2026-02-05 00:18:54', NULL);
INSERT INTO `subject` VALUES (2, '高等数学', 'MATH', '包含微积分、线性代数等内容', '2026-02-05 00:18:54', '2026-02-05 00:18:54', NULL);
INSERT INTO `subject` VALUES (3, '大学物理', 'PHYSICS', '包含力学、热学、电磁学等内容', '2026-02-05 00:18:54', '2026-02-05 00:18:54', NULL);
INSERT INTO `subject` VALUES (4, '考研英语', 'ENGLISH', '包含词汇、阅读、写作等练习', '2026-02-05 00:18:54', '2026-02-05 00:18:54', NULL);
INSERT INTO `subject` VALUES (5, '四级英语', 'CET4', '四级英语学习', '2026-02-05 00:24:18', '2026-02-05 00:24:18', NULL);

-- ----------------------------
-- Table structure for user
-- ----------------------------
DROP TABLE IF EXISTS `user`;
CREATE TABLE `user`  (
  `id` bigint UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '用户ID，主键',
  `username` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '用户名，唯一标识',
  `email` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '邮箱，用于登录和通知',
  `phone` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '手机号',
  `password_hash` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '加密后的密码',
  `real_name` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '真实姓名',
  `avatar_url` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '头像URL地址',
  `user_type` enum('STUDENT','TEACHER','ADMIN','SUPER_ADMIN') CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'STUDENT' COMMENT '用户类型',
  `status` enum('ACTIVE','INACTIVE','SUSPENDED') CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'ACTIVE' COMMENT '账户状态',
  `last_login_at` datetime NULL DEFAULT NULL COMMENT '最后登录时间',
  `last_login_ip` varchar(45) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '最后登录IP地址',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '记录创建时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '记录最后更新时间',
  `deleted_at` datetime NULL DEFAULT NULL COMMENT '软删除时间，0表示未删除',
  `deleted_by` bigint UNSIGNED NULL DEFAULT NULL COMMENT '执行软删除操作的用户ID',
  PRIMARY KEY (`id`, `password_hash`) USING BTREE,
  UNIQUE INDEX `uk_username_deleted`(`username`, `deleted_at`) USING BTREE,
  UNIQUE INDEX `uk_email_deleted`(`email`, `deleted_at`) USING BTREE,
  INDEX `idx_user_type_status`(`user_type`, `status`) USING BTREE,
  INDEX `idx_created_at`(`created_at`) USING BTREE,
  INDEX `idx_deleted_at`(`deleted_at`) USING BTREE,
  INDEX `idx_email_status`(`email`, `status`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 7 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '用户信息表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of user
-- ----------------------------
INSERT INTO `user` VALUES (1, 'superadmin', 'admin@aiteach.com', NULL, '$2a$10$l/D3lbt4hwL69QuPHoHKGeWAyniDgzIARkRjtLL47QklCku2FB46C', '系统管理员', NULL, 'SUPER_ADMIN', 'ACTIVE', '2026-02-05 01:18:36', NULL, '2026-01-25 20:44:19', '2026-01-28 16:50:14', NULL, NULL);
INSERT INTO `user` VALUES (4, 'chenao', '991986917@qq.com', '18112345678', '$2a$10$I44ZVzyaXQGrHTnXrQpWwueioX1e3kXlVAMizZvFLUDVZRiqSz6Qi', '11', 'https://ai-teach-1398174647.cos.ap-nanjing.myqcloud.com/avatar/29e371c7-92a1-486e-9670-de910adde0fd.png', 'ADMIN', 'ACTIVE', '2026-02-05 20:26:42', NULL, '2026-01-27 01:10:16', '2026-01-27 23:40:06', NULL, NULL);
INSERT INTO `user` VALUES (5, 'student', '123@abc.email', NULL, '$2a$10$III//yz821lddrjE8cphSOCy98qm2LCrDGrA2NISCD3A08kImzy5u', NULL, 'https://ai-teach-1398174647.cos.ap-nanjing.myqcloud.com/avatar/1962275c-7ff0-4bc1-b6a0-3e16333d67c3.png', 'STUDENT', 'ACTIVE', '2026-02-05 03:24:11', NULL, '2026-02-01 01:02:35', '2026-02-01 01:02:52', NULL, NULL);
INSERT INTO `user` VALUES (6, 'teacher', 'tea@abc.com', '18112345678', '$2a$10$iVw5B/8.7HdnE5uIObPjOeX1dIHhBFCoLNKoOGE00eNO6yKR8p2DS', 'asd', NULL, 'TEACHER', 'ACTIVE', '2026-02-05 20:16:30', NULL, '2026-02-01 23:30:02', '2026-02-01 23:30:02', NULL, NULL);

-- ----------------------------
-- Table structure for user_role
-- ----------------------------
DROP TABLE IF EXISTS `user_role`;
CREATE TABLE `user_role`  (
  `id` bigint UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '关联ID',
  `user_id` bigint UNSIGNED NOT NULL COMMENT '用户ID',
  `role_id` bigint UNSIGNED NOT NULL COMMENT '角色ID',
  `assigned_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '分配时间',
  `assigned_by` bigint UNSIGNED NULL DEFAULT NULL COMMENT '分配操作人',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `deleted_at` datetime NULL DEFAULT NULL,
  `deleted_by` bigint UNSIGNED NULL DEFAULT NULL,
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_user_role_deleted`(`user_id`, `role_id`, `deleted_at`) USING BTREE,
  INDEX `idx_user_id`(`user_id`) USING BTREE,
  INDEX `idx_role_id`(`role_id`) USING BTREE,
  INDEX `idx_deleted_at`(`deleted_at`) USING BTREE,
  CONSTRAINT `fk_user_role_role` FOREIGN KEY (`role_id`) REFERENCES `role` (`id`) ON DELETE CASCADE ON UPDATE RESTRICT,
  CONSTRAINT `fk_user_role_user` FOREIGN KEY (`user_id`) REFERENCES `user` (`id`) ON DELETE CASCADE ON UPDATE RESTRICT
) ENGINE = InnoDB AUTO_INCREMENT = 9 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '用户角色关联表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of user_role
-- ----------------------------
INSERT INTO `user_role` VALUES (1, 1, 1, '2026-01-25 20:44:19', 1, '2026-01-25 20:44:19', '2026-01-25 20:44:19', NULL, NULL);
INSERT INTO `user_role` VALUES (2, 4, 4, '2026-01-27 01:10:14', NULL, '2026-01-27 01:10:16', '2026-01-28 20:15:23', '2026-01-28 20:15:23', NULL);
INSERT INTO `user_role` VALUES (3, 4, 2, '2026-01-28 20:15:24', 1, '2026-01-28 20:15:24', '2026-01-28 20:15:24', NULL, NULL);
INSERT INTO `user_role` VALUES (4, 5, 4, '2026-02-01 01:02:34', NULL, '2026-02-01 01:02:35', '2026-02-01 01:02:35', NULL, NULL);
INSERT INTO `user_role` VALUES (5, 6, 4, '2026-02-01 23:30:01', NULL, '2026-02-01 23:30:02', '2026-02-01 23:30:54', '2026-02-01 23:30:54', NULL);
INSERT INTO `user_role` VALUES (6, 6, 3, '2026-02-01 23:30:55', 4, '2026-02-01 23:30:55', '2026-02-05 02:26:26', '2026-02-05 02:26:26', NULL);
INSERT INTO `user_role` VALUES (7, 6, 4, '2026-02-05 02:26:27', 4, '2026-02-05 02:26:27', '2026-02-05 02:26:34', '2026-02-05 02:26:34', NULL);
INSERT INTO `user_role` VALUES (8, 6, 3, '2026-02-05 02:26:35', 4, '2026-02-05 02:26:35', '2026-02-05 02:26:35', NULL, NULL);

-- ----------------------------
-- Table structure for user_video_interaction
-- ----------------------------
DROP TABLE IF EXISTS `user_video_interaction`;
CREATE TABLE `user_video_interaction`  (
  `id` bigint UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `user_id` bigint UNSIGNED NOT NULL COMMENT '用户ID',
  `video_id` bigint UNSIGNED NOT NULL COMMENT '视频ID',
  `interaction_type` enum('LIKE','COLLECT','SHARE','UNLIKE','CANCEL_COLLECT') CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '交互类型：LIKE(点赞)、COLLECT(收藏)、SHARE(分享)、UNLIKE(取消点赞)、CANCEL_COLLECT(取消收藏)',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted_at` datetime NULL DEFAULT NULL COMMENT '软删除时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_user_video_type`(`user_id`, `video_id`, `interaction_type`, `deleted_at`) USING BTREE,
  INDEX `idx_user_id`(`user_id`) USING BTREE,
  INDEX `idx_video_id`(`video_id`) USING BTREE,
  INDEX `idx_interaction_type`(`interaction_type`) USING BTREE,
  INDEX `idx_created_at`(`created_at`) USING BTREE,
  CONSTRAINT `fk_interaction_user` FOREIGN KEY (`user_id`) REFERENCES `user` (`id`) ON DELETE CASCADE ON UPDATE RESTRICT,
  CONSTRAINT `fk_interaction_video` FOREIGN KEY (`video_id`) REFERENCES `video` (`id`) ON DELETE CASCADE ON UPDATE RESTRICT
) ENGINE = InnoDB AUTO_INCREMENT = 14 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '用户视频交互记录表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of user_video_interaction
-- ----------------------------
INSERT INTO `user_video_interaction` VALUES (1, 1, 4, 'LIKE', '2026-02-05 01:30:15', '2026-02-05 01:30:15', NULL);
INSERT INTO `user_video_interaction` VALUES (2, 1, 4, 'COLLECT', '2026-02-05 01:30:16', '2026-02-05 01:30:17', '2026-02-05 01:30:17');
INSERT INTO `user_video_interaction` VALUES (3, 5, 5, 'COLLECT', '2026-02-05 03:47:26', '2026-02-05 03:47:32', '2026-02-05 03:47:32');
INSERT INTO `user_video_interaction` VALUES (4, 5, 5, 'COLLECT', '2026-02-05 03:47:33', '2026-02-05 03:47:35', '2026-02-05 03:47:35');
INSERT INTO `user_video_interaction` VALUES (5, 5, 5, 'COLLECT', '2026-02-05 03:47:38', '2026-02-05 03:47:38', '2026-02-05 03:47:38');
INSERT INTO `user_video_interaction` VALUES (6, 5, 5, 'COLLECT', '2026-02-05 03:47:40', '2026-02-05 03:47:47', '2026-02-05 03:47:47');
INSERT INTO `user_video_interaction` VALUES (7, 5, 5, 'COLLECT', '2026-02-05 03:47:49', '2026-02-05 03:47:53', '2026-02-05 03:47:53');
INSERT INTO `user_video_interaction` VALUES (8, 5, 5, 'COLLECT', '2026-02-05 03:47:56', '2026-02-05 03:48:08', '2026-02-05 03:48:08');
INSERT INTO `user_video_interaction` VALUES (9, 5, 5, 'COLLECT', '2026-02-05 03:48:09', '2026-02-05 03:48:09', '2026-02-05 03:48:09');
INSERT INTO `user_video_interaction` VALUES (10, 5, 5, 'COLLECT', '2026-02-05 03:48:11', '2026-02-05 03:48:11', '2026-02-05 03:48:11');
INSERT INTO `user_video_interaction` VALUES (11, 5, 5, 'LIKE', '2026-02-05 03:48:18', '2026-02-05 03:48:19', '2026-02-05 03:48:19');
INSERT INTO `user_video_interaction` VALUES (12, 5, 5, 'LIKE', '2026-02-05 03:48:21', '2026-02-05 03:48:25', '2026-02-05 03:48:25');
INSERT INTO `user_video_interaction` VALUES (13, 4, 5, 'COLLECT', '2026-02-05 19:51:40', '2026-02-05 19:51:40', NULL);

-- ----------------------------
-- Table structure for video
-- ----------------------------
DROP TABLE IF EXISTS `video`;
CREATE TABLE `video`  (
  `id` bigint UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '视频ID',
  `title` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '视频标题',
  `description` text CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL COMMENT '视频描述',
  `video_url` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '视频存储地址',
  `cover_url` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '视频封面图地址',
  `uploader_id` bigint UNSIGNED NOT NULL COMMENT '上传者ID（关联user.id）',
  `subject_id` bigint UNSIGNED NULL DEFAULT NULL COMMENT '所属学科ID',
  `view_count` int UNSIGNED NOT NULL DEFAULT 0 COMMENT '累计播放量',
  `duration` int UNSIGNED NULL DEFAULT 0 COMMENT '视频时长(秒)',
  `status` enum('DRAFT','PUBLISHED','OFFLINE','REJECTED','PROCESSING') CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'DRAFT' COMMENT '视频状态',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `deleted_at` datetime NULL DEFAULT NULL,
  `deleted_by` bigint UNSIGNED NULL DEFAULT NULL,
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_uploader`(`uploader_id`) USING BTREE,
  INDEX `idx_subject`(`subject_id`) USING BTREE,
  INDEX `idx_status_subject`(`status`, `subject_id`) USING BTREE,
  CONSTRAINT `fk_video_subject` FOREIGN KEY (`subject_id`) REFERENCES `subject` (`id`) ON DELETE SET NULL ON UPDATE RESTRICT,
  CONSTRAINT `fk_video_uploader` FOREIGN KEY (`uploader_id`) REFERENCES `user` (`id`) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE = InnoDB AUTO_INCREMENT = 6 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '视频资源中心表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of video
-- ----------------------------
INSERT INTO `video` VALUES (1, '开发', '', 'https://ai-teach-1398174647.cos.ap-nanjing.myqcloud.com/video/f843aeb7-00c3-4ed8-9d31-35b127bb4071.mp4', '', 4, 1, 0, 0, 'PUBLISHED', '2026-02-05 00:19:47', '2026-02-05 00:36:42', NULL, NULL);
INSERT INTO `video` VALUES (2, '1', '', 'https://ai-teach-1398174647.cos.ap-nanjing.myqcloud.com/video/648fc28a-a4e7-4f5f-88a4-4432678df4e6.mp4', '', 4, 1, 0, 0, 'REJECTED', '2026-02-05 00:20:51', '2026-02-05 00:20:51', NULL, NULL);
INSERT INTO `video` VALUES (3, '111', '', 'https://ai-teach-1398174647.cos.ap-nanjing.myqcloud.com/video/78f0249e-4188-40ac-8eaa-6191fb940ea1.mp4', '', 4, 1, 0, 0, 'PUBLISHED', '2026-02-05 00:35:46', '2026-02-05 00:35:46', NULL, NULL);
INSERT INTO `video` VALUES (4, '111', '', 'https://ai-teach-1398174647.cos.ap-nanjing.myqcloud.com/video/389e1ea1-6971-4116-baca-e2f24f3c37f6.mp4', 'https://ai-teach-1398174647.cos.ap-nanjing.myqcloud.com/article/cover/a929cf59-31b8-4d50-94e9-8f1762dc1184.png', 1, 1, 0, 3, 'PUBLISHED', '2026-02-05 01:28:13', '2026-02-05 01:28:13', NULL, NULL);
INSERT INTO `video` VALUES (5, '抖音', '', 'https://ai-teach-1398174647.cos.ap-nanjing.myqcloud.com/video/92bf9d2c-0957-44f7-94c2-8b7bcbccaf8c.mp4', '', 4, 1, 0, 0, 'PUBLISHED', '2026-02-05 02:17:10', '2026-02-05 02:17:10', NULL, NULL);

-- ----------------------------
-- View structure for v_active_users
-- ----------------------------
DROP VIEW IF EXISTS `v_active_users`;
CREATE ALGORITHM = UNDEFINED SQL SECURITY DEFINER VIEW `v_active_users` AS select `u`.`id` AS `id`,`u`.`username` AS `username`,`u`.`email` AS `email`,`u`.`real_name` AS `real_name`,`u`.`user_type` AS `user_type`,`u`.`status` AS `status`,`u`.`last_login_at` AS `last_login_at`,count(distinct `sc`.`class_id`) AS `enrolled_classes_count`,count(distinct `cs`.`id`) AS `total_submissions` from ((`user` `u` left join `student_class` `sc` on(((`u`.`id` = `sc`.`student_id`) and (`sc`.`enrollment_status` = 'ENROLLED') and (`sc`.`deleted_at` is null)))) left join `code_submission` `cs` on(((`u`.`id` = `cs`.`user_id`) and (`cs`.`deleted_at` is null)))) where (`u`.`deleted_at` is null) group by `u`.`id`;

-- ----------------------------
-- View structure for v_question_statistics
-- ----------------------------
DROP VIEW IF EXISTS `v_question_statistics`;
CREATE ALGORITHM = UNDEFINED SQL SECURITY DEFINER VIEW `v_question_statistics` AS select `pq`.`id` AS `id`,`pq`.`question_code` AS `question_code`,`pq`.`title` AS `title`,`pq`.`difficulty` AS `difficulty`,`pq`.`subject` AS `subject`,`pq`.`usage_count` AS `usage_count`,`pq`.`avg_score` AS `avg_score`,`pq`.`avg_time_spent` AS `avg_time_spent`,count(distinct `cs`.`id`) AS `recent_submissions`,avg(`cs`.`score`) AS `recent_avg_score`,((sum((case when (`cs`.`score` >= 60) then 1 else 0 end)) / count(0)) * 100) AS `pass_rate` from (`programming_question` `pq` left join `code_submission` `cs` on(((`pq`.`id` = `cs`.`question_id`) and (`cs`.`submitted_at` >= (now() - interval 30 day)) and (`cs`.`deleted_at` is null)))) where (`pq`.`deleted_at` is null) group by `pq`.`id`;

-- ----------------------------
-- Procedure structure for cleanup_soft_deleted_data
-- ----------------------------
DROP PROCEDURE IF EXISTS `cleanup_soft_deleted_data`;
delimiter ;;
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
END
;;
delimiter ;

-- ----------------------------
-- Event structure for event_cleanup_soft_deleted
-- ----------------------------
DROP EVENT IF EXISTS `event_cleanup_soft_deleted`;
delimiter ;;
CREATE EVENT `event_cleanup_soft_deleted`
ON SCHEDULE
EVERY '1' DAY STARTS '2026-01-26 03:00:00'
DO CALL cleanup_soft_deleted_data()
;;
delimiter ;

SET FOREIGN_KEY_CHECKS = 1;
