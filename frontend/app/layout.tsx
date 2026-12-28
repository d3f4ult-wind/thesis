import type { Metadata } from "next";
import localFont from "next/font/local";
import { connection } from "next/server";
import { ToastProvider } from "@/components/ui/toast";
import "./globals.css";

// Phông Be Vietnam Pro nằm sẵn trong app/fonts (giấy phép OFL.txt), không tải từ Google lúc build.
// Nhờ vậy build Docker không cần vào được fonts.googleapis.com, và máy người dùng cũng không gọi ra Google.
const beVietnamPro = localFont({
  src: [
    { path: "./fonts/BeVietnamPro-Regular.woff2", weight: "400", style: "normal" },
    { path: "./fonts/BeVietnamPro-Medium.woff2", weight: "500", style: "normal" },
    { path: "./fonts/BeVietnamPro-SemiBold.woff2", weight: "600", style: "normal" },
    { path: "./fonts/BeVietnamPro-Bold.woff2", weight: "700", style: "normal" },
  ],
  variable: "--font-be-vietnam-pro",
});

export const metadata: Metadata = {
  title: { default: "Quản lý bán hàng", template: "%s | Quản lý bán hàng" },
  description: "Bán hàng, thu nợ, nhập hàng, kho và doanh thu của cửa hàng",
};

export default async function RootLayout({ children }: { children: React.ReactNode }) {
  // Chờ có người mở trang mới dựng trang. Dựng sẵn lúc build thì chưa có mã nonce của proxy.ts, script sẽ bị chặn hết
  await connection();
  return (
    <html lang="vi" className={beVietnamPro.variable}>
      <body className="font-sans">
        <ToastProvider>{children}</ToastProvider>
      </body>
    </html>
  );
}
