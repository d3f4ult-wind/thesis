"use client";

/**
 * TẢI DỮ LIỆU CHO MÀN HÌNH, trả về đủ ba trạng thái: đang tải, lỗi, và dữ liệu.
 *
 * "name" là tên của lần tải. Tên đổi (gõ từ khoá khác, sang trang khác) thì tự tải lại và huỷ lần tải cũ,
 * nên kết quả cũ về muộn không đè lên kết quả mới. Gọi reload() để tải lại với cùng tên.
 */

import { useCallback, useEffect, useEffectEvent, useState } from "react";
import { errorMessage } from "@/lib/api";

interface Result<T> {
  key: string;
  data: T | null;
  error: string;
}

export function useQuery<T>(name: string, load: (signal: AbortSignal) => Promise<T>) {
  const [version, setVersion] = useState(0);
  const [result, setResult] = useState<Result<T>>({ key: "", data: null, error: "" });
  const key = `${version}:${name}`;
  const onLoad = useEffectEvent(load);

  useEffect(() => {
    const controller = new AbortController();
    onLoad(controller.signal)
      .then((data) => {
        if (!controller.signal.aborted) setResult({ key, data, error: "" });
      })
      .catch((cause: unknown) => {
        if (!controller.signal.aborted) setResult({ key, data: null, error: errorMessage(cause) });
      });
    return () => controller.abort();
  }, [key]);

  const reload = useCallback(() => setVersion((value) => value + 1), []);

  return { data: result.data, error: result.key === key ? result.error : "", isLoading: result.key !== key, reload };
}
