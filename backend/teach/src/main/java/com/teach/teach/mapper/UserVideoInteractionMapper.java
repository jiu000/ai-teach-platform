package com.teach.teach.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.teach.teach.entity.UserVideoInteraction;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

/**
 * 用户视频交互Mapper
 */
@Mapper
public interface UserVideoInteractionMapper extends BaseMapper<UserVideoInteraction> {

    /**
     * 批量插入或更新用户视频交互记录
     * @param interactions 交互记录列表
     * @return 影响行数
     */
    int batchInsertOrUpdate(@Param("interactions") List<UserVideoInteraction> interactions);

    /**
     * 查询用户对特定视频的交互记录
     * @param userId 用户ID
     * @param videoId 视频ID
     * @param interactionType 交互类型
     * @return 交互记录
     */
    @Select("SELECT * FROM user_video_interaction WHERE user_id = #{userId} AND video_id = #{videoId} AND interaction_type = #{interactionType} AND deleted_at IS NULL LIMIT 1")
    UserVideoInteraction selectByUserAndVideo(@Param("userId") Long userId, 
                                            @Param("videoId") Long videoId, 
                                            @Param("interactionType") String interactionType);

    /**
     * 软删除用户视频交互记录
     * @param userId 用户ID
     * @param videoId 视频ID
     * @param interactionType 交互类型
     * @return 影响行数
     */
    @Update("UPDATE user_video_interaction SET deleted_at = NOW() WHERE user_id = #{userId} AND video_id = #{videoId} AND interaction_type = #{interactionType} AND deleted_at IS NULL")
    int softDeleteByUserAndVideo(@Param("userId") Long userId, 
                               @Param("videoId") Long videoId, 
                               @Param("interactionType") String interactionType);
}