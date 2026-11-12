import { useEffect } from 'react';

// 卸载或标题清空时恢复原网页标题
export function useDocumentTitle(title: string | null) {
  useEffect(() => {
    if (!title) return;
    const originalTitle = document.title;
    document.title = title;
    return () => {
      document.title = originalTitle;
    };
  }, [title]);
}
