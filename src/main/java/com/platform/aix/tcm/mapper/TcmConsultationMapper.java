package com.platform.aix.tcm.mapper;

import com.baomidou.dynamic.datasource.annotation.DS;
import com.platform.aix.tcm.model.TcmConsultation;
import com.platform.aix.tcm.model.TcmConsultationListItem;
import org.apache.ibatis.annotations.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@DS("zysj")
@Repository
public interface TcmConsultationMapper {

    int insert(TcmConsultation consultation);

    TcmConsultation selectById(@Param("id") Long id);

    List<TcmConsultationListItem> selectPage(@Param("status") String status,
                                             @Param("keywordPattern") String keywordPattern,
                                             @Param("ownerId") String ownerId,
                                             @Param("limit") int limit,
                                             @Param("offset") int offset);

    long countPage(@Param("status") String status,
                   @Param("keywordPattern") String keywordPattern,
                   @Param("ownerId") String ownerId);

    int updateIntakeAndAnalysis(TcmConsultation consultation);

    int updateAnalysis(@Param("id") Long id,
                       @Param("analysisJson") String analysisJson,
                       @Param("recommendationCount") int recommendationCount);

    int markCompleted(@Param("id") Long id);

    int deleteById(@Param("id") Long id);
}
