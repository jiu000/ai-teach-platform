package com.teach.teach.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.teach.teach.entity.CodeSubmission;
import org.apache.ibatis.annotations.Mapper;

/**
 * 代码提交记录 Mapper 接口
 */
@Mapper
public interface CodeSubmissionMapper extends BaseMapper<CodeSubmission> {
}
