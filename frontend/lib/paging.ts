/** Tải hết các trang của một danh sách, dùng cho danh sách ngắn như cửa hàng, biến thể. */
import type { PagedResponse } from "@/types/paging";

const MAX_PAGE_SIZE = 100;

export async function loadAllPages<T>(
  loadPage: (paging: { page_index: number; page_size: number }) => Promise<PagedResponse<T>>,
): Promise<T[]> {
  const items: T[] = [];
  for (let pageIndex = 1; ; pageIndex++) {
    const page = await loadPage({ page_index: pageIndex, page_size: MAX_PAGE_SIZE });
    items.push(...page.items);
    if (page.items.length === 0 || pageIndex * MAX_PAGE_SIZE >= page.total_items) return items;
  }
}
