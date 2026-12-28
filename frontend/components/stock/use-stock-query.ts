"use client";

/** Từ khóa, trang đang xem và số dòng mỗi trang của một danh sách. Gõ xong 0,3 giây mới tìm, để không hỏi máy chủ từng chữ. */
import { useEffect, useState } from "react";

const SEARCH_DELAY = 300;

export function useStockQuery() {
  const [text, setText] = useState("");
  const [query, setQuery] = useState({ keyword: "", pageIndex: 1, pageSize: 20 });

  useEffect(() => {
    const timer = window.setTimeout(() => {
      const next = text.trim();
      setQuery((current) => (current.keyword === next ? current : { ...current, keyword: next, pageIndex: 1 }));
    }, SEARCH_DELAY);
    return () => window.clearTimeout(timer);
  }, [text]);

  return {
    text,
    setText,
    paging: { keyword: query.keyword || undefined, page_index: query.pageIndex, page_size: query.pageSize },
    setPageIndex: (pageIndex: number) => setQuery((current) => ({ ...current, pageIndex })),
    setPageSize: (pageSize: number) => setQuery((current) => ({ ...current, pageSize, pageIndex: 1 })),
  };
}

export type StockQuery = ReturnType<typeof useStockQuery>;
