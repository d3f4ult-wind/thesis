import type { Metadata } from "next";
import { Be_Vietnam_Pro } from "next/font/google";
import Script from "next/script";
import { ToastProvider } from "@/components/ui/toast";
import "./globals.css";

const beVietnamPro = Be_Vietnam_Pro({
  subsets: ["latin", "vietnamese"],
  weight: ["400", "500", "600", "700"],
  variable: "--font-be-vietnam-pro",
});

export const metadata: Metadata = {
  title: { default: "Quản lý kho hàng", template: "%s | Quản lý kho hàng" },
  description: "Hệ thống quản lý sản phẩm, kho và đơn hàng",
};

export default function RootLayout({ children }: { children: React.ReactNode }) {
  return (
    <html lang="vi" className={beVietnamPro.variable}>
      <body className="font-sans">
        <Script src="/env.js" strategy="beforeInteractive" />
        <ToastProvider>{children}</ToastProvider>
      </body>
    </html>
  );
}
