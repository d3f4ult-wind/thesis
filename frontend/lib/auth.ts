/** Đăng nhập, đăng xuất, đổi người bằng PIN, đổi mật khẩu và đổi PIN. */
import type {
  ChangePasswordRequest,
  ChangePinRequest,
  LoginRequest,
  LoginResponse,
  SwitchableAccount,
} from "@/types/auth";
import { ApiError, refreshSession, request, send, sendPublic, withAuthLock } from "@/lib/api";
import { clearCarts } from "@/lib/cart";
import { clearSession, getAccessToken, getSession, setAccessToken, setSessionStatus } from "@/lib/session";

/** Vừa mở trang hoặc vừa F5: dùng thẻ dài ngày trong cookie để vào lại, không phải gõ mật khẩu. */
export async function restoreSession(): Promise<void> {
  if (getSession().status === "error") setSessionStatus("loading");
  try {
    await refreshSession();
  } catch (error) {
    const isExpired = error instanceof ApiError && error.status === 401;
    if (!isExpired && getSession().status === "loading") setSessionStatus("error");
  }
}

export function login(body: LoginRequest): Promise<void> {
  return withAuthLock(async () => {
    const { access_token: token } = await sendPublic<LoginResponse>("/auth/login", { method: "POST", body });
    setAccessToken(token);
  });
}

/** Đăng xuất thì xoá luôn giỏ hàng nháp, vì trong giỏ có tên và số điện thoại khách. */
export function logout(): Promise<void> {
  return withAuthLock(async () => {
    await send<boolean>("/auth/logout", { method: "POST" }, getAccessToken());
    clearCarts();
    clearSession();
  });
}

/** Những người cùng cửa hàng có thể đổi sang bằng PIN. */
export function getSwitchableAccounts(signal?: AbortSignal) {
  return request<SwitchableAccount[]>("/auth/switchable", { signal });
}

/** Đổi người trên máy chung. Giỏ hàng đang gõ vẫn giữ nguyên, chỉ tên người bán đổi. */
export async function switchAccount(accountId: string, pin: string): Promise<void> {
  const { access_token: token } = await request<LoginResponse>("/auth/switch", {
    method: "POST",
    body: { account_id: accountId, pin },
  });
  setAccessToken(token);
}

/** Đổi mật khẩu xong thì các máy khác bị thoát, máy này nhận vé mới nên dùng tiếp được. */
export async function changePassword(body: ChangePasswordRequest): Promise<void> {
  const { access_token: token } = await request<LoginResponse>("/auth/change-password", { method: "POST", body });
  setAccessToken(token);
}

export async function changePin(body: ChangePinRequest): Promise<void> {
  const { access_token: token } = await request<LoginResponse>("/auth/change-pin", { method: "POST", body });
  setAccessToken(token);
}
