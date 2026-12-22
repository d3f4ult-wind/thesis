import type { ChangePasswordRequest, LoginRequest, LoginResponse } from "@/types/auth";
import { ApiError, refreshSession, request, send, sendPublic, withAuthLock } from "@/lib/api";
import { clearSession, getAccessToken, getSession, setAccessToken, setSessionStatus } from "@/lib/session";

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
    const response = await sendPublic<LoginResponse>("/auth/login", { method: "POST", body });
    setAccessToken(response.access_token);
  });
}

export function logout(): Promise<void> {
  return withAuthLock(async () => {
    await send<boolean>("/auth/logout", { method: "POST" }, getAccessToken());
    clearSession();
  });
}

export async function changePassword(body: ChangePasswordRequest): Promise<void> {
  await request<boolean>("/auth/change-password", { method: "POST", body });
  clearSession();
}
