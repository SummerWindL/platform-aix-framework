package com.platform.aix.tcm;

import com.platform.aix.controller.pikai.common.exception.BusinessException;
import com.platform.aix.tcm.analyzer.TcmConsultationAnalyzer;
import com.platform.aix.tcm.mapper.TcmConsultationMapper;
import com.platform.aix.tcm.model.TcmConsultation;
import com.platform.aix.tcm.model.TcmConsultationDetail;
import com.platform.aix.tcm.security.TcmAccessContext;
import com.platform.aix.tcm.service.impl.TcmConsultationServiceImpl;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class TcmConsultationAccessTest {

    @Test
    void detailIsVisibleOnlyToOwnerOrAdmin() {
        TcmConsultationMapper mapper = mock(TcmConsultationMapper.class);
        TcmConsultationAnalyzer analyzer = mock(TcmConsultationAnalyzer.class);
        TcmConsultationServiceImpl service = new TcmConsultationServiceImpl(mapper, analyzer);
        TcmConsultation c = new TcmConsultation();
        c.setId(1L);
        c.setOwnerId("u1");
        c.setStatus("ANALYZED");
        when(mapper.selectById(1L)).thenReturn(c);
        TcmConsultationDetail own = service.getDetail(1L, new TcmAccessContext("u1", false));
        assertEquals(1L, own.getId());
        assertEquals("u1", own.getOwnerId());
        assertEquals(1L, service.getDetail(1L, new TcmAccessContext("root", true)).getId());
        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.getDetail(1L, new TcmAccessContext("u2", false)));
        assertEquals(404, ex.getRcode());
    }

    @Test
    void listScopesOwnerUnlessAdminPassesAll() {
        TcmConsultationMapper mapper = mock(TcmConsultationMapper.class);
        TcmConsultationAnalyzer analyzer = mock(TcmConsultationAnalyzer.class);
        TcmConsultationServiceImpl service = new TcmConsultationServiceImpl(mapper, analyzer);
        when(mapper.countPage(null, null, "u1")).thenReturn(0L);
        when(mapper.countPage(null, null, null)).thenReturn(0L);
        service.list(null, null, 1, 10, false, new TcmAccessContext("u1", false));
        verify(mapper).countPage(null, null, "u1");
        service.list(null, null, 1, 10, true, new TcmAccessContext("u1", false));
        verify(mapper, org.mockito.Mockito.times(2)).countPage(null, null, "u1");
        service.list(null, null, 1, 10, true, new TcmAccessContext("admin", true));
        verify(mapper).countPage(null, null, null);
    }
}
