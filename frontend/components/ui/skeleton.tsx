/** Khối xám nhấp nháy giữ chỗ lúc đang tải, để trang không giật khi dữ liệu về. */
import { cn } from "@/lib/utils";

export function Skeleton({ className }: { className?: string }) {
  return <div aria-hidden className={cn("animate-pulse rounded-md bg-zinc-100 motion-reduce:animate-none", className)} />;
}
