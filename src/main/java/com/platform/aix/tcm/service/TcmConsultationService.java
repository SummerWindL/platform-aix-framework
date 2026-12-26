package com.platform.aix.tcm.service;

import com.platform.aix.tcm.model.TcmConsultationDetail;
import com.platform.aix.tcm.model.TcmConsultationPage;
import com.platform.aix.tcm.model.TcmConsultationRequest;
import com.platform.aix.tcm.security.TcmAccessContext;

public interface TcmConsultationService {

    TcmConsultationDetail create(TcmConsultationRequest request, TcmAccessContext access);

    TcmConsultationDetail getDetail(Long id, TcmAccessContext access);

    TcmConsultationPage list(String status, String keyword, int pageNum, int pageSize, boolean all, TcmAccessContext access);

    TcmConsultationDetail updateIntake(Long id, TcmConsultationRequest request, TcmAccessContext access);

    TcmConsultationDetail reanalyze(Long id, TcmAccessContext access);

    TcmConsultationDetail complete(Long id, TcmAccessContext access);

    void delete(Long id, TcmAccessContext access);
}
