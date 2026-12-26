export type KnowledgeSource = 'formula' | 'herb' | 'theory' | 'article';

export type ConsultationStatus = 'ANALYZED' | 'COMPLETED';

export type Gender = 'MALE' | 'FEMALE' | 'OTHER' | 'UNKNOWN';

export interface ApiEnvelope<T> {
  code: number;
  message: string;
  data: T;
  timestamp: number;
}

export interface TcmModuleStats {
  schema: string;
  categoryCount: number;
  formulaCount: number;
  herbCount: number;
  theoryCount: number;
  articleCount: number;
  knowledgeTotal: number;
  sourceTotal: number;
  consultationCount: number;
  completedCount: number;
  profileCount: number;
  disclaimer: string;
  generatedAt: string;
}

export interface TcmCategoryNode {
  id: number | null;
  channelCode: number | null;
  title: string;
  pinyin: string | null;
  level: 'CHANNEL' | 'SECTION' | 'ITEM' | string;
  /** 直接 typeid 命中内容条数（四 source 合计，非子树合计）。 */
  contentCount?: number;
  /** 只包含非零 source -> 行数。 */
  contentCounts?: Partial<Record<KnowledgeSource, number>>;
  /** 直接命中数最多的 source；目录空项为 null。 */
  preferredSource?: KnowledgeSource | null;
  /** 分类目录自身是否带 cell_jianjie / cell_neirong 档案页（例如“名医”人物页）。 */
  hasProfile?: boolean;
  children?: TcmCategoryNode[];
}

export interface TcmCategoryDetail {
  id: number;
  channelCode: number;
  channelTitle: string | null;
  sectionTitle: string | null;
  title: string;
  pinyin: string | null;
  level: 'CHANNEL' | 'SECTION' | 'ITEM' | string;
  folderPath: string | null;
  summary: string | null;
  content: string | null;
  contentLength: number;
  hasProfile: boolean;
}

export interface TemplateField {
  name: string;
  label: string;
  type: string;
  required: boolean;
  placeholder: string | null;
  maxLength: number;
}

export interface TemplateSection {
  code: string;
  title: string;
  description: string;
  fields: TemplateField[];
}

export interface IntakeTemplate {
  version: string;
  title: string;
  disclaimer: string;
  sections: TemplateSection[];
  symptomHints: string[];
  urgentSigns: string[];
  notes: string[];
}

export interface KnowledgeCard {
  source: KnowledgeSource;
  id: number;
  categoryId: number | null;
  categoryName: string | null;
  title: string;
  subtitle: string | null;
  excerpt: string;
}

export interface KnowledgeSearchResult {
  source: KnowledgeSource;
  keyword: string | null;
  categoryId: number | null;
  pageNum: number;
  pageSize: number;
  total: number;
  items: KnowledgeCard[];
}

export interface KnowledgeDetail {
  source: KnowledgeSource;
  id: number;
  categoryId: number | null;
  categoryName: string | null;
  title: string;
  attributes: Record<string, unknown>;
}

export interface KnowledgeSearchParams {
  source: KnowledgeSource;
  keyword?: string;
  categoryId?: number | null;
  pageNum: number;
  pageSize: number;
}

export interface TcmRecommendation {
  source: KnowledgeSource;
  id: number;
  categoryId: number | null;
  categoryName: string | null;
  title: string;
  score: number;
  matchedTerms: string[];
  excerpt: string | null;
}

export interface TcmConsultationAnalysis {
  algorithmVersion: string;
  matchedTerms: string[];
  urgentSigns: string[];
  safetyNotice: string | null;
  recommendations: TcmRecommendation[];
  disclaimer: string;
}

export interface TcmConsultation {
  id: number;
  patientName: string | null;
  gender: Gender | null;
  age: number | null;
  chiefComplaint: string;
  presentIllness: string | null;
  inspection: string | null;
  auscultation: string | null;
  inquiry: string | null;
  palpation: string | null;
  status: ConsultationStatus;
  recommendationCount: number | null;
  createdAt: string | null;
  updatedAt: string | null;
  analyzedAt: string | null;
  completedAt: string | null;
}

export interface TcmConsultationDetail extends TcmConsultation {
  analysis: TcmConsultationAnalysis | null;
}

export interface TcmConsultationListItem {
  id: number;
  ownerId?: string | null;
  patientName: string | null;
  gender: Gender | null;
  age: number | null;
  chiefComplaint: string;
  status: ConsultationStatus;
  recommendationCount: number | null;
  createdAt: string | null;
  updatedAt: string | null;
  analyzedAt: string | null;
  completedAt: string | null;
}

export interface TcmConsultationPage {
  pageNum: number;
  pageSize: number;
  total: number;
  items: TcmConsultationListItem[];
}

export interface TcmConsultationRequest {
  patientName?: string;
  gender?: Gender | '';
  age?: number;
  chiefComplaint?: string;
  presentIllness?: string;
  inspection?: string;
  auscultation?: string;
  inquiry?: string;
  palpation?: string;
}

export interface ConsultationListParams {
  status?: ConsultationStatus;
  keyword?: string;
  pageNum: number;
  pageSize: number;
  all?: boolean;
}

export interface TcmRoleOption {
  role: 'USER' | 'CLINICIAN' | 'REVIEWER' | 'ADMIN';
  label: string;
  permissions: string;
}

export interface TcmUserSummary {
  userId: string;
  email: string;
  displayName: string;
  role: 'USER' | 'CLINICIAN' | 'REVIEWER' | 'ADMIN';
  enabled: boolean;
  createdAt: string | null;
}
