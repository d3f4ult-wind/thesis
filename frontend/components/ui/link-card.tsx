/** Thẻ to bấm được, có hình, tiêu đề và mô tả. Dùng ở trang Cài đặt và trang chọn cửa hàng. */
import Link from "next/link";
import { ChevronRight, type LucideIcon } from "lucide-react";

export const CARD_LINK_CLASS =
  "flex w-full items-center gap-4 rounded-xl border border-zinc-200 bg-white p-4 text-left shadow-xs hover:border-yellow-500 hover:bg-yellow-50 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-yellow-500";

interface CardContentProps {
  icon: LucideIcon;
  title: string;
  description?: string;
}

export function CardContent({ icon: Icon, title, description }: CardContentProps) {
  return (
    <>
      <span className="flex size-11 shrink-0 items-center justify-center rounded-lg bg-yellow-100 text-amber-700">
        <Icon className="size-5" strokeWidth={1.75} aria-hidden />
      </span>
      <span className="min-w-0 flex-1">
        <span className="block break-words font-semibold">{title}</span>
        {description && <span className="block text-sm text-zinc-600">{description}</span>}
      </span>
      <ChevronRight className="size-4 shrink-0 text-zinc-400" strokeWidth={1.75} aria-hidden />
    </>
  );
}

export function LinkCard({ href, ...content }: CardContentProps & { href: string }) {
  return (
    <Link href={href} className={CARD_LINK_CLASS}>
      <CardContent {...content} />
    </Link>
  );
}
