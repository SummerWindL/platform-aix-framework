import { ArrowRight, BookOpen, Leaf, Sparkles } from 'lucide-react';
import { Link } from 'react-router-dom';

import { useStats, useTemplate } from '../api/queries';
import { ChapterMark, FourDiagnosisOrbit, PulseLine } from '../components/ui/Decorative';
import { SOURCE_META, SOURCE_ORDER, sourceCount } from '../lib/constants';
import { formatNumber } from '../lib/format';
import { useDocumentTitle } from '../lib/useDocumentTitle';

const STEPS = [
  {
    index: '01',
    title: '写下主诉',
    text: '用一句话说清最困扰你的感受。也可以点一下常用词，快速补充。',
  },
  {
    index: '02',
    title: '补录四诊',
    text: '望其色、闻其声、问其症、切其脉。知道多少写多少，不必一次写全。',
  },
  {
    index: '03',
    title: '循证找线索',
    text: '从 31 万余条 岐黄知识里找出可追溯的方剂、药材、典籍与文章。',
  },
];

export default function HomePage() {
  useDocumentTitle('首页');
  const statsQuery = useStats();
  const templateQuery = useTemplate();
  const stats = statsQuery.data;
  const symptomCount = templateQuery.data?.symptomHints.length ?? 89;
  const statsError = statsQuery.isError;

  return (
    <div className="page home-page">
      <section className="hero container">
        <div className="hero__copy">
          <p className="eyebrow hero__eyebrow">
            <span>四诊合参</span>
            <i aria-hidden="true" />
            <span>知识为凭</span>
          </p>
          <h1 className="hero__title">
            观其脉证，
            <br />
            <span>知犯何逆。</span>
          </h1>
          <p className="hero__source">《伤寒论》</p>
          <p className="hero__lead">
            从一句主诉开始，把望、闻、问、切里的细微信号整理成线索，
            再回到 岐黄知识库，看看那些有出处的参考。
          </p>
          <div className="hero__actions">
            <Link to="/consult" className="btn btn--primary btn--lg">
              <Sparkles size={18} aria-hidden="true" />
              开始问诊
              <ArrowRight size={18} aria-hidden="true" />
            </Link>
            <Link to="/knowledge" className="btn btn--ghost btn--lg">
              <BookOpen size={18} aria-hidden="true" />
              翻看知识库
            </Link>
          </div>
          <p className="hero__fineprint">无需登录 · 四诊可稍后补 · 每次结果都可追溯</p>
        </div>

        <div className="hero__art">
          <FourDiagnosisOrbit />
        </div>
      </section>

      <section className="stats-band container" aria-label="岐黄知识数据概况" aria-busy={statsQuery.isPending}>
        <div className="stats-band__lead">
          <p className="eyebrow">THE GROUND WE STAND ON</p>
          <p>这不是凭空猜测，<br />是 31 万余条知识。</p>
        </div>
        <dl className="hero-stats">
          <div>
            <dt>知识条目</dt>
            <dd>{formatNumber(stats?.sourceTotal)}</dd>
            <span>岐黄知识库 · 四类馆藏</span>
          </div>
          <div>
            <dt>方剂</dt>
            <dd>{formatNumber(stats?.formulaCount)}</dd>
            <span>组成 · 功效 · 用法</span>
          </div>
          <div>
            <dt>典籍理论</dt>
            <dd>{formatNumber(stats?.theoryCount)}</dd>
            <span>教材与医籍原文</span>
          </div>
          <div>
            <dt>症状词</dt>
            <dd>{symptomCount}</dd>
            <span>含同义词 · 可归一</span>
          </div>
        </dl>
        {statsError ? <p className="stats-band__error">数据概况暂时没有加载出来，不影响开始问诊。</p> : null}
      </section>

      <section className="home-section container" aria-labelledby="how-heading">
        <div className="section-heading">
          <div>
            <p className="eyebrow">THE CONSULTATION</p>
            <h2 id="how-heading">一次问诊，三步。</h2>
          </div>
          <p className="section-heading__side">不是填表，是把线索慢慢放回它该在的位置。</p>
        </div>
        <ol className="process-grid">
          {STEPS.map((step) => (
            <li key={step.index} className="process-card">
              <ChapterMark index={step.index} label="STEP" />
              <h3>{step.title}</h3>
              <p>{step.text}</p>
            </li>
          ))}
        </ol>
      </section>

      <section className="home-sources container" aria-labelledby="sources-heading">
        <div className="section-heading">
          <div>
            <p className="eyebrow">THE SOURCES</p>
            <h2 id="sources-heading">一方一药，皆有出处。</h2>
          </div>
          <p className="section-heading__side">
            这些是 岐黄的四种知识源。点开任意一类，直接进入可搜索的知识库。
          </p>
        </div>
        <div className="source-grid">
          {SOURCE_ORDER.map((source) => {
            const meta = SOURCE_META[source];
            return (
              <Link
                key={source}
                to={'/knowledge?source=' + source}
                className="source-card"
                data-source={source}
              >
                <div className="source-card__top">
                  <span className="source-card__seal" aria-hidden="true">
                    {meta.seal}
                  </span>
                  <span className="source-card__latin">{meta.latin}</span>
                  <ArrowRight className="source-card__arrow" size={18} aria-hidden="true" />
                </div>
                <h3>{meta.label}</h3>
                <p>{meta.blurb}</p>
                <div className="source-card__count">
                  <strong>{formatNumber(stats ? sourceCount(stats, source) : undefined)}</strong>
                  <span>条知识</span>
                </div>
              </Link>
            );
          })}
        </div>
      </section>

      <section className="home-quote container" aria-label="中医箴言">
        <Leaf size={22} aria-hidden="true" />
        <blockquote>上工治未病，不治已病，此之谓也。</blockquote>
        <cite>《黄帝内经》</cite>
        <PulseLine className="home-quote__pulse" />
      </section>

      <section className="home-closing container">
        <div className="home-closing__inner">
          <p className="eyebrow">READY WHEN YOU ARE</p>
          <h2>有一句话想说，<br />就从这里开始。</h2>
          <Link to="/consult" className="btn btn--light btn--lg">
            写下第一句主诉
            <ArrowRight size={18} aria-hidden="true" />
          </Link>
          <p className="home-closing__note">
            岐黄问诊不是诊断，也不开具处方。它只负责把线索和出处放在一起。
          </p>
        </div>
      </section>
    </div>
  );
}
