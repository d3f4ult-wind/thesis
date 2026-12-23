import type { LoginResponse } from "@/types/auth";
import { getRoles } from "@/lib/roles";
import { clearSession, decodeUser, getAccessToken, setAccessToken } from "@/lib/session";

const API_URL = (process.env.NEXT_PUBLIC_API_URL ?? "http://localhost:3000").replace(/\/$/, "");
const AUTH_LOCK = "thesis-auth";

export class ApiError extends Error {
  constructor(
    readonly status: number,
    message: string,
  ) {
    super(message);
  }
}

export class InactiveAccountError extends ApiError {
  constructor() {
    super(401, "Tài khoản không hoạt động.");
  }
}

interface RequestOptions {
  method?: "GET" | "POST" | "PUT" | "PATCH" | "DELETE";
  body?: unknown;
  signal?: AbortSignal;
}

const DEFAULT_MESSAGES: Record<number, string> = {
  401: "Phiên đăng nhập đã hết hạn, vui lòng đăng nhập lại.",
  403: "Bạn không có quyền thực hiện thao tác này.",
  404: "Không tìm thấy dữ liệu.",
};

async function readError(response: Response): Promise<ApiError> {
  if (response.status >= 500) {
    return new ApiError(response.status, "Máy chủ gặp lỗi, vui lòng thử lại sau.");
  }
  let detail = "";
  try {
    const problem = (await response.json()) as { detail?: unknown };
    if (typeof problem.detail === "string") detail = problem.detail.replace(/^[a-zA-Z_]+: /, "");
  } catch {
    detail = "";
  }
  return new ApiError(
    response.status,
    detail || DEFAULT_MESSAGES[response.status] || "Yêu cầu không hợp lệ.",
  );
}

export async function send<T>(path: string, options: RequestOptions, token: string | null): Promise<T> {
  const headers: Record<string, string> = {};
  const isFormData = options.body instanceof FormData;
  if (options.body !== undefined && !isFormData) headers["Content-Type"] = "application/json";
  if (token) headers.Authorization = `Bearer ${token}`;

  let response: Response;
  try {
    response = await fetch(`${API_URL}${path}`, {
      method: options.method ?? "GET",
      headers,
      body: isFormData ? (options.body as FormData) : JSON.stringify(options.body),
      credentials: "include",
      signal: options.signal,
    });
  } catch (error) {
    if (options.signal?.aborted) throw error;
    throw new ApiError(0, "Không kết nối được máy chủ. Vui lòng kiểm tra lại kết nối.");
  }

  if (!response.ok) throw await readError(response);
  return (await response.json()) as T;
}

export function withAuthLock<T>(task: () => Promise<T>): Promise<T> {
  if (!navigator.locks) return task();
  return navigator.locks.request(AUTH_LOCK, task) as Promise<T>;
}

export function sendPublic<T>(path: string, options: RequestOptions = {}): Promise<T> {
  return send<T>(path, options, null);
}

export async function acceptLogin({ access_token: token }: LoginResponse): Promise<void> {
  if (getRoles(decodeUser(token).roleCode).length === 0) {
    await send<boolean>("/auth/logout", { method: "POST" }, token).catch(() => undefined);
    throw new InactiveAccountError();
  }
  setAccessToken(token);
}

let pendingRefresh: Promise<void> | null = null;

export function refreshSession(): Promise<void> {
  pendingRefresh ??= withAuthLock(async () => {
    await acceptLogin(await sendPublic<LoginResponse>("/auth/refresh", { method: "POST" }));
  })
    .catch((error: unknown) => {
      if (error instanceof ApiError && error.status === 401) {
        clearSession(error instanceof InactiveAccountError ? error.message : undefined);
      }
      throw error;
    })
    .finally(() => {
      pendingRefresh = null;
    });
  return pendingRefresh;
}

export async function request<T>(path: string, options: RequestOptions = {}): Promise<T> {
  if (!getAccessToken()) await refreshSession();
  const token = getAccessToken();
  try {
    return await send<T>(path, options, token);
  } catch (error) {
    if (!(error instanceof ApiError) || error.status !== 401) throw error;
    if (getAccessToken() === token) await refreshSession();
    return send<T>(path, options, getAccessToken());
  }
}

export function errorMessage(error: unknown): string {
  return error instanceof ApiError ? error.message : "Có lỗi xảy ra, vui lòng thử lại.";
}
