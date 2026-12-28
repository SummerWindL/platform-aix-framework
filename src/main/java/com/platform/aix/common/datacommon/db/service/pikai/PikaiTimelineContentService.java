package com.platform.aix.common.datacommon.db.service.pikai;

import com.platform.aix.common.datacommon.cache.AsyncService;
import com.platform.aix.common.datacommon.db.domain.PikaiTimelineContent;
import com.platform.aix.controller.pikai.common.request.PikaiTimelineContentReq;

import java.util.List;
import java.util.Map;

/**
 * @author fuyanliang
 * @version V1.0.0
 * @date 2025年04月17日 11:01
 */
public interface PikaiTimelineContentService extends AsyncService<Integer, PikaiTimelineContent> {

    /**
     * 保存内容
     * @author fuyanliang
     * @date 2025/4/17 11:06
     * @param content
     * @return int
     */
    int savePikaiTimelineContent(PikaiTimelineContentReq content);

    /**
     * 更新
     * @author fuyanliang
     * @date 2025/4/17 11:07
     * @param content
     * @return int
     */
    int updatePikaiTimelineContent(PikaiTimelineContent content);

    /**
     * 删除
     * @author fuyanliang
     * @date 2025/4/17 11:07
     * @param content
     * @return int
     */
    int deletPikaiTimelineContent(Integer id);

    PikaiTimelineContent queryPikaiTimelineContentOne(Integer id);

    /**
     * 根据条件查询全部文章
     * @author fuyanliang
     * @date 2025/4/30 17:21
     * @param content
     * @return List<PikaiTimelineContent>
     */
    List<PikaiTimelineContent> queryAllContent(PikaiTimelineContentReq content);

    /**
     * 查询文章内容
     * @author fuyanliang
     * @date 2025/5/22 10:31
     * @param keyword
     * @return java.util.List<com.platform.aix.common.datacommon.db.domain.PikaiTimelineContent>
     */
    List<PikaiTimelineContent> queryContentByKeyword(String keyword, String userId);

    List<Map<String,Object>> countUserContentNum(String userId);

    /** 软删除到回收站 */
    int softDeletePikaiTimelineContent(Integer id);

    /** 从回收站恢复 */
    int restorePikaiTimelineContent(Integer id);

    /** 当前用户的回收站内容 */
    List<PikaiTimelineContent> queryTrashContent(String userId);

    List<Map<String,Object>> countTagsByUser(String userId);

    int renameTagByUser(String userId, String oldTag, String newTag);
}
