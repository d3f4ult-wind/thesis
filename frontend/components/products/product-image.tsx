/** Ảnh nhỏ của sản phẩm, chưa có ảnh thì hiện hình hộp. Đường dẫn /files/... do app/files/[...path]/route.ts trả lời. */
import Image from "next/image";
import { Package } from "lucide-react";
import { cn } from "@/lib/utils";

export function ProductImage({ imageUrl, className }: { imageUrl: string | null; className?: string }) {
  return (
    <span
      className={cn(
        "relative flex shrink-0 items-center justify-center overflow-hidden rounded-lg border border-zinc-200 bg-zinc-50 text-zinc-400",
        className,
      )}
    >
      {imageUrl ? (
        <Image src={`/files/${imageUrl}`} alt="" fill unoptimized className="object-cover" />
      ) : (
        <Package className="size-4" strokeWidth={1.75} aria-hidden />
      )}
    </span>
  );
}
