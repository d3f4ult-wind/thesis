/**
 * CHẶN MÃ LẠ (Content Security Policy, viết tắt CSP). File này chạy trước mỗi lần trả về một trang.
 *
 * Để làm gì: giả sử có kẻ chèn được một đoạn <script> vào tên sản phẩm hay ghi chú đơn hàng. React đã tự vô hiệu hoá chữ đó,
 * CSP là lớp chặn thứ hai: trình duyệt chỉ chạy script có "nonce" đúng, là một mã ngẫu nhiên đổi mới ở mỗi lần tải trang.
 * Kẻ chèn không đoán được mã nên script của hắn không chạy, cũng không gửi trộm được dữ liệu ra trang khác (connect-src).
 *
 * Next.js tự đọc nonce trong header này rồi gắn vào các script của nó, không phải làm gì thêm.
 */
import { NextResponse, type NextRequest } from "next/server";

const API_URL = process.env.NEXT_PUBLIC_API_URL ?? "http://localhost:3000";
const IS_DEV = process.env.NODE_ENV === "development";

function createPolicy(nonce: string): string {
  return [
    "default-src 'self'",
    // Lúc lập trình thì React cần eval để báo lỗi cho rõ, bản chạy thật không cho
    `script-src 'self' 'nonce-${nonce}' 'strict-dynamic'${IS_DEV ? " 'unsafe-eval'" : ""}`,
    // CSS viết thẳng trong thẻ (độ rộng cột biểu đồ, khổ giấy in) không gắn nonce được nên phải cho phép.
    // CSS không chạy được lệnh, rủi ro thấp hơn script nhiều
    "style-src 'self' 'unsafe-inline'",
    // Chỉ được gọi tới chính trang này và máy chủ API
    `connect-src 'self' ${API_URL}${IS_DEV ? " ws:" : ""}`,
    // blob: và data: để xem trước ảnh vừa chọn
    "img-src 'self' blob: data:",
    "font-src 'self'",
    "object-src 'none'",
    "base-uri 'self'",
    "form-action 'self'",
    // Không cho trang khác nhúng app vào khung rồi lừa bấm nút (clickjacking)
    "frame-ancestors 'none'",
  ].join("; ");
}

export function proxy(request: NextRequest) {
  const policy = createPolicy(Buffer.from(crypto.randomUUID()).toString("base64"));
  const headers = new Headers(request.headers);
  headers.set("Content-Security-Policy", policy);
  const response = NextResponse.next({ request: { headers } });
  response.headers.set("Content-Security-Policy", policy);
  return response;
}

/** Chỉ chạy cho trang web. Bỏ qua ảnh sản phẩm, file JS, CSS, và các lần Next.js tải trước trang. */
export const config = {
  matcher: [
    {
      source: "/((?!files|_next/static|_next/image|favicon.ico).*)",
      missing: [
        { type: "header", key: "next-router-prefetch" },
        { type: "header", key: "purpose", value: "prefetch" },
      ],
    },
  ],
};
