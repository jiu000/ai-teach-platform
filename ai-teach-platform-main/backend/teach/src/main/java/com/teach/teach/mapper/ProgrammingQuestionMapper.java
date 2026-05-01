package com.teach.teach.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.teach.teach.entity.ProgrammingQuestion;
import org.apache.ibatis.annotations.Mapper;

/**
 * 编程题目 Mapper 接口
 */
@Mapper
public interface ProgrammingQuestionMapper extends BaseMapper<ProgrammingQuestion> {
}
