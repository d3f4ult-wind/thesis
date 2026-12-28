/** Khung trắng có tiêu đề, dùng cho từng mục của trang sản phẩm. */
import { useId } from "react";

interface DetailCardProps {
  title: string;
  action?: React.ReactNode;
  children: React.ReactNode;
}

export function DetailCard({ title, action, children }: DetailCardProps) {
  const titleId = useId();
  return (
    <section
      aria-labelledby={titleId}
      className="overflow-hidden rounded-xl border border-zinc-200 bg-white shadow-xs"
    >
      <div className="flex min-h-14 items-center justify-between gap-3 border-b border-zinc-200 px-4 py-2">
        <div className="min-w-0">
          <h2 id={titleId} className="font-semibold">
            {title}
          </h2>
        </div>
        {action}
      </div>
      {children}
    </section>
  );
}
