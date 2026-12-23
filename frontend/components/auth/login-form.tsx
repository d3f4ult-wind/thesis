"use client";

import { useEffect, useState } from "react";
import Image from "next/image";
import { useRouter } from "next/navigation";
import { Warehouse } from "lucide-react";
import { useSession } from "@/components/auth/use-session";
import { Button } from "@/components/ui/button";
import { FormError, TextField } from "@/components/ui/field";
import { errorMessage } from "@/lib/api";
import { login, restoreSession } from "@/lib/auth";

const BACKGROUND_URL =
  "https://media-cdn-v2.laodong.vn/storage/newsportal/2022/4/6/1031467/Bach-Khoa.jpg";

export function LoginForm() {
  const router = useRouter();
  const session = useSession();
  const { status } = session;
  const notice = session.status === "anonymous" ? session.notice : undefined;
  const [phone, setPhone] = useState("");
  const [password, setPassword] = useState("");
  const [error, setError] = useState<string | null>(null);
  const [fieldErrors, setFieldErrors] = useState<{ phone?: string; password?: string }>({});
  const [isSubmitting, setIsSubmitting] = useState(false);

  useEffect(() => {
    if (status === "loading") void restoreSession();
    if (status === "authenticated") router.replace("/");
  }, [status, router]);

  async function handleSubmit(event: React.FormEvent) {
    event.preventDefault();
    const errors = {
      phone: phone.trim() ? undefined : "Vui lòng nhập số điện thoại.",
      password: password.trim() ? undefined : "Vui lòng nhập mật khẩu.",
    };
    setFieldErrors(errors);
    setError("");
    if (errors.phone || errors.password) return;

    setIsSubmitting(true);
    try {
      await login({ phone: phone.trim(), password });
    } catch (cause) {
      setError(errorMessage(cause));
      setIsSubmitting(false);
    }
  }

  return (
    <main className="relative isolate flex min-h-dvh items-center justify-center p-4">
      <Image src={BACKGROUND_URL} alt="" fill unoptimized preload className="-z-20 object-cover" />
      <div className="absolute inset-0 -z-10 bg-zinc-900/45" aria-hidden />
      <div className="w-full max-w-sm rounded-xl border border-zinc-200 bg-white p-6 shadow-md sm:p-8">
        <div className="mb-6 flex items-center gap-3">
          <span className="flex size-11 items-center justify-center rounded-lg bg-yellow-400 text-zinc-900">
            <Warehouse className="size-6" strokeWidth={1.75} aria-hidden />
          </span>
          <div>
            <h1 className="text-xl font-semibold">Đăng nhập</h1>
            <p className="text-sm text-zinc-600">Hệ thống quản lý kho hàng</p>
          </div>
        </div>
        <form
          noValidate
          method="post"
          onSubmit={handleSubmit}
          className="space-y-5"
        >
          <FormError message={error ?? notice ?? ""} />
          <TextField
            label="Số điện thoại"
            name="phone"
            type="tel"
            autoComplete="username"
            value={phone}
            error={fieldErrors.phone}
            onChange={(event) => setPhone(event.target.value)}
            className="tabular-nums"
          />
          <TextField
            label="Mật khẩu"
            name="password"
            type="password"
            autoComplete="current-password"
            value={password}
            error={fieldErrors.password}
            onChange={(event) => setPassword(event.target.value)}
          />
          <Button type="submit" loading={isSubmitting} className="w-full">
            Đăng nhập
          </Button>
        </form>
      </div>
    </main>
  );
}
