import { ArrowLeft, Compass } from 'lucide-react';
import { Link } from 'react-router-dom';

import { PulseLine } from '../components/ui/Decorative';
import { useDocumentTitle } from '../lib/useDocumentTitle';

export default function NotFoundPage({
  title = '这一页，没有被收录。',
  description = '也许链接写错了，或许这张案卷已经被移走。不要紧，换一个方向。',
}: {
  title?: string;
  description?: string;
}) {
  useDocumentTitle('未找到');
  return (
    <div className="page not-found-page">
      <div className="container not-found-page__inner">
        <div className="not-found-page__number" aria-hidden="true">
          404
        </div>
        <p className="eyebrow">NOT IN THE ARCHIVE</p>
        <h1>{title}</h1>
        <p>{description}</p>
        <PulseLine className="not-found-page__pulse" />
        <div className="not-found-page__actions">
          <Link to="/" className="btn btn--primary">
            <ArrowLeft size={17} aria-hidden="true" />
            回到首页
          </Link>
          <Link to="/knowledge" className="btn btn--ghost">
            <Compass size={17} aria-hidden="true" />
            翻看知识库
          </Link>
        </div>
      </div>
    </div>
  );
}
