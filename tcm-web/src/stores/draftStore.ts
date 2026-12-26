import { create } from 'zustand';
import { persist } from 'zustand/middleware';

import type { ConsultationFormValues } from '../lib/validation';
import { EMPTY_FORM_VALUES } from '../lib/validation';

interface DraftState {
  values: ConsultationFormValues;
  updatedAt: number | null;
  setValues: (values: ConsultationFormValues) => void;
  clear: () => void;
}

export const useConsultationDraft = create<DraftState>()(
  persist(
    (set) => ({
      values: { ...EMPTY_FORM_VALUES },
      updatedAt: null,
      setValues: (values) => set({ values: { ...values }, updatedAt: Date.now() }),
      clear: () => set({ values: { ...EMPTY_FORM_VALUES }, updatedAt: null }),
    }),
    {
      name: 'qihuang-consult-draft-v1',
      version: 1,
      partialize: (state) => ({ values: state.values, updatedAt: state.updatedAt }),
    },
  ),
);
