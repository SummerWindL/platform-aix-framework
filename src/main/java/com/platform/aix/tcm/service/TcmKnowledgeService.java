package com.platform.aix.tcm.service;

import com.platform.aix.tcm.model.TcmCategoryDetail;
import com.platform.aix.tcm.model.TcmCategoryNode;
import com.platform.aix.tcm.model.TcmKnowledgeCard;
import com.platform.aix.tcm.model.TcmKnowledgeDetail;
import com.platform.aix.tcm.model.TcmKnowledgeSearchResult;
import com.platform.aix.tcm.model.TcmModuleStats;

import java.util.List;
import java.util.Map;

public interface TcmKnowledgeService {

    List<TcmCategoryNode> getCategoryTree();

    TcmCategoryDetail categoryDetail(Integer id);

    TcmModuleStats getStats();

    TcmKnowledgeSearchResult search(String source, String keyword, Integer categoryId, int pageNum, int pageSize);

    TcmKnowledgeDetail detail(String source, Long id);

    List<TcmKnowledgeCard> related(String source, Long id, int limit);

    List<TcmKnowledgeCard> sameName(String source, Long id, int limit);

    Map<String, Object> getIntakeTemplate();
}
