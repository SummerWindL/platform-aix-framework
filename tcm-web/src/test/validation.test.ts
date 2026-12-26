import { describe, expect, it } from 'vitest';

import type { TcmConsultationDetail } from '../api/types';
import { detailToFormValues, toConsultationRequest, filledDiagnosisCount } from '../lib/form';
import { EMPTY_FORM_VALUES, consultationFormSchema } from '../lib/validation';

function validValues() {
  return {
    ...EMPTY_FORM_VALUES,
    chiefComplaint: '入睡困难、心悸乏力',
    inspection: '舌淡，苔薄白',
  };
}

describe('consultation form validation', () => {
  it('accepts a chief-complaint-only form', () => {
    const parsed = consultationFormSchema.safeParse({ ...EMPTY_FORM_VALUES, chiefComplaint: '咳嗽' });
    expect(parsed.success).toBe(true);
  });

  it('rejects an empty chief complaint', () => {
    const parsed = consultationFormSchema.safeParse(EMPTY_FORM_VALUES);
    expect(parsed.success).toBe(false);
    if (!parsed.success) {
      expect(parsed.error.issues.some((issue) => issue.message.includes('主诉'))).toBe(true);
    }
  });

  it('rejects non-integer age and overlong chief complaint', () => {
    expect(consultationFormSchema.safeParse({ ...validValues(), age: '12.5' }).success).toBe(false);
    expect(consultationFormSchema.safeParse({ ...validValues(), age: '151' }).success).toBe(false);
    expect(consultationFormSchema.safeParse({ ...validValues(), chiefComplaint: 'x'.repeat(2001) }).success).toBe(false);
  });

  it('converts form values to the API request shape', () => {
    const request = toConsultationRequest({ ...validValues(), age: '35', gender: 'FEMALE', patientName: ' 张女士 ' });
    expect(request.age).toBe(35);
    expect(request.gender).toBe('FEMALE');
    expect(request.patientName).toBe('张女士');
    expect(request.chiefComplaint).toBe('入睡困难、心悸乏力');
  });

  it('maps an existing detail back to editable form strings and counts diagnosis', () => {
    const detail = {
      id: 1,
      patientName: null,
      gender: null,
      age: 35,
      chiefComplaint: '主诉',
      presentIllness: null,
      inspection: '望诊',
      auscultation: null,
      inquiry: '问诊',
      palpation: null,
      status: 'ANALYZED',
      recommendationCount: 1,
      createdAt: null,
      updatedAt: null,
      analyzedAt: null,
      completedAt: null,
      analysis: null,
    } as TcmConsultationDetail;
    const values = detailToFormValues(detail);
    expect(values.age).toBe('35');
    expect(values.inspection).toBe('望诊');
    expect(values.auscultation).toBe('');
    expect(filledDiagnosisCount(values)).toBe(2);
  });
});
