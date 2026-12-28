import type { Metadata } from "next";
import { LoginForm } from "@/components/auth/login-form";

export const metadata: Metadata = { title: "Đăng nhập" };

/** Trang đăng nhập. */
export default function LoginPage() {
  return <LoginForm />;
}
