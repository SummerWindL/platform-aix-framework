package com.platform.aix.tcm.service;

import com.platform.aix.tcm.model.TcmConsultationDetail;
import com.platform.aix.tcm.model.TcmConsultationPage;
import com.platform.aix.tcm.model.TcmConsultationRequest;

public interface TcmConsultationService {

    TcmConsultationDetail create(TcmConsultationRequest request);

    TcmConsultationDetail getDetail(Long id);

    TcmConsultationPage list(String status, String keyword, int pageNum, int pageSize);

    TcmConsultationDetail updateIntake(Long id, TcmConsultationRequest request);

    TcmConsultationDetail reanalyze(Long id);

    TcmConsultationDetail complete(Long id);

    void delete(Long id);
}
