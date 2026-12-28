/**
 * AI ĐANG ĐĂNG NHẬP. Vé vào cửa (access token) chỉ giữ trong biến của trang, không ghi vào localStorage.
 *
 * Lý do: mã độc chèn được vào trang thì đọc được localStorage, còn biến trong module này thì không với tới từ bên ngoài.
 * F5 là mất biến, lúc đó lib/auth.ts dùng thẻ dài ngày trong cookie HttpOnly để xin vé mới, người dùng không phải gõ lại.
 */
import type { CurrentUser } from "@/types/auth";

export type Session =
  | { status: "loading"; user: null }
  | { status: "authenticated"; user: CurrentUser }
  | { status: "anonymous"; user: null }
  | { status: "error"; user: null };

const LOADING: Session = { status: "loading", user: null };

let session: Session = LOADING;
let accessToken: string | null = null;
const listeners = new Set<() => void>();

function publish(next: Session) {
  session = next;
  listeners.forEach((listener) => listener());
}

/**
 * Đọc tên và số điện thoại từ vé. Vé có dạng "phần đầu.nội dung.chữ ký", phần giữa là JSON mã hoá base64.
 * Chỉ dùng để HIỂN THỊ. Có quyền gì là do máy chủ quyết định sau khi kiểm chữ ký, sửa ở đây không qua mặt được máy chủ.
 */
export function decodeUser(token: string): CurrentUser {
  const payload = token.split(".")[1].replace(/-/g, "+").replace(/_/g, "/");
  const bytes = Uint8Array.from(atob(payload), (char) => char.charCodeAt(0));
  const claims = JSON.parse(new TextDecoder().decode(bytes)) as Partial<Record<string, unknown>>;
  return {
    id: String(claims.id ?? ""),
    name: String(claims.name ?? ""),
    phone: String(claims.phone ?? ""),
    isAdmin: claims.isAdmin === true,
  };
}

export function getAccessToken() {
  return accessToken;
}

export function setAccessToken(token: string) {
  const user = decodeUser(token);
  accessToken = token;
  publish({ status: "authenticated", user });
}

export function clearSession() {
  accessToken = null;
  publish({ status: "anonymous", user: null });
}

export function setSessionStatus(status: "loading" | "error") {
  publish({ status, user: null });
}

export function getSession() {
  return session;
}

export function getServerSession() {
  return LOADING;
}

export function subscribeSession(listener: () => void) {
  listeners.add(listener);
  return () => {
    listeners.delete(listener);
  };
}
