import type { TcmConsultationDetail, TcmConsultationRequest } from '../api/types';
import type { ConsultationFormValues } from './validation';
import { EMPTY_FORM_VALUES } from './validation';

function cleaned(value: string | null | undefined): string {
  return (value ?? '').trim();
}

export function toConsultationRequest(values: ConsultationFormValues): TcmConsultationRequest {
  const age = values.age.trim();
  const request: TcmConsultationRequest = {
    patientName: cleaned(values.patientName),
    gender: values.gender,
    chiefComplaint: cleaned(values.chiefComplaint),
    presentIllness: cleaned(values.presentIllness),
    inspection: cleaned(values.inspection),
    auscultation: cleaned(values.auscultation),
    inquiry: cleaned(values.inquiry),
    palpation: cleaned(values.palpation),
  };
  if (age !== '') {
    request.age = Number(age);
  }
  return request;
}

export function detailToFormValues(detail: TcmConsultationDetail): ConsultationFormValues {
  return {
    patientName: detail.patientName ?? '',
    gender: detail.gender ?? '',
    age: detail.age === null || detail.age === undefined ? '' : String(detail.age),
    chiefComplaint: detail.chiefComplaint ?? '',
    presentIllness: detail.presentIllness ?? '',
    inspection: detail.inspection ?? '',
    auscultation: detail.auscultation ?? '',
    inquiry: detail.inquiry ?? '',
    palpation: detail.palpation ?? '',
  };
}

export function filledDiagnosisCount(values: Partial<ConsultationFormValues>): number {
  return (['inspection', 'auscultation', 'inquiry', 'palpation'] as const).filter(
    (key) => cleaned(values[key]).length > 0,
  ).length;
}

export function hasDraftContent(values: Partial<ConsultationFormValues>): boolean {
  return Object.keys(EMPTY_FORM_VALUES).some(
    (key) => cleaned(values[key as keyof ConsultationFormValues]).length > 0,
  );
}
