"use client";

/**
 * Ai đang đăng nhập, dùng trong component. useSyncExternalStore nối React với biến nằm ngoài React (lib/session.ts):
 * biến đổi là mọi chỗ đang dùng useSession() tự vẽ lại, ví dụ đổi người thì tên ở góc trên đổi ngay.
 */
import { useSyncExternalStore } from "react";
import { getServerSession, getSession, subscribeSession } from "@/lib/session";

export function useSession() {
  return useSyncExternalStore(subscribeSession, getSession, getServerSession);
}
