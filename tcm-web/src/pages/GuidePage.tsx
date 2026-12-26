import { ArrowRight, CircleAlert, Compass, ListChecks, ShieldCheck } from 'lucide-react';
import { Link } from 'react-router-dom';

import { errorMessage } from '../api/client';
import { useStats, useTemplate } from '../api/queries';
import { ErrorState, LoadingBlock } from '../components/ui/StateBlock';
import { PulseLine } from '../components/ui/Decorative';
import { formatNumber } from '../lib/format';
import { useDocumentTitle } from '../lib/useDocumentTitle';

export default function GuidePage() {
  useDocumentTitle('使用指南');
  const templateQuery = useTemplate();
  const statsQuery = useStats();

  if (templateQuery.isPending) {
    return (
      <div className="page guide-page">
        <div className="container guide-loading">
          <LoadingBlock label="正在整理这份指南…" />
        </div>
      </div>
    );
  }

  if (templateQuery.isError) {
    return (
      <div className="page guide-page">
        <div className="container guide-loading">
          <ErrorState message={errorMessage(templateQuery.error)} onRetry={() => templateQuery.refetch()} />
        </div>
      </div>
    );
  }

  const template = templateQuery.data;
  const stats = statsQuery.data;

  return (
    <div className="page guide-page">
      <div className="container">
        <nav className="crumbs" aria-label="面包屑">
          <Link to="/">首页</Link>
          <span aria-hidden="true">/</span>
          <span>使用指南</span>
        </nav>

        <header className="page-head guide-head">
          <div>
            <p className="eyebrow">GUIDE · 使用指南</p>
            <h1>先把话说清楚，<br />再让证据说话。</h1>
            <p className="page-head__lead">
              这是一份中医知识辅助工具的使用说明。它会做什么、不会做什么，以及怎么看懂它给出的线索。
            </p>
          </div>
          <Link to="/consult" className="btn btn--primary btn--lg">
            开始问诊
            <ArrowRight size={18} aria-hidden="true" />
          </Link>
        </header>

        <section className="guide-values" aria-label="使用前请知道">
          <div className="guide-value">
            <ShieldCheck size={22} aria-hidden="true" />
            <h2>它不是医生</h2>
            <p>结果只来自规则匹配，不构成诊断、处方或用药建议。请让执业医师判断。</p>
          </div>
          <div className="guide-value">
            <Compass size={22} aria-hidden="true" />
            <h2>它做的是找线索</h2>
            <p>把输入中的症状词，拿去 {formatNumber(stats?.knowledgeTotal ?? 317582)} 条 岐黄知识里找相关条目，并把出处摊开。</p>
          </div>
          <div className="guide-value">
            <ListChecks size={22} aria-hidden="true" />
            <h2>结果可以追问</h2>
            <p>每条参考都有来源、分类、命中词与分数。点进去能看到原表字段和正文。</p>
          </div>
        </section>

        <section className="guide-section" aria-labelledby="template-heading">
          <div className="section-heading">
            <div>
              <p className="eyebrow">THE TEMPLATE</p>
              <h2 id="template-heading">采集模板</h2>
            </div>
            <p className="section-heading__side">只填主诉也可以；知道多少填多少，之后可随时补充。</p>
          </div>
          <div className="guide-template">
            {template.sections.map((section) => (
              <article key={section.code} className="guide-template__section">
                <p className="guide-template__code">{section.code}</p>
                <h3>{section.title}</h3>
                <p className="guide-template__description">{section.description}</p>
                <ul>
                  {section.fields.map((field) => (
                    <li key={field.name}>
                      <span className="guide-template__field-name">{field.label}</span>
                      <span className="guide-template__field-meta">
                        {field.required ? '必填' : '可选'} · 最多 {field.maxLength} 字
                      </span>
                      {field.placeholder ? <span className="guide-template__placeholder">{field.placeholder}</span> : null}
                    </li>
                  ))}
                </ul>
              </article>
            ))}
          </div>
        </section>

        <div className="guide-two-col">
          <section className="guide-urgent" aria-labelledby="urgent-heading">
            <div className="guide-urgent__icon" aria-hidden="true">
              <CircleAlert size={24} />
            </div>
            <p className="eyebrow">SAFETY FIRST</p>
            <h2 id="urgent-heading">出现这些，先就医。</h2>
            <p>
              输入里命中以下警示词时，页面会先显示安全提示。请不要等待本站分析结果：
              立即拨打 120，或前往最近的急诊。
            </p>
            <div className="guide-urgent__signs">
              {template.urgentSigns.map((sign) => (
                <span key={sign}>{sign}</span>
              ))}
            </div>
          </section>

          <section className="guide-read" aria-labelledby="read-heading">
            <p className="eyebrow">HOW TO READ</p>
            <h2 id="read-heading">结果怎么读？</h2>
            <ol>
              <li>
                <strong>先看线索。</strong>
                matchedTerms 是被归一的症状词，它们决定了后面会检索什么。
              </li>
              <li>
                <strong>再看分数。</strong>
                标题命中 +5，正文/摘要命中 +2；每个来源只取前 5 条，最多 20 条参考。
              </li>
              <li>
                <strong>最后回到原文。</strong>
                分数不是疗效，也不是患病概率。点开条目，自己读它的出处、上下文与适用范围。
              </li>
            </ol>
            <p className="guide-read__note">本页的 “分数” 是检索相关度，不是医疗确定性。</p>
          </section>
        </div>

        <section className="guide-symptoms" aria-labelledby="symptoms-heading">
          <div className="section-heading">
            <div>
              <p className="eyebrow">THE LEXICON</p>
              <h2 id="symptoms-heading">它认识 {template.symptomHints.length} 个症状词</h2>
            </div>
            <p className="section-heading__side">
              同义词会归一，例如“睡不着”会回到“失眠”。不在词表里的词，也会按原文短语去检索。
            </p>
          </div>
          <div className="symptom-cloud">
            {template.symptomHints.map((term) => (
              <span key={term}>{term}</span>
            ))}
          </div>
          <PulseLine className="guide-symptoms__pulse" />
        </section>

        <section className="guide-closing">
          <p className="eyebrow">A GENTLE REMINDER</p>
          <p>{template.disclaimer}</p>
          <Link to="/consult" className="btn btn--primary">
            好，开始问诊
            <ArrowRight size={17} aria-hidden="true" />
          </Link>
        </section>
      </div>
    </div>
  );
}
