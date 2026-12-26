"use client";

import Link from "next/link";
import { usePathname } from "next/navigation";
import { cn } from "@/lib/utils";

const TABS = [
  { path: "", label: "Tồn kho" },
  { path: "/import", label: "Nhập kho" },
  { path: "/export", label: "Xuất kho" },
  { path: "/adjust", label: "Điều chỉnh kho" },
];

export function StockTabs({ shopId }: { shopId: string }) {
  const pathname = usePathname();
  return (
    <nav aria-label="Chức năng kho" className="flex gap-1 overflow-x-auto border-b border-zinc-200">
      {TABS.map(({ path, label }) => {
        const href = `/shops/${shopId}/stock${path}`;
        const isActive = pathname === href;
        return (
          <Link
            key={href}
            href={href}
            aria-current={isActive ? "page" : undefined}
            className={cn(
              "whitespace-nowrap border-b-2 px-3 py-2 text-sm focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-inset focus-visible:ring-yellow-500",
              isActive
                ? "border-yellow-500 font-medium text-yellow-800"
                : "border-transparent text-zinc-600 hover:text-zinc-900",
            )}
          >
            {label}
          </Link>
        );
      })}
    </nav>
  );
}
