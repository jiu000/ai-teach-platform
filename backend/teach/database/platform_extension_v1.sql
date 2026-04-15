/*
 AI 综合学习平台 数据库扩展脚本 (V2.0)
 适用需求：视频中心、多学科练习、学科管理
*/

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- ----------------------------
-- Table structure for subject
-- ----------------------------
DROP TABLE IF EXISTS `subject`;
CREATE TABLE `subject` (
  `id` bigint UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '学科ID',
  `subject_name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '学科名称',
  `subject_code` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '学科代码，如 MATH, PHYSICS, PROG',
  `description` text CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci COMMENT '学科描述',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `deleted_at` datetime DEFAULT NULL,
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_subject_code`(`subject_code`) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '学科管理表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Table structure for video
-- ----------------------------
DROP TABLE IF EXISTS `video`;
CREATE TABLE `video` (
  `id` bigint UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '视频ID',
  `title` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '视频标题',
  `description` text CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci COMMENT '视频描述',
  `video_url` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '视频存储地址',
  `cover_url` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '视频封面图地址',
  `uploader_id` bigint UNSIGNED NOT NULL COMMENT '上传者ID（关联user.id）',
  `subject_id` bigint UNSIGNED DEFAULT NULL COMMENT '所属学科ID',
  `view_count` int UNSIGNED NOT NULL DEFAULT 0 COMMENT '累计播放量',
  `duration` int UNSIGNED DEFAULT 0 COMMENT '视频时长(秒)',
  `status` enum('DRAFT','PUBLISHED','OFFLINE','REJECTED','PROCESSING') CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'DRAFT' COMMENT '视频状态',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `deleted_at` datetime DEFAULT NULL,
  `deleted_by` bigint UNSIGNED DEFAULT NULL,
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_uploader`(`uploader_id`) USING BTREE,
  INDEX `idx_subject`(`subject_id`) USING BTREE,
  CONSTRAINT `fk_video_uploader` FOREIGN KEY (`uploader_id`) REFERENCES `user` (`id`) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT `fk_video_subject` FOREIGN KEY (`subject_id`) REFERENCES `subject` (`id`) ON DELETE SET NULL ON UPDATE RESTRICT
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '视频资源中心表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Table structure for exercise_question
-- ----------------------------
DROP TABLE IF EXISTS `exercise_question`;
CREATE TABLE `exercise_question` (
  `id` bigint UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '练习题ID',
  `subject_id` bigint UNSIGNED NOT NULL COMMENT '所属学科ID',
  `title` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '题目标题/简述',
  `content` text CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '题目正文内容',
  `question_type` enum('SINGLE','MULTIPLE','FILL','ESSAY') CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'SINGLE' COMMENT '题目类型：单选、多选、填空、问答',
  `options` json DEFAULT NULL COMMENT '选择题选项 (JSON数组)',
  `answer` text CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci COMMENT '参考答案',
  `analysis` text CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci COMMENT '题目解析',
  `difficulty` enum('EASY','MEDIUM','HARD','VERY_HARD') CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'MEDIUM' COMMENT '难度等级',
  `creator_id` bigint UNSIGNED NOT NULL COMMENT '创建者ID',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `deleted_at` datetime DEFAULT NULL,
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_subject`(`subject_id`) USING BTREE,
  CONSTRAINT `fk_exercise_subject` FOREIGN KEY (`subject_id`) REFERENCES `subject` (`id`) ON DELETE CASCADE ON UPDATE RESTRICT,
  CONSTRAINT `fk_exercise_creator` FOREIGN KEY (`creator_id`) REFERENCES `user` (`id`) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '多学科综合练习题库表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Table structure for exercise_submission
-- ----------------------------
DROP TABLE IF EXISTS `exercise_submission`;
CREATE TABLE `exercise_submission` (
  `id` bigint UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '练习提交ID',
  `user_id` bigint UNSIGNED NOT NULL COMMENT '用户ID',
  `question_id` bigint UNSIGNED NOT NULL COMMENT '题目ID',
  `user_answer` text CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci COMMENT '用户提交的答案',
  `is_correct` tinyint(1) DEFAULT NULL COMMENT '判题结果：1正确，0错误',
  `score` decimal(5, 2) DEFAULT 0.00 COMMENT '得分',
  `submitted_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_user_question`(`user_id`, `question_id`) USING BTREE,
  CONSTRAINT `fk_submission_user_ex` FOREIGN KEY (`user_id`) REFERENCES `user` (`id`) ON DELETE CASCADE ON UPDATE RESTRICT,
  CONSTRAINT `fk_submission_question_ex` FOREIGN KEY (`question_id`) REFERENCES `exercise_question` (`id`) ON DELETE CASCADE ON UPDATE RESTRICT
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '非编程类练习提交记录表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Table structure for article
-- ----------------------------
DROP TABLE IF EXISTS `article`;
CREATE TABLE `article` (
  `id` bigint UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '文章ID',
  `title` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '文章标题',
  `content` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '文章内容 (Markdown或HTML)',
  `summary` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '文章摘要',
  `author_id` bigint UNSIGNED NOT NULL COMMENT '作者ID (关联user.id)',
  `subject_id` bigint UNSIGNED DEFAULT NULL COMMENT '所属学科ID',
  `view_count` int UNSIGNED NOT NULL DEFAULT 0 COMMENT '阅读量',
  `status` enum('DRAFT','PUBLISHED','OFFLINE') CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'DRAFT' COMMENT '发布状态',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `deleted_at` datetime DEFAULT NULL,
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_author`(`author_id`) USING BTREE,
  INDEX `idx_subject`(`subject_id`) USING BTREE,
  FULLTEXT INDEX `ft_article_search`(`title`, `content`) WITH PARSER ngram COMMENT '全文搜索索引',
  CONSTRAINT `fk_article_author` FOREIGN KEY (`author_id`) REFERENCES `user` (`id`) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT `fk_article_subject` FOREIGN KEY (`subject_id`) REFERENCES `subject` (`id`) ON DELETE SET NULL ON UPDATE RESTRICT
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '文章知识中心表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Table structure for article_tag
-- ----------------------------
DROP TABLE IF EXISTS `article_tag`;
CREATE TABLE `article_tag` (
  `id` bigint UNSIGNED NOT NULL AUTO_INCREMENT,
  `article_id` bigint UNSIGNED NOT NULL COMMENT '文章ID',
  `tag_name` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '标签名称',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_article`(`article_id`) USING BTREE,
  INDEX `idx_tag_name`(`tag_name`) USING BTREE,
  CONSTRAINT `fk_tag_article` FOREIGN KEY (`article_id`) REFERENCES `article` (`id`) ON DELETE CASCADE ON UPDATE RESTRICT
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '文章标签表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- 初始化基础学科数据
-- ----------------------------
INSERT INTO `subject` (`subject_name`, `subject_code`, `description`) VALUES 
('计算机科学', 'PROG', '包含编程语言、算法、数据结构等'),
('高等数学', 'MATH', '包含微积分、线性代数等内容'),
('大学物理', 'PHYSICS', '包含力学、热学、电磁学等内容'),
('考研英语', 'ENGLISH', '包含词汇、阅读、写作等练习');

SET FOREIGN_KEY_CHECKS = 1;
