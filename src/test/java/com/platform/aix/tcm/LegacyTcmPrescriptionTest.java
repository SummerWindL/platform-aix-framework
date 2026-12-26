package com.platform.aix.tcm;

import com.platform.aix.common.datacommon.db.dao.PrescriptionMapper;
import com.platform.aix.common.datacommon.db.domain.Prescription;
import com.platform.aix.common.datacommon.db.service.impl.TCMServiceImpl;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class LegacyTcmPrescriptionTest {

    @Test
    void updatePrescriptionActuallyWritesAndReturnsPersistedRow() {
        PrescriptionMapper mapper = mock(PrescriptionMapper.class);
        TCMServiceImpl service = new TCMServiceImpl();
        ReflectionTestUtils.setField(service, "prescriptionMapper", mapper);
        Prescription p = new Prescription();
        when(mapper.updateByPrimaryKeySelective(p)).thenReturn(1);
        when(mapper.selectByPrimaryKey(7)).thenReturn(p);

        Prescription out = service.updatePrescription(7L, p);
        assertSame(p, out);
        assertEquals(Integer.valueOf(7), p.getId());
        verify(mapper).updateByPrimaryKeySelective(p);
    }

    @Test
    void updatePrescriptionReturnsNullWhenNoRowMatched() {
        PrescriptionMapper mapper = mock(PrescriptionMapper.class);
        TCMServiceImpl service = new TCMServiceImpl();
        ReflectionTestUtils.setField(service, "prescriptionMapper", mapper);
        when(mapper.updateByPrimaryKeySelective(org.mockito.ArgumentMatchers.any(Prescription.class))).thenReturn(0);
        assertNull(service.updatePrescription(7L, new Prescription()));
    }

    @Test
    void deletePrescriptionsDeletesEachIdAndToleratesNull() {
        PrescriptionMapper mapper = mock(PrescriptionMapper.class);
        TCMServiceImpl service = new TCMServiceImpl();
        ReflectionTestUtils.setField(service, "prescriptionMapper", mapper);
        service.deletePrescriptions(null);
        service.deletePrescriptions(Arrays.asList(1L, 2L));
        verify(mapper).deleteByPrimaryKey(1);
        verify(mapper).deleteByPrimaryKey(2);
    }
}
