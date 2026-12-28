"use client";

/** Hàng nút chuyển giữa các trang con của Kho. Nhân viên không thấy nút Kiểm kê. */
import Link from "next/link";
import { usePathname } from "next/navigation";
import { useShop } from "@/components/shops/shop-context";
import { cn } from "@/lib/utils";

const TABS = [
  { path: "", label: "Tồn kho" },
  { path: "/receipts", label: "Nhập hàng" },
  { path: "/adjust", label: "Kiểm kê", isManagerOnly: true },
  { path: "/ledger", label: "Sổ kho" },
  { path: "/suppliers", label: "Nhà phân phối" },
];

export function StockTabs() {
  const pathname = usePathname();
  const { shop, isManager } = useShop();
  return (
    <nav aria-label="Chức năng kho" className="flex gap-1 overflow-x-auto border-b border-zinc-200">
      {TABS.filter((tab) => isManager || !tab.isManagerOnly).map(({ path, label }) => {
        const href = `/shops/${shop.id}/stock${path}`;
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
