/* eslint-disable react-refresh/only-export-components */
import { Suspense, lazy, type ReactNode } from 'react';
import { createBrowserRouter } from 'react-router-dom';

import { AppShell } from './components/layout/AppShell';
import { LoadingBlock } from './components/ui/StateBlock';
import NotFoundPage from './pages/NotFoundPage';
import RouteErrorPage from './pages/RouteErrorPage';

const HomePage = lazy(() => import('./pages/HomePage'));
const ConsultPage = lazy(() => import('./pages/ConsultPage'));
const ConsultationsPage = lazy(() => import('./pages/ConsultationsPage'));
const ConsultationDetailPage = lazy(() => import('./pages/ConsultationDetailPage'));
const KnowledgePage = lazy(() => import('./pages/KnowledgePage'));
const KnowledgeDetailPage = lazy(() => import('./pages/KnowledgeDetailPage'));
const GuidePage = lazy(() => import('./pages/GuidePage'));

function lazyPage(node: ReactNode) {
  return (
    <Suspense
      fallback={
        <div className="page">
          <div className="container case-loading">
            <LoadingBlock label="正在翻开下一页…" />
          </div>
        </div>
      }
    >
      {node}
    </Suspense>
  );
}

export const router = createBrowserRouter([
  {
    element: <AppShell />,
    errorElement: <RouteErrorPage />,
    children: [
      { index: true, element: lazyPage(<HomePage />) },
      { path: 'consult', element: lazyPage(<ConsultPage />) },
      { path: 'consultations', element: lazyPage(<ConsultationsPage />) },
      { path: 'consultations/:id', element: lazyPage(<ConsultationDetailPage />) },
      { path: 'knowledge', element: lazyPage(<KnowledgePage />) },
      { path: 'knowledge/:source/:id', element: lazyPage(<KnowledgeDetailPage />) },
      { path: 'guide', element: lazyPage(<GuidePage />) },
      { path: '*', element: <NotFoundPage /> },
    ],
  },
]);