import clsx from 'clsx';
import { ArrowLeft, Check, ClipboardList, PenLine } from 'lucide-react';
import { useCallback } from 'react';
import { Link, useNavigate } from 'react-router-dom';

import { errorMessage } from '../api/client';
import { useCreateConsultation, useStats, useTemplate } from '../api/queries';
import type { ConsultationFormValues } from '../lib/validation';
import { ConsultationForm } from '../components/consultation/ConsultationForm';
import { InlineAlert } from '../components/ui/StateBlock';
import { DIAGNOSIS_FIELDS, genderLabel } from '../lib/constants';
import { filledDiagnosisCount, hasDraftContent } from '../lib/form';
import { formatNumber } from '../lib/format';
import { useDocumentTitle } from '../lib/useDocumentTitle';
import { useConsultationDraft } from '../stores/draftStore';

const FALLBACK_DISCLAIMER =
  '本结果仅基于 岐黄知识库的症状词命中做规则检索，供中医知识学习参考，不构成诊断、处方或用药建议。';

export default function ConsultPage() {
  useDocumentTitle('问诊台');
  const templateQuery = useTemplate();
  const statsQuery = useStats();
  const createMutation = useCreateConsultation();
  const navigate = useNavigate();
  const liveValues = useConsultationDraft((state) => state.values);
  const updatedAt = useConsultationDraft((state) => state.updatedAt);

  const handleValuesChange = useCallback((values: ConsultationFormValues) => {
    if (hasDraftContent(values)) {
      useConsultationDraft.getState().setValues(values);
    } else {
      useConsultationDraft.getState().clear();
    }
  }, []);

  const handleSubmit = (payload: Parameters<typeof createMutation.mutate>[0]) => {
    createMutation.mutate(payload, {
      onSuccess: (data) => {
        useConsultationDraft.getState().clear();
        navigate('/consultations/' + data.id, { state: { created: true } });
      },
    });
  };

  const filled = filledDiagnosisCount(liveValues);
  const hasDraft = hasDraftContent(liveValues);
  const summaryName = liveValues.patientName.trim() || '未署名';
  const summaryDetails = [
    liveValues.gender ? genderLabel(liveValues.gender) : null,
    liveValues.age.trim() ? liveValues.age.trim() + ' 岁' : null,
  ].filter(Boolean);
  const draftTime = updatedAt
    ? new Date(updatedAt).toLocaleTimeString('zh-CN', { hour: '2-digit', minute: '2-digit' })
    : null;

  return (
    <div className="page consult-page">
      <div className="container">
        <nav className="crumbs" aria-label="面包屑">
          <Link to="/">首页</Link>
          <span aria-hidden="true">/</span>
          <span>问诊台</span>
        </nav>
        <header className="page-head consult-head">
          <div>
            <p className="eyebrow">问诊台 · INTAKE</p>
            <h1>把不适，说清楚。</h1>
            <p className="page-head__lead">
              主诉是第一步。其余四诊可以慢慢补：先有一份案卷，之后每一次补充，都会成为新的线索。
            </p>
          </div>
          <div className="consult-head__mark" aria-hidden="true">
            <PenLine size={22} />
            <span>案卷未成</span>
          </div>
        </header>

        {templateQuery.isError ? (
          <InlineAlert tone="info" role="status">
            采集模板暂时没有加载（{errorMessage(templateQuery.error)}）。仍可直接填写并提交。
          </InlineAlert>
        ) : null}

        <div className="workbench">
          <div className="workbench__main">
            <ConsultationForm
              initialValues={liveValues}
              template={templateQuery.data}
              isSubmitting={createMutation.isPending}
              errorMessage={createMutation.isError ? errorMessage(createMutation.error) : null}
              onSubmit={handleSubmit}
              onValuesChange={handleValuesChange}
              onClear={() => useConsultationDraft.getState().clear()}
              autosaveNotice={
                hasDraft ? (
                  <span className="autosave">
                    <span className="autosave__dot" aria-hidden="true" />
                    草稿已自动保存{draftTime ? ' · ' + draftTime : ''}
                  </span>
                ) : (
                  <span className="autosave autosave--idle">内容只保存在本机浏览器</span>
                )
              }
            />
          </div>

          <aside className="workbench__side" aria-label="案边提示">
            <div className="side-card">
              <div className="side-card__top">
                <div>
                  <p className="eyebrow">THIS FILE</p>
                  <h2>案边小记</h2>
                </div>
                <ClipboardList size={20} aria-hidden="true" />
              </div>
              <p className="side-card__summary">
                <strong>{summaryName}</strong>
                {summaryDetails.length > 0 ? <span>{summaryDetails.join(' · ')}</span> : <span>基本信息待补</span>}
              </p>
              <ul className="diagnosis-progress">
                {DIAGNOSIS_FIELDS.map((field) => {
                  const done = (liveValues[field.key] ?? '').trim().length > 0;
                  return (
                    <li key={field.key} className={clsx(done && 'is-done')}>
                      <span className="diagnosis-progress__seal" aria-hidden="true">
                        {done ? <Check size={14} /> : field.char}
                      </span>
                      <span className="diagnosis-progress__label">{field.label}</span>
                      <span className="diagnosis-progress__state">{done ? '已录' : '待补'}</span>
                    </li>
                  );
                })}
              </ul>
              <div className="side-progress" aria-live="polite">
                <span>四诊已录</span>
                <strong>{filled}<small> / 4</small></strong>
              </div>
            </div>

            <div className="side-card side-card--soft">
              <p className="eyebrow">HOW IT READS</p>
              <h3>这些文字会怎么被读？</h3>
              <ol className="side-steps">
                <li>把主诉与四诊文本归入规范症状词，例如“睡不着”回到“失眠”。</li>
                <li>在方剂、中药材、典籍理论与综合知识四类里找命中。</li>
                <li>标题命中 +5、文本命中 +2，每类取前 5 条；每一项都带有出处。</li>
              </ol>
            </div>

            <p className="workbench__disclaimer">
              {templateQuery.data?.disclaimer ?? FALLBACK_DISCLAIMER}
            </p>
            <Link to="/guide" className="text-link">
              <ArrowLeft size={14} aria-hidden="true" />
              先读一读使用指南
            </Link>
            <p className="workbench__stat">{formatNumber(statsQuery.data?.knowledgeTotal)} 条知识 · 每一条都能点回原文</p>
          </aside>
        </div>
      </div>
    </div>
  );
}
