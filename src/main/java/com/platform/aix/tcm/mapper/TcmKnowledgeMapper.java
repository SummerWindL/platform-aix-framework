package com.platform.aix.tcm.mapper;

import com.baomidou.dynamic.datasource.annotation.DS;
import com.platform.aix.tcm.model.TcmCategoryCount;
import com.platform.aix.tcm.model.TcmCategoryRow;
import com.platform.aix.tcm.model.TcmKnowledgeCard;
import com.platform.aix.tcm.model.TcmStatCount;
import org.apache.ibatis.annotations.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;

@DS("zysj")
@Repository
public interface TcmKnowledgeMapper {

    List<TcmKnowledgeCard> searchFormulas(@Param("keywordRegex") String keywordRegex,
                                          @Param("categoryId") Integer categoryId,
                                          @Param("limit") int limit,
                                          @Param("offset") int offset);

    long countFormulas(@Param("keywordRegex") String keywordRegex,
                       @Param("categoryId") Integer categoryId);

    List<TcmKnowledgeCard> searchHerbs(@Param("keywordRegex") String keywordRegex,
                                       @Param("categoryId") Integer categoryId,
                                       @Param("limit") int limit,
                                       @Param("offset") int offset);

    long countHerbs(@Param("keywordRegex") String keywordRegex,
                    @Param("categoryId") Integer categoryId);

    List<TcmKnowledgeCard> searchTheory(@Param("keywordRegex") String keywordRegex,
                                        @Param("categoryId") Integer categoryId,
                                        @Param("limit") int limit,
                                        @Param("offset") int offset);

    long countTheory(@Param("keywordRegex") String keywordRegex,
                     @Param("categoryId") Integer categoryId);

    List<TcmKnowledgeCard> searchArticles(@Param("keywordRegex") String keywordRegex,
                                          @Param("categoryId") Integer categoryId,
                                          @Param("limit") int limit,
                                          @Param("offset") int offset);

    long countArticles(@Param("keywordRegex") String keywordRegex,
                       @Param("categoryId") Integer categoryId);

    Map<String, Object> selectFormulaDetail(@Param("id") Long id);

    Map<String, Object> selectHerbDetail(@Param("id") Long id);

    Map<String, Object> selectTheoryDetail(@Param("id") Long id);

    Map<String, Object> selectArticleDetail(@Param("id") Long id);

    List<TcmCategoryRow> selectCategoryRows();

    TcmCategoryRow selectCategoryProfile(@Param("id") Integer id);

    List<TcmCategoryCount> selectCategoryCounts();

    List<TcmStatCount> selectStats();
}
