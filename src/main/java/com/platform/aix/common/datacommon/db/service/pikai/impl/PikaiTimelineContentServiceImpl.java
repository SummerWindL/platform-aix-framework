package com.platform.aix.common.datacommon.db.service.pikai.impl;

import cn.hutool.core.util.ObjectUtil;
//import com.algolia.api.SearchClient;
//import com.algolia.model.search.Hit;
//import com.algolia.model.search.SearchResponse;
//import com.algolia.model.search.UpdatedAtResponse;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.platform.aix.common.datacommon.cache.impl.AsyncServiceImpl;
import com.platform.aix.common.datacommon.db.dao.IMybatisMapper;
import com.platform.aix.common.datacommon.db.dao.PikaiTimelineContentMapper;
import com.platform.aix.common.datacommon.db.domain.PikaiTimelineContent;
import com.platform.aix.common.datacommon.db.domain.PikaiTimelineContentExample;
import com.platform.aix.common.datacommon.db.service.pikai.PikaiTimelineContentService;
import com.platform.aix.controller.pikai.common.exception.BusinessException;
import com.platform.aix.controller.pikai.common.request.PikaiTimelineContentReq;
import com.platform.common.util.BeanUtil;
import com.platform.common.util.DateUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.DependsOn;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.URL;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

/**
 * @author fuyanliang
 * @version V1.0.0
 * @date 2025年04月17日 11:02
 */
@Slf4j
@Service
@DependsOn("pikaiTimelineSocialSchemaInitializer")
public class PikaiTimelineContentServiceImpl extends AsyncServiceImpl<Integer, PikaiTimelineContent> implements PikaiTimelineContentService {

    @Autowired
    private PikaiTimelineContentMapper mapper;
    @Override
    public IMybatisMapper<PikaiTimelineContent, Integer, ?> getMapper() {
        return mapper;
    }

    @Override
    public void clearCache() {

    }

    @Override
    protected void update(PikaiTimelineContent pikaiTimelineContent) {

    }

    @Override
    protected void save(PikaiTimelineContent pikaiTimelineContent) {

    }

    @Override
    protected void delete(Integer PK) {

    }

    @Override
    public int savePikaiTimelineContent(PikaiTimelineContentReq content) {
        PikaiTimelineContent pikaiTimelineContent = new PikaiTimelineContent();
        BeanUtil.copyPropertiesIgnoreNull(pikaiTimelineContent,content);
        pikaiTimelineContent.setUpdateTime(DateUtil.now());

        String contentUid = pikaiTimelineContent.getContentUid();
        if (contentUid != null && !contentUid.trim().isEmpty()) {
            // 幂等保存：content_uid 唯一索引 + ON CONFLICT 原子 upsert（并发请求也只会有一条记录）
            pikaiTimelineContent.setContentUid(contentUid.trim());
            return mapper.upsertByContentUid(pikaiTimelineContent);
        }

        // 兼容没有 contentUid 的旧请求，保持旧行为
        return mapper.updateOrInsertSelective(pikaiTimelineContent);
    }

    @Override
    public int updatePikaiTimelineContent(PikaiTimelineContent content) {
        return mapper.updateByPrimaryKey(content);
    }

    @Override
    public int deletPikaiTimelineContent(Integer id) {
        return mapper.deleteByPrimaryKey(id);
    }

    @Override
    public int softDeletePikaiTimelineContent(Integer id) {
        return mapper.softDeleteById(id);
    }

    @Override
    public int restorePikaiTimelineContent(Integer id) {
        return mapper.restoreById(id);
    }

    @Override
    public List<PikaiTimelineContent> queryTrashContent(String userId) {
        return mapper.selectTrashByUserId(userId);
    }

    @Override
    public List<Map<String, Object>> countTagsByUser(String userId) {
        return mapper.countTagsByUser(userId);
    }

    @Override
    public int renameTagByUser(String userId, String oldTag, String newTag) {
        return mapper.renameTagByUser(userId, oldTag, newTag);
    }

    @Override
    public PikaiTimelineContent queryPikaiTimelineContentOne(Integer id) {
        return mapper.selectByPrimaryKey(id);
    }

    @Override
    public List<PikaiTimelineContent> queryAllContent(PikaiTimelineContentReq contentReq) {
        if (contentReq == null || contentReq.getUserId() == null || contentReq.getUserId().trim().isEmpty()) {
            throw new BusinessException(400, "userId 不能为空");
        }
        PikaiTimelineContentExample pikaiTimelineContentExample = new PikaiTimelineContentExample();
        // 只有 userId 字段属于查询条件；不能整体 copy 到 Example（字段不匹配会退化成全表查询）。
        pikaiTimelineContentExample.createCriteria().andUserIdEqualTo(contentReq.getUserId());
        List<PikaiTimelineContent> pikaiTimelineContents = mapper.selectByExample(pikaiTimelineContentExample);
        // 回收站里的记录不返回主页 / 搜索 / 热力图
        pikaiTimelineContents.removeIf(item -> item.getDeletedAt() != null);
        log.info("====数据初始化Algolia开始====");
        // 将内容放到Algolia中
        // Connect and authenticate with your Algolia app
//        SearchClient client = new SearchClient("E9C63HCURS", "5d47ca31cd4b1c7365e661c1b97c552b");
        // 每次进来前先清除index，在保存
        // TODO 需要调整数据结构 参考 https://weijunext.com/article/nextjs-auth-postgres-prisma-login 网络请求
        /**
         * "hierarchy": {
         *                         "lvl0": "Documentation",
         *                         "lvl1": "5分钟搞定！给Next.js项目集成Algolia DocSearch搜索功能",
         *                         "lvl2": "前言",
         *                         "lvl3": null,
         *                         "lvl4": null,
         *                         "lvl5": null,
         *                         "lvl6": null
         *                     }
         */
//        SearchResponse<Hit> indexResult = client.searchSingleIndex("content_index", Hit.class);
//        client.clearObjects("content_index");
//        if(CollectionUtils.isEmpty(indexResult.getHits())){
//            UpdatedAtResponse content_index = client.clearObjects("content_index");
//            log.info("====clear content_index successed：{}====",content_index);
            // Save records in Algolia index
//            client.saveObjects("content_index", pikaiTimelineContents);
            log.info("===={} 条数据初始化Algolia完成====",pikaiTimelineContents.size());
//        }else{
            log.info("====已存在content_index无需创建====");
//        }

//        try {
//            client.close();
//        } catch (IOException e) {
//            e.printStackTrace();
//        }

        return pikaiTimelineContents;
    }

    @Override
    public List<PikaiTimelineContent> queryContentByKeyword(String keyword, String userId) {
        return mapper.selectContentByKeyword(keyword, userId);
    }

    @Override
    public List<Map<String, Object>> countUserContentNum(String userId) {
        return mapper.countUserContentNum(userId);
    }

//    public static void main(String[] args) throws Exception {
//        // Fetch sample dataset
//        URL url = new URI("https://dashboard.algolia.com/api/1/sample_datasets?type=movie").toURL();
//        InputStream stream = url.openStream();
//        ObjectMapper mapper = new ObjectMapper();
//        List<JsonNode> movies = mapper.readValue(stream, new TypeReference<List<JsonNode>>() {});
//        stream.close();
//
//        // Connect and authenticate with your Algolia app
//        SearchClient client = new SearchClient("E9C63HCURS", "5d47ca31cd4b1c7365e661c1b97c552b");
//
//        // Save records in Algolia index
//        client.saveObjects("movies_index", movies);
//        client.close();
//    }

}
