import type {
  ConsultationStatus,
  Gender,
  KnowledgeSource,
  TcmModuleStats,
} from '../api/types';

export const SOURCE_ORDER: KnowledgeSource[] = ['formula', 'herb', 'theory', 'article'];

export const SOURCE_META: Record<
  KnowledgeSource,
  { label: string; latin: string; seal: string; blurb: string }
> = {
  formula: { label: '方剂', latin: 'FORMULA', seal: '方', blurb: '方书中的组成、功效与用法' },
  herb: { label: '中药材', latin: 'HERB', seal: '药', blurb: '性味、归经、功效与炮制' },
  theory: { label: '典籍理论', latin: 'THEORY', seal: '典', blurb: '中医教材、医籍与理论原文' },
  article: { label: '综合知识', latin: 'ARTICLE', seal: '文', blurb: '健康科普与综合知识文章' },
};

export const STATUS_META: Record<ConsultationStatus, { label: string; hint: string }> = {
  ANALYZED: { label: '已分析', hint: '可继续补充四诊' },
  COMPLETED: { label: '已归档', hint: '已归档，只读' },
};

export const GENDER_OPTIONS: Array<{ value: '' | Gender; label: string }> = [
  { value: '', label: '不填写' },
  { value: 'FEMALE', label: '女' },
  { value: 'MALE', label: '男' },
  { value: 'OTHER', label: '其他' },
  { value: 'UNKNOWN', label: '不愿透露' },
];

export const GENDER_LABELS: Record<Gender, string> = {
  MALE: '男',
  FEMALE: '女',
  OTHER: '其他',
  UNKNOWN: '未知',
};

export const QUICK_SYMPTOMS = ['失眠', '心悸', '乏力', '咳嗽', '头晕', '食欲不振', '口干', '腹泻'];

export interface DiagnosisFieldMeta {
  key: 'inspection' | 'auscultation' | 'inquiry' | 'palpation';
  char: string;
  label: string;
  hint: string;
  fallbackPlaceholder: string;
}

export const DIAGNOSIS_FIELDS: DiagnosisFieldMeta[] = [
  { key: 'inspection', char: '望', label: '望诊', hint: '观神 · 察色 · 舌象', fallbackPlaceholder: '面色、舌质、舌苔、形体…' },
  { key: 'auscultation', char: '闻', label: '闻诊', hint: '听声 · 辨息 · 嗅味', fallbackPlaceholder: '语声、呼吸、气味…' },
  { key: 'inquiry', char: '问', label: '问诊', hint: '寒热 · 眠食 · 二便', fallbackPlaceholder: '寒热、出汗、睡眠、饮食、二便…' },
  { key: 'palpation', char: '切', label: '切诊', hint: '脉象 · 按诊', fallbackPlaceholder: '脉象、腹诊…' },
];

export const PAGE_SIZE = 10;
export const KNOWLEDGE_PAGE_SIZE = 10;

export function isKnowledgeSource(value: string | null): value is KnowledgeSource {
  return value === 'formula' || value === 'herb' || value === 'theory' || value === 'article';
}

export function sourceMeta(source: string) {
  return isKnowledgeSource(source)
    ? SOURCE_META[source]
    : { label: '知识', latin: 'SOURCE', seal: '知', blurb: '' };
}

export function genderLabel(gender: Gender | null | undefined): string {
  return gender ? GENDER_LABELS[gender] ?? '未知' : '未填写';
}

export function sourceCount(stats: TcmModuleStats | undefined, source: KnowledgeSource): number {
  if (!stats) {
    return 0;
  }
  if (source === 'formula') return stats.formulaCount;
  if (source === 'herb') return stats.herbCount;
  if (source === 'theory') return stats.theoryCount;
  return stats.articleCount;
}
