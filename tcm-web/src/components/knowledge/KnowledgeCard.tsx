import { ArrowUpRight } from 'lucide-react';
import { Link } from 'react-router-dom';

import type { KnowledgeCard as KnowledgeCardModel } from '../../api/types';
import { SourceBadge } from '../ui/SourceBadge';

export function KnowledgeCard({ item }: { item: KnowledgeCardModel }) {
  return (
    <Link
      to={'/knowledge/' + item.source + '/' + item.id}
      className="knowledge-card"
      data-source={item.source}
      aria-label={'查看知识条目：' + item.title}
    >
      <div className="knowledge-card__top">
        <SourceBadge source={item.source} />
        <span className="knowledge-card__category">{item.categoryName ?? '未分类'}</span>
        <span className="knowledge-card__arrow" aria-hidden="true">
          <ArrowUpRight size={18} />
        </span>
      </div>
      <h3>{item.title}</h3>
      {item.subtitle ? <p className="knowledge-card__subtitle">{item.subtitle}</p> : null}
      <p className="knowledge-card__excerpt">{item.excerpt || '暂无摘要，点开查看原表字段。'}</p>
    </Link>
  );
}
