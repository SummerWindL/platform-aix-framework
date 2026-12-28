package com.platform.aix.common.datacommon.db.dao;

import com.platform.aix.common.datacommon.db.domain.PikaiTimelineContent;
import com.platform.aix.common.datacommon.db.domain.PikaiTimelineContentExample;
import java.util.List;
import java.util.Map;

import org.apache.ibatis.annotations.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface PikaiTimelineContentMapper extends IMybatisMapper<PikaiTimelineContent,Integer,PikaiTimelineContentExample>{
    int countByExample(PikaiTimelineContentExample example);

    int deleteByExample(PikaiTimelineContentExample example);

    int deleteByPrimaryKey(Integer id);

    int insert(PikaiTimelineContent record);

    int insertSelective(PikaiTimelineContent record);

    List<PikaiTimelineContent> selectByExample(PikaiTimelineContentExample example);

    PikaiTimelineContent selectByPrimaryKey(Integer id);

    int updateByExampleSelective(@Param("record") PikaiTimelineContent record, @Param("example") PikaiTimelineContentExample example);

    int updateByExample(@Param("record") PikaiTimelineContent record, @Param("example") PikaiTimelineContentExample example);

    int updateByPrimaryKeySelective(PikaiTimelineContent record);

    int updateByPrimaryKey(PikaiTimelineContent record);

    /**
     * 更新 || 插入
     * @author fuyanliang
     * @date 2025/4/30 10:55
     * @param record
     * @return com.platform.aix.common.datacommon.db.domain.PikaiTimelineContent
     */
    int updateOrInsertSelective(PikaiTimelineContent record);

    /**
     * 按 content_uid 做 PostgreSQL 原子 upsert（幂等保存）。
     * content_uid 上有唯一索引，依赖 ON CONFLICT 避免并发时重复插入。
     */
    int upsertByContentUid(PikaiTimelineContent record);

    /** 软删除：写入 deleted_at，不物理删除 */
    int softDeleteById(@Param("id") Integer id);

    int restoreById(@Param("id") Integer id);

    List<PikaiTimelineContent> selectTrashByUserId(@Param("userId") String userId);

    List<Map<String,Object>> countTagsByUser(@Param("userId") String userId);

    int renameTagByUser(@Param("userId") String userId, @Param("oldTag") String oldTag, @Param("newTag") String newTag);

    /**
     * 统计用户文章数量
     * @author fuyanliang
     * @date 2025/5/9 17:51
     * @return java.util.Map<java.lang.String,java.lang.Object>
     */
    List<Map<String,Object>> countUserContentNum(@Param("userId") String userId);

    /**
     * 根据条件查询文章信息
     * @author fuyanliang
     * @date 2025/5/22 10:33
     * @param keyword
     * @return java.util.List<com.platform.aix.common.datacommon.db.domain.PikaiTimelineContent>
     */
    List<PikaiTimelineContent> selectContentByKeyword(@Param("keyword") String keyword, @Param("userId") String userId);
}
