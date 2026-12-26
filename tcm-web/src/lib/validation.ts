import { z } from 'zod';

export const consultationFormSchema = z.object({
  patientName: z.string().trim().max(64, '姓名不能超过 64 字'),
  gender: z.enum(['', 'MALE', 'FEMALE', 'OTHER', 'UNKNOWN']),
  age: z
    .string()
    .trim()
    .refine((value) => value === '' || (/^[0-9]+$/.test(value) && Number(value) <= 150), {
      message: '请输入 0-150 的整数',
    }),
  chiefComplaint: z.string().trim().min(1, '请先写下主诉').max(2000, '主诉不能超过 2000 字'),
  presentIllness: z.string().trim().max(5000, '现病史不能超过 5000 字'),
  inspection: z.string().trim().max(5000, '望诊不能超过 5000 字'),
  auscultation: z.string().trim().max(5000, '闻诊不能超过 5000 字'),
  inquiry: z.string().trim().max(5000, '问诊不能超过 5000 字'),
  palpation: z.string().trim().max(5000, '切诊不能超过 5000 字'),
});

export type ConsultationFormValues = z.infer<typeof consultationFormSchema>;

export const EMPTY_FORM_VALUES: ConsultationFormValues = {
  patientName: '',
  gender: '',
  age: '',
  chiefComplaint: '',
  presentIllness: '',
  inspection: '',
  auscultation: '',
  inquiry: '',
  palpation: '',
};
