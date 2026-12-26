import { useEffect } from 'react';

export function useDocumentTitle(title?: string): void {
  useEffect(() => {
    document.title = title ? title + ' · 岐黄问诊' : '岐黄问诊 · 中医四诊知识辅助';
  }, [title]);
}
