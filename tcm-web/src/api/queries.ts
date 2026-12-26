import { keepPreviousData, useMutation, useQuery, useQueryClient } from '@tanstack/react-query';

import { ApiError } from './client';
import {
  completeConsultation,
  createConsultation,
  deleteConsultation,
  getCategories,
  getCategoryDetail,
  getConsultation,
  getKnowledgeDetail,
  getRelated,
  getSameName,
  getStats,
  getTemplate,
  listConsultations,
  reanalyzeConsultation,
  searchKnowledge,
  updateIntake,
} from './client';
import type {
  ConsultationListParams,
  KnowledgeSearchParams,
  KnowledgeSource,
  TcmConsultationDetail,
  TcmConsultationRequest,
} from './types';

export const queryKeys = {
  all: ['tcm'] as const,
  stats: ['tcm', 'stats'] as const,
  template: ['tcm', 'template'] as const,
  categories: ['tcm', 'categories'] as const,
  categoryDetail: (id: number) => ['tcm', 'category-detail', id] as const,
  knowledge: (params: KnowledgeSearchParams) => ['tcm', 'knowledge', params] as const,
  knowledgeDetail: (source: KnowledgeSource, id: number) =>
    ['tcm', 'knowledge-detail', source, id] as const,
  knowledgeRelated: (source: KnowledgeSource, id: number, limit: number) =>
    ['tcm', 'knowledge-related', source, id, limit] as const,
  knowledgeSameName: (source: KnowledgeSource, id: number, limit: number) =>
    ['tcm', 'knowledge-same-name', source, id, limit] as const,
  consultationsRoot: ['tcm', 'consultations'] as const,
  consultations: (params: ConsultationListParams) => ['tcm', 'consultations', params] as const,
  consultation: (id: number) => ['tcm', 'consultation', id] as const,
};

const shouldRetry = (failureCount: number, error: unknown) =>
  failureCount < 1 && !(error instanceof ApiError && error.code >= 400 && error.code < 500);

const COMMON_QUERY = {
  refetchOnWindowFocus: false,
  retry: shouldRetry,
};

export function useStats() {
  return useQuery({
    ...COMMON_QUERY,
    queryKey: queryKeys.stats,
    queryFn: ({ signal }) => getStats(signal),
    staleTime: 5 * 60_000,
  });
}

export function useTemplate() {
  return useQuery({
    ...COMMON_QUERY,
    queryKey: queryKeys.template,
    queryFn: ({ signal }) => getTemplate(signal),
    staleTime: 5 * 60_000,
  });
}

export function useCategories() {
  return useQuery({
    ...COMMON_QUERY,
    queryKey: queryKeys.categories,
    queryFn: ({ signal }) => getCategories(signal),
    staleTime: 5 * 60_000,
  });
}

export function useCategoryDetail(id: number | null) {
  return useQuery({
    ...COMMON_QUERY,
    queryKey: queryKeys.categoryDetail(id ?? 0),
    queryFn: ({ signal }) => getCategoryDetail(id ?? 0, signal),
    enabled: id !== null,
    staleTime: 5 * 60_000,
  });
}

export function useKnowledgeSearch(params: KnowledgeSearchParams) {
  return useQuery({
    ...COMMON_QUERY,
    queryKey: queryKeys.knowledge(params),
    queryFn: ({ signal }) => searchKnowledge(params, signal),
    placeholderData: keepPreviousData,
    staleTime: 30_000,
  });
}

export function useKnowledgeDetail(source: KnowledgeSource, id: number) {
  return useQuery({
    ...COMMON_QUERY,
    queryKey: queryKeys.knowledgeDetail(source, id),
    queryFn: ({ signal }) => getKnowledgeDetail(source, id, signal),
    enabled: Number.isFinite(id),
    staleTime: 60_000,
  });
}

export function useRelated(source: KnowledgeSource, id: number, limit = 5) {
  return useQuery({
    ...COMMON_QUERY,
    queryKey: queryKeys.knowledgeRelated(source, id, limit),
    queryFn: ({ signal }) => getRelated(source, id, limit, signal),
    enabled: Number.isFinite(id),
    staleTime: 60_000,
  });
}

export function useSameName(source: KnowledgeSource, id: number, limit = 4) {
  return useQuery({
    ...COMMON_QUERY,
    queryKey: queryKeys.knowledgeSameName(source, id, limit),
    queryFn: ({ signal }) => getSameName(source, id, limit, signal),
    enabled: Number.isFinite(id),
    staleTime: 60_000,
  });
}

export function useConsultations(params: ConsultationListParams) {
  return useQuery({
    ...COMMON_QUERY,
    queryKey: queryKeys.consultations(params),
    queryFn: ({ signal }) => listConsultations(params, signal),
    placeholderData: keepPreviousData,
    staleTime: 30_000,
  });
}

export function useConsultation(id: number) {
  return useQuery({
    ...COMMON_QUERY,
    queryKey: queryKeys.consultation(id),
    queryFn: ({ signal }) => getConsultation(id, signal),
    enabled: Number.isFinite(id),
  });
}

export function useCreateConsultation() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (payload: TcmConsultationRequest) => createConsultation(payload),
    onSuccess: (data) => {
      queryClient.setQueryData(queryKeys.consultation(data.id), data);
      queryClient.invalidateQueries({ queryKey: queryKeys.consultationsRoot });
      queryClient.invalidateQueries({ queryKey: queryKeys.stats });
    },
  });
}

export function useUpdateIntake(id: number) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (payload: TcmConsultationRequest) => updateIntake(id, payload),
    onSuccess: (data: TcmConsultationDetail) => {
      queryClient.setQueryData(queryKeys.consultation(id), data);
      queryClient.invalidateQueries({ queryKey: queryKeys.consultationsRoot });
    },
  });
}

export function useReanalyzeConsultation(id: number) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: () => reanalyzeConsultation(id),
    onSuccess: (data: TcmConsultationDetail) => {
      queryClient.setQueryData(queryKeys.consultation(id), data);
      queryClient.invalidateQueries({ queryKey: queryKeys.consultationsRoot });
    },
  });
}

export function useCompleteConsultation(id: number) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: () => completeConsultation(id),
    onSuccess: (data: TcmConsultationDetail) => {
      queryClient.setQueryData(queryKeys.consultation(id), data);
      queryClient.invalidateQueries({ queryKey: queryKeys.consultationsRoot });
      queryClient.invalidateQueries({ queryKey: queryKeys.stats });
    },
  });
}

export function useDeleteConsultation() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (id: number) => deleteConsultation(id),
    onSuccess: (_data, id) => {
      queryClient.removeQueries({ queryKey: queryKeys.consultation(id) });
      queryClient.invalidateQueries({ queryKey: queryKeys.consultationsRoot });
      queryClient.invalidateQueries({ queryKey: queryKeys.stats });
    },
  });
}
