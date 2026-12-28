"use client";

/**
 * ẢNH SẢN PHẨM BẤM ĐƯỢC: bấm vào ảnh nhỏ thì mở ảnh lớn gần kín màn hình.
 *
 * Khách hỏi mẫu mã thì người bán xoay màn hình cho xem luôn, chưa cần vào kho lấy từng món ra (góp ý của chủ cửa hàng).
 * Món chưa có ảnh thì chỉ hiện hình hộp, không bấm được.
 */
import { useState } from "react";
import Image from "next/image";
import { ProductImage } from "@/components/products/product-image";
import { Overlay } from "@/components/ui/overlay";

interface ProductPhotoProps {
  name: string;
  imageUrl: string | null;
  className?: string;
}

export function ProductPhoto({ name, imageUrl, className }: ProductPhotoProps) {
  const [isOpen, setIsOpen] = useState(false);
  if (!imageUrl) return <ProductImage imageUrl={null} className={className} />;

  return (
    <>
      <button
        type="button"
        aria-label={`Xem ảnh ${name}`}
        onClick={() => setIsOpen(true)}
        className="shrink-0 cursor-zoom-in rounded-lg focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-yellow-500"
      >
        <ProductImage imageUrl={imageUrl} className={className} />
      </button>
      {isOpen && (
        <Overlay title={name} placement="full" onClose={() => setIsOpen(false)}>
          {/* object-contain: thấy trọn món hàng. Ảnh nhỏ thì dùng object-cover nên bị cắt bớt hai cạnh */}
          <div className="relative min-h-0 flex-1 bg-zinc-50">
            <Image src={`/files/${imageUrl}`} alt={name} fill unoptimized className="object-contain" />
          </div>
        </Overlay>
      )}
    </>
  );
}
