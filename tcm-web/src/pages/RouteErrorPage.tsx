import { Link, isRouteErrorResponse, useRouteError } from 'react-router-dom';

import { ErrorState } from '../components/ui/StateBlock';

export default function RouteErrorPage() {
  const error = useRouteError();
  const message = isRouteErrorResponse(error)
    ? error.status + ' · ' + error.statusText
    : error instanceof Error
      ? error.message
      : '页面在加载时遇到了未知问题。';

  return (
    <div className="page route-error-page">
      <div className="container route-error-page__inner">
        <p className="eyebrow">SOMETHING WENT WRONG</p>
        <h1>这一页走岔了路。</h1>
        <ErrorState message={message} />
        <Link className="btn btn--primary" to="/">
          回到首页
        </Link>
      </div>
    </div>
  );
}
