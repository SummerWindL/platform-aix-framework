import clsx from 'clsx';
import { ArrowUpRight } from 'lucide-react';
import { Link } from 'react-router-dom';

import type { TcmRecommendation } from '../../api/types';
import { sourceMeta } from '../../lib/constants';
import { SourceBadge } from '../ui/SourceBadge';

export function RecommendationCard({
  recommendation,
  rank,
  maxScore,
}: {
  recommendation: TcmRecommendation;
  rank: number;
  maxScore: number;
}) {
  const meta = sourceMeta(recommendation.source);
  const percent = maxScore > 0 ? Math.max(10, Math.round((recommendation.score / maxScore) * 100)) : 0;

  return (
    <article className="recommendation-card" data-source={recommendation.source}>
      <div className="recommendation-card__top">
        <span className="recommendation-card__rank" aria-label={'第 ' + rank + ' 条'}>
          {String(rank).padStart(2, '0')}
        </span>
        <SourceBadge source={recommendation.source} />
        <span className="recommendation-card__category">{recommendation.categoryName ?? meta.seal}</span>
      </div>

      <h3 className="recommendation-card__title">
        <Link to={'/knowledge/' + recommendation.source + '/' + recommendation.id}>
          {recommendation.title}
        </Link>
      </h3>

      <p className="recommendation-card__excerpt">{recommendation.excerpt ?? '暂无可展示摘要，点开原文查看。'}</p>

      {recommendation.matchedTerms.length > 0 ? (
        <div className="recommendation-card__terms" aria-label="命中的症状线索">
          {recommendation.matchedTerms.slice(0, 8).map((term) => (
            <span key={term}>{term}</span>
          ))}
          {recommendation.matchedTerms.length > 8 ? (
            <span className="recommendation-card__more">+{recommendation.matchedTerms.length - 8}</span>
          ) : null}
        </div>
      ) : null}

      <div className="recommendation-card__foot">
        <div className="score-line" aria-label={'规则匹配分 ' + recommendation.score}>
          <span className="score-line__label">规则匹配分</span>
          <span className="score-line__track">
            <span className={clsx('score-line__fill')} style={{ width: percent + '%' }} />
          </span>
          <strong>{recommendation.score}</strong>
        </div>
        <Link
          className="text-link recommendation-card__link"
          to={'/knowledge/' + recommendation.source + '/' + recommendation.id}
          aria-label={'翻看 ' + recommendation.title + ' 原文'}
        >
          翻看原文
          <ArrowUpRight size={15} aria-hidden="true" />
        </Link>
      </div>
    </article>
  );
}
