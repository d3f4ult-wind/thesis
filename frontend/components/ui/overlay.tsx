"use client";

/**
 * CỬA SỔ NỔI: hộp ở giữa, tấm trượt bên phải, bên trái hoặc gần kín màn hình.
 *
 * Dùng thẻ <dialog> có sẵn của trình duyệt. showModal() lo sẵn hai việc: làm mờ và khoá phần phía sau, và giữ phím Tab
 * không chạy ra ngoài cửa sổ. isBusy = true (đang lưu) thì phím Esc và bấm ra ngoài đều không đóng, tránh đóng nhầm giữa chừng.
 */
import { useEffect, useId, useRef } from "react";
import { X } from "lucide-react";
import { Button } from "@/components/ui/button";
import { cn } from "@/lib/utils";

const PLACEMENTS = {
  dialog: "m-auto max-h-[calc(100dvh-2rem)] w-[calc(100%-2rem)] max-w-md rounded-xl border",
  right: "ml-auto h-dvh max-h-none w-full max-w-md border-l",
  wide: "ml-auto h-dvh max-h-none w-full max-w-3xl border-l",
  full: "m-auto h-[calc(100dvh-2rem)] max-h-none w-[calc(100%-2rem)] max-w-none rounded-xl border",
  left: "mr-auto h-dvh max-h-none w-72 max-w-[85vw] border-r",
} as const;

interface OverlayProps {
  title: string;
  placement?: keyof typeof PLACEMENTS;
  isBusy?: boolean;
  onClose: () => void;
  children: React.ReactNode;
}

export function Overlay({ title, placement = "dialog", isBusy = false, onClose, children }: OverlayProps) {
  const ref = useRef<HTMLDialogElement>(null);
  const titleId = useId();

  useEffect(() => {
    const dialog = ref.current;
    dialog?.showModal();
    dialog?.querySelector<HTMLElement>("[data-autofocus]")?.focus();
    return () => dialog?.close();
  }, []);

  return (
    <dialog
      ref={ref}
      aria-labelledby={titleId}
      onCancel={(event) => {
        event.preventDefault();
        if (!isBusy) onClose();
      }}
      onKeyDown={(event) => {
        if (event.key !== "Escape") return;
        event.preventDefault();
        if (!isBusy) onClose();
      }}
      onMouseDown={(event) => {
        if (event.target === event.currentTarget && !isBusy) onClose();
      }}
      className={cn(
        "overflow-hidden border-zinc-200 bg-white p-0 text-zinc-900 backdrop:bg-zinc-900/40",
        PLACEMENTS[placement],
      )}
    >
      <div className="flex h-full max-h-[inherit] flex-col">
        <div className="flex shrink-0 items-center justify-between gap-3 border-b border-zinc-200 py-3 pl-5 pr-3">
          <h2 id={titleId} className="text-base font-semibold">
            {title}
          </h2>
          <Button variant="ghost" size="icon" aria-label="Đóng" disabled={isBusy} onClick={onClose}>
            <X className="size-4" strokeWidth={1.75} aria-hidden />
          </Button>
        </div>
        {children}
      </div>
    </dialog>
  );
}

export function OverlayBody({ children }: { children: React.ReactNode }) {
  return <div className="min-h-0 flex-1 space-y-5 overflow-y-auto p-5">{children}</div>;
}

export function OverlayFooter({ children }: { children: React.ReactNode }) {
  return <div className="flex shrink-0 justify-end gap-2 border-t border-zinc-200 px-5 py-3">{children}</div>;
}
