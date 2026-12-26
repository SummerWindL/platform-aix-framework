package com.platform.aix.tcm.service.impl;

import com.baomidou.dynamic.datasource.annotation.DS;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.platform.aix.controller.pikai.common.exception.BusinessException;
import com.platform.aix.tcm.analyzer.TcmConsultationAnalyzer;
import com.platform.aix.tcm.mapper.TcmConsultationMapper;
import com.platform.aix.tcm.model.TcmConsultation;
import com.platform.aix.tcm.model.TcmConsultationAnalysis;
import com.platform.aix.tcm.model.TcmConsultationDetail;
import com.platform.aix.tcm.model.TcmConsultationListItem;
import com.platform.aix.tcm.model.TcmConsultationPage;
import com.platform.aix.tcm.model.TcmConsultationRequest;
import com.platform.aix.tcm.model.enums.TcmConsultationStatus;
import com.platform.aix.tcm.service.TcmConsultationService;
import com.platform.aix.tcm.security.TcmAccessContext;
import com.platform.aix.tcm.support.TcmTextUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;
import java.util.List;
import java.util.Locale;

@Service
@DS("zysj")
@RequiredArgsConstructor
@Slf4j
public class TcmConsultationServiceImpl implements TcmConsultationService {

    private static final ObjectMapper JSON = new ObjectMapper();
    private static final int MAX_PAGE_SIZE = 50;
    private static final int MAX_KEYWORD_LENGTH = 100;

    private final TcmConsultationMapper consultationMapper;
    private final TcmConsultationAnalyzer analyzer;

    @Override
    @Transactional
    public TcmConsultationDetail create(TcmConsultationRequest request, TcmAccessContext access) {
        if (request == null) {
            throw new BusinessException(400, "请求体不能为空");
        }
        TcmConsultation consultation = new TcmConsultation();
        consultation.setOwnerId(access.getUserId());
        applyRequest(consultation, request);
        validate(consultation);
        consultation.setStatus(TcmConsultationStatus.ANALYZED.name());
        applyAnalysis(consultation);
        int rows = consultationMapper.insert(consultation);
        if (rows != 1 || consultation.getId() == null) {
            throw new BusinessException(500, "创建问诊记录失败");
        }
        return getDetail(consultation.getId(), access);
    }

    @Override
    public TcmConsultationDetail getDetail(Long id, TcmAccessContext access) {
        TcmConsultation consultation = loadViewable(id, access);
        return toDetail(consultation);
    }

    @Override
    public TcmConsultationPage list(String status, String keyword, int pageNum, int pageSize, boolean all, TcmAccessContext access) {
        TcmConsultationStatus statusEnum = null;
        try {
            statusEnum = TcmConsultationStatus.fromCode(status);
        } catch (IllegalArgumentException ex) {
            throw new BusinessException(400, ex.getMessage());
        }
        if (pageNum < 1) {
            throw new BusinessException(400, "pageNum 必须 >= 1");
        }
        if (pageSize < 1 || pageSize > MAX_PAGE_SIZE) {
            throw new BusinessException(400, "pageSize 必须在 1-" + MAX_PAGE_SIZE + " 之间");
        }
        String keywordValue = keyword == null ? null : keyword.trim();
        if (keywordValue != null && keywordValue.length() > MAX_KEYWORD_LENGTH) {
            throw new BusinessException(400, "keyword 不能超过 " + MAX_KEYWORD_LENGTH + " 字");
        }
        String keywordPattern = TcmTextUtils.toLikePattern(keywordValue);
        String statusValue = statusEnum == null ? null : statusEnum.name();
        long offsetLong = ((long) pageNum - 1L) * (long) pageSize;
        if (offsetLong > Integer.MAX_VALUE) {
            throw new BusinessException(400, "分页偏移过大");
        }
        String ownerFilter = access.canViewAll() && all ? null : access.getUserId();
        long total = consultationMapper.countPage(statusValue, keywordPattern, ownerFilter);
        List<TcmConsultationListItem> items = total > 0
                ? consultationMapper.selectPage(statusValue, keywordPattern, ownerFilter, pageSize, (int) offsetLong)
                : Collections.<TcmConsultationListItem>emptyList();
        return TcmConsultationPage.builder()
                .pageNum(pageNum)
                .pageSize(pageSize)
                .total(total)
                .items(items)
                .build();
    }

    @Override
    @Transactional
    public TcmConsultationDetail updateIntake(Long id, TcmConsultationRequest request, TcmAccessContext access) {
        if (request == null) {
            throw new BusinessException(400, "请求体不能为空");
        }
        TcmConsultation consultation = loadMutable(id, access);
        ensureNotCompleted(consultation);
        applyRequest(consultation, request);
        validate(consultation);
        applyAnalysis(consultation);
        int rows = consultationMapper.updateIntakeAndAnalysis(consultation);
        if (rows == 0) {
            throw new BusinessException(409, "问诊已完成或状态已变化，请刷新后重试");
        }
        return getDetail(id, access);
    }

    @Override
    @Transactional
    public TcmConsultationDetail reanalyze(Long id, TcmAccessContext access) {
        TcmConsultation consultation = loadMutable(id, access);
        ensureNotCompleted(consultation);
        applyAnalysis(consultation);
        int rows = consultationMapper.updateAnalysis(id, consultation.getAnalysisJson(),
                consultation.getRecommendationCount() == null ? 0 : consultation.getRecommendationCount());
        if (rows == 0) {
            throw new BusinessException(409, "问诊已完成或状态已变化，请刷新后重试");
        }
        return getDetail(id, access);
    }

    @Override
    @Transactional
    public TcmConsultationDetail complete(Long id, TcmAccessContext access) {
        TcmConsultation consultation = loadMutable(id, access);
        if (!TcmConsultationStatus.COMPLETED.name().equals(consultation.getStatus())) {
            consultationMapper.markCompleted(id);
        }
        return getDetail(id, access);
    }

    @Override
    @Transactional
    public void delete(Long id, TcmAccessContext access) {
        loadMutable(id, access);
        int rows = consultationMapper.deleteById(id);
        if (rows == 0) {
            throw new BusinessException(404, "问诊会话不存在：" + id);
        }
    }

    private TcmConsultation loadOrThrow(Long id) {
        if (id == null) {
            throw new BusinessException(400, "id 不能为空");
        }
        TcmConsultation consultation = consultationMapper.selectById(id);
        if (consultation == null) {
            throw new BusinessException(404, "问诊会话不存在：" + id);
        }
        return consultation;
    }

    private TcmConsultation loadViewable(Long id, TcmAccessContext access) {
        TcmConsultation consultation = loadOrThrow(id);
        if (!access.canView(consultation.getOwnerId())) {
            throw new BusinessException(404, "问诊会话不存在：" + id);
        }
        return consultation;
    }

    private TcmConsultation loadMutable(Long id, TcmAccessContext access) {
        TcmConsultation consultation = loadOrThrow(id);
        if (!access.canMutate(consultation.getOwnerId())) {
            throw new BusinessException(404, "问诊会话不存在：" + id);
        }
        return consultation;
    }

    private void ensureNotCompleted(TcmConsultation consultation) {
        if (TcmConsultationStatus.COMPLETED.name().equals(consultation.getStatus())) {
            throw new BusinessException(400, "问诊已完成，不能修改或重新分析；请新建一次问诊");
        }
    }

    private void applyRequest(TcmConsultation c, TcmConsultationRequest request) {
        if (request.getPatientName() != null) {
            c.setPatientName(trimToNull(request.getPatientName()));
        }
        if (request.getGender() != null) {
            c.setGender(normalizeGender(request.getGender()));
        }
        if (request.getAge() != null) {
            c.setAge(request.getAge());
        }
        if (request.getChiefComplaint() != null) {
            c.setChiefComplaint(trimToNull(request.getChiefComplaint()));
        }
        if (request.getPresentIllness() != null) {
            c.setPresentIllness(trimToNull(request.getPresentIllness()));
        }
        if (request.getInspection() != null) {
            c.setInspection(trimToNull(request.getInspection()));
        }
        if (request.getAuscultation() != null) {
            c.setAuscultation(trimToNull(request.getAuscultation()));
        }
        if (request.getInquiry() != null) {
            c.setInquiry(trimToNull(request.getInquiry()));
        }
        if (request.getPalpation() != null) {
            c.setPalpation(trimToNull(request.getPalpation()));
        }
    }

    private void validate(TcmConsultation c) {
        if (isBlank(c.getChiefComplaint())) {
            throw new BusinessException(400, "chiefComplaint（主诉）不能为空");
        }
        checkMaxLength(c.getChiefComplaint(), 2000, "chiefComplaint");
        checkMaxLength(c.getPatientName(), 64, "patientName");
        checkMaxLength(c.getPresentIllness(), 5000, "presentIllness");
        checkMaxLength(c.getInspection(), 5000, "inspection");
        checkMaxLength(c.getAuscultation(), 5000, "auscultation");
        checkMaxLength(c.getInquiry(), 5000, "inquiry");
        checkMaxLength(c.getPalpation(), 5000, "palpation");
        if (c.getAge() != null && (c.getAge() < 0 || c.getAge() > 150)) {
            throw new BusinessException(400, "age 必须在 0-150 之间");
        }
    }

    private void checkMaxLength(String value, int max, String field) {
        if (value != null && value.length() > max) {
            throw new BusinessException(400, field + " 不能超过 " + max + " 字");
        }
    }

    private String normalizeGender(String raw) {
        if (raw == null) {
            return null;
        }
        String value = raw.trim();
        if (value.isEmpty()) {
            return null;
        }
        if ("男".equals(value)) {
            return "MALE";
        }
        if ("女".equals(value)) {
            return "FEMALE";
        }
        if ("其他".equals(value)) {
            return "OTHER";
        }
        if ("未知".equals(value)) {
            return "UNKNOWN";
        }
        String code = value.toUpperCase(Locale.ROOT);
        if ("MALE".equals(code) || "FEMALE".equals(code) || "OTHER".equals(code) || "UNKNOWN".equals(code)) {
            return code;
        }
        throw new BusinessException(400, "gender 不合法，可选：MALE / FEMALE / OTHER / UNKNOWN");
    }

    private void applyAnalysis(TcmConsultation c) {
        TcmConsultationAnalysis analysis = analyzer.analyze(c);
        try {
            c.setAnalysisJson(JSON.writeValueAsString(analysis));
        } catch (Exception ex) {
            throw new BusinessException(500, "问诊分析结果序列化失败");
        }
        c.setRecommendationCount(analysis.getRecommendations() == null ? 0 : analysis.getRecommendations().size());
    }

    private TcmConsultationDetail toDetail(TcmConsultation c) {
        TcmConsultationDetail detail = new TcmConsultationDetail();
        BeanUtils.copyProperties(c, detail);
        if (c.getAnalysisJson() != null && !c.getAnalysisJson().isEmpty()) {
            try {
                detail.setAnalysis(JSON.readValue(c.getAnalysisJson(), TcmConsultationAnalysis.class));
            } catch (Exception ex) {
                log.error("解析问诊分析快照失败, id={}", c.getId(), ex);
                throw new BusinessException(500, "问诊分析快照解析失败，请调用 reanalyze 重建");
            }
        }
        return detail;
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}
