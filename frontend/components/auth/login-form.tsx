"use client";

/** Trang đăng nhập. Hình nền vẽ bằng CSS, không tải ảnh từ trang web khác. */
import { useEffect, useState } from "react";
import { useRouter } from "next/navigation";
import { Warehouse } from "lucide-react";
import { useSession } from "@/components/auth/use-session";
import { Button } from "@/components/ui/button";
import { TextField } from "@/components/ui/field";
import { useToast } from "@/components/ui/toast";
import { errorMessage } from "@/lib/api";
import { login, restoreSession } from "@/lib/auth";

export function LoginForm() {
  const showToast = useToast();
  const router = useRouter();
  const { status } = useSession();
  const [phone, setPhone] = useState("");
  const [password, setPassword] = useState("");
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
    if (errors.phone || errors.password) return;

    setIsSubmitting(true);
    try {
      await login({ phone: phone.trim(), password });
    } catch (cause) {
      showToast(errorMessage(cause), "error");
      setIsSubmitting(false);
    }
  }

  return (
    <main className="flex min-h-dvh items-center justify-center bg-tiles p-4">
      <div className="w-full max-w-sm rounded-xl border border-zinc-200 bg-white p-6 shadow-md sm:p-8">
        <div className="mb-6 flex items-center gap-3">
          <span className="flex size-11 items-center justify-center rounded-lg bg-yellow-400 text-zinc-900">
            <Warehouse className="size-6" strokeWidth={1.75} aria-hidden />
          </span>
          <div>
            <h1 className="text-xl font-semibold">Đăng nhập</h1>
            <p className="text-sm text-zinc-600">Quản lý bán hàng và kho</p>
          </div>
        </div>
        <form
          noValidate
          method="post"
          onSubmit={handleSubmit}
          className="space-y-5"
        >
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
          {/* Lúc "loading" là đang thử vào lại bằng thẻ dài ngày. Khoá nút tới khi trang sẵn sàng, để máy chậm bấm sớm
              không làm trang tải lại và mất chữ vừa gõ */}
          <Button type="submit" loading={isSubmitting || status === "loading"} className="w-full">
            Đăng nhập
          </Button>
        </form>
      </div>
    </main>
  );
}
