import type { NextConfig } from "next";

/** Các header bảo vệ gắn vào mọi trả lời. Riêng Content-Security-Policy của trang web nằm ở proxy.ts vì mỗi lần một khác. */
const SECURITY_HEADERS = [
  // Trình duyệt không được tự đoán loại file: file ghi là ảnh thì chỉ coi là ảnh
  { key: "X-Content-Type-Options", value: "nosniff" },
  // Trình duyệt cũ không hiểu frame-ancestors thì vẫn hiểu dòng này
  { key: "X-Frame-Options", value: "DENY" },
  // Bấm sang trang khác thì không gửi kèm địa chỉ trang đang xem, vì địa chỉ có mã cửa hàng và mã đơn
  { key: "Referrer-Policy", value: "same-origin" },
  { key: "Permissions-Policy", value: "camera=(), microphone=(), geolocation=()" },
];

const nextConfig: NextConfig = {
  // Gom đủ file cần chạy vào .next/standalone, nên image Docker không phải chép cả node_modules
  output: "standalone",
  // Không khoe "X-Powered-By: Next.js"
  poweredByHeader: false,
  async headers() {
    return [
      { source: "/:path*", headers: SECURITY_HEADERS },
      // Ảnh do người dùng tải lên: mở thẳng địa chỉ ảnh cũng không chạy được mã nào trong đó
      { source: "/files/:path*", headers: [{ key: "Content-Security-Policy", value: "default-src 'none'; sandbox" }] },
    ];
  },
  turbopack: {
    rules: {
      "*.css": {
        loaders: ["@tailwindcss/turbopack"],
        as: "*.css",
      },
    },
  },
};

export default nextConfig;
