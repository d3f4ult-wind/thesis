/**
 * GỌI MÁY CHỦ. Mọi yêu cầu của giao diện đều đi qua hàm request() ở file này.
 *
 * Hàm request tự gắn vé vào cửa, tự xin vé mới khi vé 15 phút hết hạn rồi gửi lại, và đổi mọi loại lỗi thành ApiError
 * có câu tiếng Việt để hiện cho người dùng.
 */
import type { LoginResponse } from "@/types/auth";
import { clearSession, getAccessToken, setAccessToken } from "@/lib/session";

const API_URL = (process.env.NEXT_PUBLIC_API_URL ?? "http://localhost:3000").replace(/\/$/, "");
const AUTH_LOCK = "thesis-auth";

/** Lỗi do máy chủ trả về. "data" chứa thông tin gắn thêm, ví dụ danh sách món thiếu hàng (shortages). */
export class ApiError extends Error {
  constructor(
    readonly status: number,
    message: string,
    readonly data: Record<string, unknown> = {},
  ) {
    super(message);
  }
}

interface RequestOptions {
  method?: "GET" | "POST" | "PUT" | "PATCH" | "DELETE";
  body?: unknown;
  signal?: AbortSignal;
  responseType?: "json" | "blob";
}

const DEFAULT_MESSAGES: Record<number, string> = {
  401: "Phiên đăng nhập đã hết hạn, vui lòng đăng nhập lại.",
  403: "Bạn không có quyền thực hiện thao tác này.",
  404: "Không tìm thấy dữ liệu.",
};

/** Máy chủ luôn trả lỗi dạng { status, detail: "câu tiếng Việt", ... }. Không đọc được thì dùng câu mặc định. */
async function readError(response: Response): Promise<ApiError> {
  let data: Record<string, unknown> = {};
  try {
    data = (await response.json()) as Record<string, unknown>;
  } catch {
    // Nội dung không phải JSON, ví dụ trang báo lỗi của proxy
  }
  const fallback =
    response.status >= 500 ? "Máy chủ gặp lỗi, vui lòng thử lại sau." : "Yêu cầu không hợp lệ.";
  const detail = typeof data.detail === "string" ? data.detail : "";
  return new ApiError(response.status, detail || DEFAULT_MESSAGES[response.status] || fallback, data);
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
  return (options.responseType === "blob" ? await response.blob() : await response.json()) as T;
}

/** Hàng chờ riêng của tab này, dùng khi trình duyệt không có navigator.locks. */
let authQueue: Promise<unknown> = Promise.resolve();

/**
 * Mở app ở hai tab cùng lúc thì hai tab dùng chung một cookie, mà mỗi thẻ dài ngày chỉ đổi được một lần.
 * navigator.locks bắt các tab xếp hàng, để không có chuyện hai tab cùng đổi rồi một tab bị đăng xuất oan.
 *
 * Mở bằng địa chỉ mạng trong nhà (http://192.168...) thì trình duyệt không cho dùng navigator.locks. Lúc đó ít nhất cũng
 * phải xếp hàng trong cùng một tab: lần "thử vào lại" chạy chậm mà về sau lần đăng nhập thì sẽ xoá mất phiên vừa có.
 */
export function withAuthLock<T>(task: () => Promise<T>): Promise<T> {
  if (navigator.locks) return navigator.locks.request(AUTH_LOCK, task) as Promise<T>;
  const result = authQueue.then(task);
  authQueue = result.catch(() => undefined);
  return result;
}

export function sendPublic<T>(path: string, options: RequestOptions = {}): Promise<T> {
  return send<T>(path, options, null);
}

/** Nhiều yêu cầu cùng hết vé một lúc thì chỉ xin vé mới một lần, các yêu cầu khác chờ chung. */
let pendingRefresh: Promise<void> | null = null;

export function refreshSession(): Promise<void> {
  pendingRefresh ??= withAuthLock(async () => {
    const { access_token: token } = await sendPublic<LoginResponse>("/auth/refresh", { method: "POST" });
    setAccessToken(token);
  })
    .catch((error: unknown) => {
      if (error instanceof ApiError && error.status === 401) clearSession();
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

/** Lỗi 409: dữ liệu trong máy chủ khác với những gì đang hiện trên màn hình, ví dụ có người vừa bán hoặc vừa sửa giá. */
export function isConflict(error: unknown): error is ApiError {
  return error instanceof ApiError && error.status === 409;
}

/** Mất mạng giữa chừng: không biết máy chủ đã lưu hay chưa. */
export function isNetworkError(error: unknown): boolean {
  return error instanceof ApiError && error.status === 0;
}

export function errorMessage(error: unknown): string {
  return error instanceof ApiError ? error.message : "Có lỗi xảy ra, vui lòng thử lại.";
}
