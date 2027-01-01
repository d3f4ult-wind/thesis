"use client";

import { useState } from "react";
import Link from "next/link";
import { ArrowLeft, CircleAlert, Pencil, Scale } from "lucide-react";
import { AdjustDebtDialog } from "@/components/customers/adjust-debt-dialog";
import { CustomerDialog } from "@/components/customers/customer-dialog";
import { MoneySlipsPanel } from "@/components/customers/money-slips-panel";
import { OrdersView } from "@/components/sales/orders-view";
import { useShop } from "@/components/shops/shop-context";
import { Button } from "@/components/ui/button";
import { Skeleton } from "@/components/ui/skeleton";
import { StateMessage } from "@/components/ui/state-message";
import { useToast } from "@/components/ui/toast";
import { getCustomer } from "@/lib/customers";
import { useQuery } from "@/lib/use-query";
import { cn, formatNumber } from "@/lib/utils";

const TABS = [
  { value: "orders", label: "Đơn hàng" },
  { value: "money", label: "Phiếu tiền" },
] as const;

export function CustomerDetailView({ customerId }: { customerId: string }) {
  const { shop } = useShop();
  const showToast = useToast();
  const [tab, setTab] = useState<(typeof TABS)[number]["value"]>("orders");
  const [dialog, setDialog] = useState<"edit" | "adjust" | null>(null);
  const [version, setVersion] = useState(0);
  const { data, error, reload } = useQuery(`customer:${shop.id}:${customerId}`, (signal) =>
    getCustomer(shop.id, customerId, signal),
  );

  if (error) {
    return (
      <StateMessage
        icon={CircleAlert}
        title="Không tải được khách hàng"
        description={error}
        action={<Button onClick={reload}>Thử lại</Button>}
      />
    );
  }
  if (!data) {
    return (
      <div role="status" aria-label="Đang tải khách hàng" className="space-y-4">
        <Skeleton className="h-12 w-72" />
        <Skeleton className="h-20" />
        <Skeleton className="h-96" />
      </div>
    );
  }

  const { customer } = data;
  const metrics = [
    { label: "Doanh thu", value: data.revenue },
    { label: "Công nợ", value: data.debt },
    { label: "Đơn hàng", value: data.order_count },
  ];

  return (
    <div className="flex h-full flex-col gap-4">
      <div className="flex shrink-0 flex-wrap items-center gap-3">
        <Link
          href={`/shops/${shop.id}/customers`}
          aria-label="Về danh sách khách hàng"
          title="Về danh sách khách hàng"
          className="inline-flex size-9 items-center justify-center rounded-lg text-zinc-600 hover:bg-zinc-100 hover:text-zinc-900 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-yellow-500"
        >
          <ArrowLeft className="size-4" strokeWidth={1.75} aria-hidden />
        </Link>
        <div className="min-w-0 flex-1">
          <h1 className="break-words text-xl font-semibold">{customer.name}</h1>
          <p className="text-sm tabular-nums text-zinc-600">
            <span className="font-mono text-xs">{customer.code}</span>
            {customer.phone && ` · ${customer.phone}`}
          </p>
        </div>
        <Button variant="outline" onClick={() => setDialog("edit")}>
          <Pencil className="size-4" strokeWidth={1.75} aria-hidden />
          Sửa
        </Button>
        <Button onClick={() => setDialog("adjust")}>
          <Scale className="size-4" strokeWidth={1.75} aria-hidden />
          Điều chỉnh công nợ
        </Button>
      </div>

      <dl className="grid shrink-0 gap-3 sm:grid-cols-3">
        {metrics.map(({ label, value }) => (
          <div key={label} className="rounded-xl border border-zinc-200 bg-white px-4 py-3 shadow-xs">
            <dt className="text-sm text-zinc-600">{label}</dt>
            <dd className="mt-1 break-words text-xl font-semibold tabular-nums">{formatNumber(value)}</dd>
          </div>
        ))}
      </dl>

      <div role="group" aria-label="Thông tin khách hàng" className="flex shrink-0 gap-1 border-b border-zinc-200">
        {TABS.map(({ value, label }) => (
          <button
            key={value}
            type="button"
            aria-pressed={tab === value}
            onClick={() => setTab(value)}
            className={cn(
              "whitespace-nowrap border-b-2 px-3 py-2 text-sm focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-inset focus-visible:ring-yellow-500",
              tab === value
                ? "border-yellow-500 font-medium text-yellow-800"
                : "border-transparent text-zinc-600 hover:text-zinc-900",
            )}
          >
            {label}
          </button>
        ))}
      </div>

      <div className="flex min-h-96 flex-1 flex-col">
        {tab === "orders" ? (
          <OrdersView customerId={customerId} onChanged={reload} />
        ) : (
          <MoneySlipsPanel customerId={customerId} version={version} onChanged={reload} />
        )}
      </div>

      {dialog === "edit" && (
        <CustomerDialog
          shopId={shop.id}
          customer={customer}
          onSaved={(saved) => {
            showToast(`Đã cập nhật khách hàng ${saved.name}.`);
            setDialog(null);
            reload();
          }}
          onClose={() => setDialog(null)}
        />
      )}
      {dialog === "adjust" && (
        <AdjustDebtDialog
          shopId={shop.id}
          customer={customer}
          currentDebt={data.debt}
          onSaved={() => {
            showToast("Đã điều chỉnh công nợ.");
            setDialog(null);
            setVersion((value) => value + 1);
            reload();
          }}
          onClose={() => setDialog(null)}
        />
      )}
    </div>
  );
}
