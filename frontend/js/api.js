/**
 * Gọi REST API dùng chung cho mọi trang.
 * ĐÃ SỬA KHI REFACTOR sang bộ khung (E:\thesis – REFACTOR.md R08, R12, R13, R17):
 * - Đăng nhập bằng JWT: ACCESS TOKEN (sống 15 phút) giữ trong sessionStorage của tab, gửi kèm header
 *   "Authorization: Bearer <token>" ở MỌI yêu cầu API. Bản gốc dùng cookie phiên + CSRF token – đã bỏ
 *   (không còn GET /api/csrf).
 * - 401 (chưa có / hết hạn token) -> tự gọi POST /api/auth/refresh MỘT lần (trình duyệt tự gửi cookie
 *   refresh_token HttpOnly) -> nhận token mới -> gọi lại yêu cầu cũ. Refresh hỏng -> về trang đăng nhập;
 *   tài khoản vừa bị khoá (code ACCOUNT_DISABLED) -> login.html?disabled để báo lý do.
 * - Lỗi theo khuôn ProblemDetail của bộ khung: câu tiếng Việt ở trường "detail" (bản gốc là "message"),
 *   mã lỗi ở "code", chi tiết ở "details" – Api vẫn ném Error có .message / .code / .details như cũ
 *   nên các trang khác không phải sửa.
 * - Mất mạng / máy chủ tắt -> lỗi NETWORK_ERROR với câu tiếng Việt (thay vì "Failed to fetch").
 * - Máy chủ trả lỗi không phải JSON (ví dụ 502 từ proxy) -> câu báo chung kèm mã HTTP.
 * - download(url, tenFileMacDinh): tải file (ví dụ Excel sổ doanh thu) có kèm token, vẫn báo lỗi đẹp nếu server trả lỗi.
 * - (21/12/2026 – ảnh sản phẩm, D24) upload(url, formData): gửi FILE (multipart/form-data) kèm token;
 *   blob(url): tải ẢNH về dạng Blob kèm token. Ảnh nằm sau đăng nhập nên KHÔNG gắn thẳng <img src="/api/...">
 *   được (thẻ <img> không gửi header Authorization) – phải tải bằng fetch rồi tạo "đường dẫn tạm" blob:.
 * - (25/12/2026) Đăng xuất thì xoá luôn giỏ hàng nháp trên máy (có tên và SĐT khách).
 * (Hàm withOwnerPin của cơ chế "PIN chủ" cũ – D01 – đã xoá ngày 03/12/2026: báo cáo giờ bảo vệ theo vai trò.)
 */
const Api = (() => {
  /** Tên khoá lưu access token trong sessionStorage (mỗi tab một bản; đóng tab là mất – đã có refresh bù lại). */
  const TOKEN_KEY = 'access_token';
  /** Promise của lần refresh đang chạy: nhiều yêu cầu cùng gặp 401 thì chỉ gọi refresh MỘT lần rồi dùng chung. */
  let refreshing = null;

  /** Đọc access token (try/catch: vài chế độ trình duyệt chặn sessionStorage). */
  function getToken() {
    try {
      return sessionStorage.getItem(TOKEN_KEY);
    } catch (e) {
      return null;
    }
  }

  /** Lưu access token mới (null = xoá). Dùng sau khi đăng nhập, refresh, đổi người bằng PIN. */
  function setToken(token) {
    try {
      if (token) sessionStorage.setItem(TOKEN_KEY, token);
      else sessionStorage.removeItem(TOKEN_KEY);
    } catch (e) {
      /* bỏ qua */
    }
  }

  /** Header Authorization nếu đang có token. */
  function authHeaders() {
    const token = getToken();
    return token ? { Authorization: 'Bearer ' + token } : {};
  }

  /**
   * Lấy access token mới bằng cookie refresh_token (POST /api/auth/refresh).
   * @returns {Promise<{ok: boolean, code?: string}>} ok = true nếu đã có token mới
   */
  function refreshToken() {
    if (!refreshing) {
      refreshing = (async () => {
        try {
          const res = await fetch('/api/auth/refresh', {
            method: 'POST',
            credentials: 'same-origin',
            headers: { Accept: 'application/json' },
          });
          const data = await res.json().catch(() => null);
          if (res.ok && data?.access_token) {
            setToken(data.access_token);
            return { ok: true };
          }
          setToken(null);
          return { ok: false, code: data?.code };
        } catch (networkError) {
          return { ok: false, code: 'NETWORK_ERROR' };
        }
      })();
      // Xong (thành công hay thất bại) thì cho phép lần refresh sau.
      refreshing.finally(() => {
        refreshing = null;
      });
    }
    return refreshing;
  }

  /**
   * (25/12/2026) Xoá giỏ hàng nháp mà trang bán hàng lưu trong localStorage. Giỏ nháp có tên và SĐT khách, để lại thì người
   * dùng máy sau mở ra là thấy. Tên khoá phải giống DRAFT_KEY trong sale.js.
   */
  function clearDraft() {
    try {
      localStorage.removeItem('qlbh_sale_draft_v1');
    } catch (e) {
      /* trình duyệt chặn localStorage thì cũng không có gì để xoá */
    }
  }

  /** Về trang đăng nhập (xoá token). Tài khoản bị khoá -> ?disabled; đồng thời huỷ phiên phía server. */
  function goToLogin(code) {
    setToken(null);
    if (code === 'ACCOUNT_DISABLED') {
      clearDraft();
      // Hết phiên bình thường thì KHÔNG xoá giỏ: đăng nhập lại là làm tiếp được đơn đang dở.
      // keepalive: yêu cầu vẫn gửi đi dù trang chuyển ngay sau đó.
      fetch('/api/auth/logout', { method: 'POST', credentials: 'same-origin', keepalive: true }).catch(() => {});
    }
    if (!location.pathname.endsWith('/login.html')) {
      location.href = code === 'ACCOUNT_DISABLED' ? '/login.html?disabled' : '/login.html';
    }
  }

  /**
   * Xử lý chung khi gặp 401: thử refresh một lần (trừ khi tài khoản đã bị khoá).
   * @returns {Promise<boolean>} true = đã có token mới, nên gọi lại yêu cầu cũ
   */
  async function handleUnauthorized(code, retried) {
    if (code !== 'ACCOUNT_DISABLED' && !retried) {
      const r = await refreshToken();
      if (r.ok) return true;
      goToLogin(r.code);
      return false;
    }
    goToLogin(code);
    return false;
  }

  /** Câu lỗi tiếng Việt trong JSON lỗi: "detail" (ProblemDetail của bộ khung), dự phòng "message" (bản gốc). */
  function errorText(data, status) {
    return data?.detail || data?.message || httpFallbackMessage(status);
  }

  /** Lỗi khi KHÔNG gửi được yêu cầu (fetch ném lỗi): mất mạng, máy chủ tắt, sai địa chỉ. */
  function networkFailure() {
    const err = new Error('Không kết nối được máy chủ. Kiểm tra mạng (hoặc máy chủ có đang chạy không) rồi thử lại.');
    err.code = 'NETWORK_ERROR';
    return err;
  }

  /** Câu báo khi máy chủ trả lỗi mà KHÔNG có JSON (ví dụ 502 từ proxy khi ứng dụng đang khởi động lại). */
  function httpFallbackMessage(status) {
    return status >= 500
      ? `Máy chủ đang gặp sự cố (lỗi ${status}). Vui lòng thử lại sau ít phút.`
      : `Yêu cầu không thành công (lỗi ${status}).`;
  }

  async function request(method, url, body, retried = false) {
    // "...authHeaders()": chép các cặp khoá-giá trị (Authorization) vào đối tượng headers.
    const headers = { Accept: 'application/json', ...authHeaders() };
    // (21/12/2026) body là FormData (gửi file ảnh): KHÔNG tự đặt Content-Type – trình duyệt tự ghi
    // "multipart/form-data; boundary=..." (boundary là chuỗi ngăn cách các phần, phải khớp với nội dung gửi đi).
    const isForm = typeof FormData !== 'undefined' && body instanceof FormData;
    if (body !== undefined && !isForm) headers['Content-Type'] = 'application/json';
    let res;
    try {
      res = await fetch(url, {
        method,
        headers,
        credentials: 'same-origin',
        body: body === undefined ? undefined : (isForm ? body : JSON.stringify(body)),
      });
    } catch (networkError) {
      throw networkFailure();
    }

    const data = res.status === 204 ? null : await res.json().catch(() => null);
    if (res.status === 401) {
      // Token hết hạn -> refresh rồi gọi lại đúng yêu cầu này (retried = true để không lặp vô hạn).
      if (await handleUnauthorized(data?.code, retried)) return request(method, url, body, true);
      throw new Error('Chưa đăng nhập');
    }
    if (!res.ok) {
      const err = new Error(errorText(data, res.status));
      err.status = res.status;
      err.code = data?.code;
      err.details = data?.details;
      err.errorCode = data?.errorCode;   // mã E-XXXXXX của lỗi 500 (nhật ký lỗi – D22)
      throw err;
    }
    return data;
  }

  /**
   * Tải file từ server (GET) và lưu về máy.
   * Tại sao không dùng location.href = url? Vì nếu server trả LỖI (ví dụ 400 ngày sai, 403 không đủ quyền)
   * thì trình duyệt sẽ mở ra một trang JSON khó hiểu. Ở đây ta đọc lỗi và ném ra như Api.get,
   * để trang gọi hiện thông báo bằng Ui.toast.
   *
   * Ví dụ: await Api.download('/api/reports/revenue/export?from=2026-11-01&to=2026-11-30', 'so-doanh-thu.xlsx');
   *
   * @param url          đường dẫn API trả về file
   * @param fallbackName tên file dùng khi server không gửi tên (header Content-Disposition)
   */
  async function download(url, fallbackName, retried = false) {
    // Bước 1: Gọi API như bình thường, kèm header Authorization (access token).
    let res;
    try {
      res = await fetch(url, { headers: authHeaders(), credentials: 'same-origin' });
    } catch (networkError) {
      throw networkFailure();
    }
    if (res.status === 401) {
      const data401 = await res.json().catch(() => null);
      if (await handleUnauthorized(data401?.code, retried)) return download(url, fallbackName, true);
      throw new Error('Chưa đăng nhập');
    }
    // Bước 2: Lỗi -> đọc JSON lỗi và ném ra giống request().
    if (!res.ok) {
      const data = await res.json().catch(() => null);
      const err = new Error(errorText(data, res.status));
      err.status = res.status;
      err.code = data?.code;
      throw err;
    }
    // Bước 3: Lấy tên file từ header: attachment; filename="so-doanh-thu_2026-11-01_2026-11-30.xlsx"
    const cd = res.headers.get('Content-Disposition') || '';
    const match = /filename="?([^";]+)"?/.exec(cd);
    const name = match ? match[1] : fallbackName;
    // Bước 4: Đổi nội dung thành Blob, tạo link tạm có thuộc tính download rồi "bấm" vào để lưu file.
    const blob = await res.blob();
    const link = document.createElement('a');
    link.href = URL.createObjectURL(blob);
    link.download = name;
    document.body.appendChild(link);
    link.click();
    link.remove();
    // Bước 5: Giải phóng bộ nhớ của link tạm (để chậm một chút cho trình duyệt kịp bắt đầu tải).
    setTimeout(() => URL.revokeObjectURL(link.href), 10000);
  }

  /**
   * (21/12/2026 – D24) Tải một file (thường là ẢNH sản phẩm) về dạng Blob, có kèm token.
   * Blob = "cục dữ liệu nhị phân" trong bộ nhớ trình duyệt; URL.createObjectURL(blob) biến nó thành đường dẫn tạm
   * "blob:..." gắn được vào <img src>.
   *
   * Ví dụ: const b = await Api.blob('/api/products/12/image?v=1797865525459'); img.src = URL.createObjectURL(b);
   *
   * @throws Error có .status = 404 khi sản phẩm chưa có ảnh (trang gọi tự ẩn khung ảnh)
   */
  async function blob(url, retried = false) {
    let res;
    try {
      res = await fetch(url, { headers: authHeaders(), credentials: 'same-origin' });
    } catch (networkError) {
      throw networkFailure();
    }
    if (res.status === 401) {
      const data401 = await res.json().catch(() => null);
      if (await handleUnauthorized(data401?.code, retried)) return blob(url, true);
      throw new Error('Chưa đăng nhập');
    }
    if (!res.ok) {
      const data = await res.json().catch(() => null);
      const err = new Error(errorText(data, res.status));
      err.status = res.status;
      err.code = data?.code;
      throw err;
    }
    return res.blob();
  }

  /** Đăng xuất: xoá phiên phía server (refresh token + cookie), xoá token của tab, về trang đăng nhập. */
  async function logout() {
    try {
      await fetch('/api/auth/logout', { method: 'POST', credentials: 'same-origin' });
    } catch (networkError) {
      /* mất mạng vẫn xoá token phía trình duyệt */
    }
    setToken(null);
    clearDraft();
    location.href = '/login.html?logout';
  }

  const moneyFmt = new Intl.NumberFormat('vi-VN');
  const qtyFmt = new Intl.NumberFormat('vi-VN', { maximumFractionDigits: 2 });

  return {
    get: (url) => request('GET', url),
    post: (url, body) => request('POST', url, body ?? {}),
    put: (url, body) => request('PUT', url, body),
    patch: (url, body) => request('PATCH', url, body),
    del: (url) => request('DELETE', url),
    // (21/12/2026) Gửi file: Api.upload('/api/products/12/image', formData) – formData có trường "file".
    upload: (url, formData) => request('POST', url, formData),
    blob,
    download,
    logout,
    getToken,
    setToken,
    money: (n) => moneyFmt.format(Number(n ?? 0)) + ' đ',
    qty: (n) => qtyFmt.format(Number(n ?? 0)),
  };
})();
