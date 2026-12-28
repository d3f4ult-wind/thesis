"use client";

/**
 * CHE GIÁ NHẬP để khách đứng cạnh quầy không nhìn thấy. Có hai cách xem:
 *   - Bấm vào ô của một món: chỉ hiện món đó. Dùng lúc khách đang hỏi bớt giá, chủ liếc nhanh một món.
 *   - Bấm "Hiện hết" ở đầu cột: hiện cả bảng. Dùng lúc vắng khách, cần so nhiều món.
 * Cả hai tự che lại sau 30 giây, hoặc khi chuyển sang thẻ khác của trình duyệt.
 *
 * Đây chỉ là che mắt khách. Với nhân viên thì máy chủ không gửi giá nhập về, nên không có gì để hiện.
 */
import { useEffect, useState } from "react";

const HIDE_AFTER = 30_000;
const ALL = "all";

export interface CostReveal {
  isAllRevealed: boolean;
  isRevealed: (productId: string) => boolean;
  toggle: (productId: string) => void;
  toggleAll: () => void;
}

export function useCostReveal(): CostReveal {
  // null = đang che hết, "all" = hiện cả bảng, còn lại là id của món đang hiện. Mỗi lúc chỉ hiện một món
  const [revealed, setRevealed] = useState<string | null>(null);

  useEffect(() => {
    if (revealed === null) return;
    const timer = window.setTimeout(() => setRevealed(null), HIDE_AFTER);
    const handleVisibility = () => {
      if (document.hidden) setRevealed(null);
    };
    document.addEventListener("visibilitychange", handleVisibility);
    return () => {
      window.clearTimeout(timer);
      document.removeEventListener("visibilitychange", handleVisibility);
    };
  }, [revealed]);

  return {
    isAllRevealed: revealed === ALL,
    isRevealed: (productId) => revealed === ALL || revealed === productId,
    toggle: (productId) => setRevealed((current) => (current === productId ? null : productId)),
    toggleAll: () => setRevealed((current) => (current === ALL ? null : ALL)),
  };
}
