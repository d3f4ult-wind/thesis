"use client";

/**
 * THÔNG BÁO TRƯỢT VÀO ở góc dưới bên phải rồi tự biến mất sau hơn 5 giây. Gọi bằng: const showToast = useToast().
 *
 * Dùng thuộc tính popover của trình duyệt vì cửa sổ <dialog> luôn nằm trên cùng, thông báo thường sẽ bị che mất.
 */
import { createContext, useCallback, useContext, useState } from "react";
import { CircleAlert, CircleCheck } from "lucide-react";
import { cn } from "@/lib/utils";

interface Toast {
  id: number;
  tone: "success" | "error";
  message: string;
}

type ShowToast = (message: string, tone?: Toast["tone"]) => void;

const ToastContext = createContext<ShowToast>(() => {});

let nextId = 0;

export function useToast() {
  return useContext(ToastContext);
}

function openPopover(element: HTMLDivElement | null) {
  if (element && !element.matches(":popover-open")) element.showPopover();
}

export function ToastProvider({ children }: { children: React.ReactNode }) {
  const [toast, setToast] = useState<Toast | null>(null);

  const show = useCallback<ShowToast>((message, tone = "success") => {
    setToast({ id: ++nextId, tone, message });
  }, []);

  return (
    <ToastContext value={show}>
      {children}
      {toast && (
        <div
          key={toast.id}
          ref={openPopover}
          popover="manual"
          className="pointer-events-none fixed inset-x-0 bottom-16 top-auto m-0 w-full max-w-none overflow-hidden border-0 bg-transparent p-4"
        >
          <div
            role={toast.tone === "error" ? "alert" : "status"}
            onAnimationEnd={() => setToast((current) => (current?.id === toast.id ? null : current))}
            className={cn(
              "animate-toast ml-auto flex w-fit max-w-sm items-start gap-2.5 rounded-xl border p-3 text-sm shadow-md",
              toast.tone === "error"
                ? "border-rose-200 bg-rose-50 text-rose-700"
                : "border-zinc-200 bg-white text-zinc-900",
            )}
          >
            {toast.tone === "success" ? (
              <CircleCheck className="mt-0.5 size-4 shrink-0 text-emerald-700" strokeWidth={1.75} aria-hidden />
            ) : (
              <CircleAlert className="mt-0.5 size-4 shrink-0" strokeWidth={1.75} aria-hidden />
            )}
            <p className="min-w-0 flex-1 break-words">{toast.message}</p>
          </div>
        </div>
      )}
    </ToastContext>
  );
}
