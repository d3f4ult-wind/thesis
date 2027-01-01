"use client";

import { useId, useState } from "react";
import { Plus, Search, X } from "lucide-react";
import { CustomerDialog } from "@/components/customers/customer-dialog";
import { useStockQuery } from "@/components/stock/use-stock-query";
import { Button } from "@/components/ui/button";
import { CONTROL_CLASS } from "@/components/ui/field";
import { Skeleton } from "@/components/ui/skeleton";
import { useToast } from "@/components/ui/toast";
import { searchCustomers } from "@/lib/customers";
import type { OrderCustomer } from "@/lib/sales";
import { useQuery } from "@/lib/use-query";
import { cn } from "@/lib/utils";

interface CustomerComboboxProps {
  shopId: string;
  value: OrderCustomer | null;
  disabled?: boolean;
  onChange: (customer: OrderCustomer | null) => void;
}

export function CustomerCombobox({ shopId, value, disabled = false, onChange }: CustomerComboboxProps) {
  const id = useId();
  const listId = `${id}-list`;
  const showToast = useToast();
  const query = useStockQuery();
  const [isOpen, setIsOpen] = useState(false);
  const [isCreating, setIsCreating] = useState(false);
  const [activeIndex, setActiveIndex] = useState(0);
  const { data, error, isLoading, reload } = useQuery(
    `customer-options:${shopId}:${isOpen}:${JSON.stringify(query.paging)}`,
    async (signal) => (isOpen ? searchCustomers(shopId, { filters: [], ...query.paging }, signal) : null),
  );
  const isPending = isLoading || query.text.trim() !== (query.paging.keyword ?? "");
  const customers = isPending || !data ? [] : data.items;

  function handleSelect(customer: OrderCustomer) {
    onChange({ id: customer.id, code: customer.code, name: customer.name });
    query.setText("");
    setIsOpen(false);
  }

  function handleKeyDown(event: React.KeyboardEvent) {
    if (event.nativeEvent.isComposing) return;
    if (event.key === "Enter") {
      event.preventDefault();
      if (isOpen && customers[activeIndex]) handleSelect(customers[activeIndex]);
    } else if (event.key === "Escape" && isOpen) {
      event.preventDefault();
      event.stopPropagation();
      setIsOpen(false);
    } else if (event.key === "ArrowDown" || event.key === "ArrowUp") {
      event.preventDefault();
      setIsOpen(true);
      if (!isOpen || customers.length === 0) return;
      const step = event.key === "ArrowDown" ? 1 : -1;
      setActiveIndex((activeIndex + step + customers.length) % customers.length);
    }
  }

  return (
    <div className="space-y-1.5">
      <label htmlFor={value ? undefined : id} className="block text-sm font-medium text-zinc-900">
        Khách hàng
      </label>
      <div className="flex gap-2">
        {value ? (
          <div className={cn(CONTROL_CLASS, "flex min-w-0 flex-1 items-center gap-2 pr-1")}>
            <span className="truncate font-medium">{value.name}</span>
            <span className="shrink-0 font-mono text-xs tabular-nums text-zinc-600">{value.code}</span>
            {!disabled && (
              <Button
                variant="ghost"
                size="icon"
                title="Bỏ chọn khách hàng"
                aria-label={`Bỏ chọn khách hàng ${value.name}`}
                className="ml-auto size-8"
                onClick={() => onChange(null)}
              >
                <X className="size-4" strokeWidth={1.75} aria-hidden />
              </Button>
            )}
          </div>
        ) : (
          <div
            className="relative min-w-0 flex-1"
            onBlur={(event) => {
              if (!event.currentTarget.contains(event.relatedTarget)) setIsOpen(false);
            }}
          >
            <Search
              className="pointer-events-none absolute left-3 top-1/2 size-4 -translate-y-1/2 text-zinc-400"
              strokeWidth={1.75}
              aria-hidden
            />
            <input
              id={id}
              type="text"
              role="combobox"
              autoComplete="off"
              aria-autocomplete="list"
              aria-expanded={isOpen}
              aria-controls={isOpen ? listId : undefined}
              aria-activedescendant={isOpen && customers[activeIndex] ? `${listId}-${activeIndex}` : undefined}
              placeholder={disabled ? "Không có khách hàng" : "Tìm tên hoặc mã khách"}
              disabled={disabled}
              value={query.text}
              onFocus={() => setIsOpen(true)}
              onClick={() => setIsOpen(true)}
              onChange={(event) => {
                query.setText(event.target.value);
                setActiveIndex(0);
                setIsOpen(true);
              }}
              onKeyDown={handleKeyDown}
              className={cn(CONTROL_CLASS, "w-full pl-9")}
            />
            {isOpen && (
              <div className="absolute inset-x-0 top-full z-20 mt-1 max-h-60 overflow-y-auto rounded-lg border border-zinc-200 bg-white shadow-md">
                {error ? (
                  <div role="alert" className="space-y-3 p-3 text-sm text-rose-700">
                    <p>{error}</p>
                    <Button variant="outline" onClick={reload}>
                      Thử lại
                    </Button>
                  </div>
                ) : isPending || !data ? (
                  <div role="status" aria-label="Đang tìm khách hàng" className="space-y-2 p-3">
                    {Array.from({ length: 3 }, (_, index) => (
                      <Skeleton key={index} className="h-8" />
                    ))}
                  </div>
                ) : customers.length === 0 ? (
                  <p role="status" className="p-3 text-sm text-zinc-600">
                    {query.paging.keyword ? "Không có khách hàng phù hợp." : "Cửa hàng chưa có khách hàng nào."}
                  </p>
                ) : (
                  <>
                    <ul id={listId} role="listbox" aria-label="Khách hàng" className="divide-y divide-zinc-200">
                      {customers.map((customer, index) => (
                        <li
                          key={customer.id}
                          id={`${listId}-${index}`}
                          ref={
                            index === activeIndex ? (element) => element?.scrollIntoView({ block: "nearest" }) : undefined
                          }
                          role="option"
                          aria-selected={index === activeIndex}
                          onMouseDown={(event) => event.preventDefault()}
                          onClick={() => handleSelect(customer)}
                          className={cn(
                            "flex cursor-pointer items-center justify-between gap-3 px-3 py-2 text-sm",
                            index === activeIndex ? "bg-yellow-50" : "hover:bg-zinc-50",
                          )}
                        >
                          <span className="min-w-0">
                            <span className="block break-words font-medium">{customer.name}</span>
                            <span className="font-mono text-xs tabular-nums text-zinc-600">{customer.code}</span>
                          </span>
                          <span className="shrink-0 text-xs tabular-nums text-zinc-600">{customer.phone}</span>
                        </li>
                      ))}
                    </ul>
                    {data.total_items > customers.length && (
                      <p className="border-t border-zinc-200 px-3 py-2 text-sm text-zinc-600">
                        Còn {data.total_items - customers.length} khách hàng khác, gõ thêm để thu hẹp.
                      </p>
                    )}
                  </>
                )}
              </div>
            )}
          </div>
        )}
        {!disabled && (
          <Button
            variant="outline"
            size="icon"
            title="Thêm nhanh khách hàng"
            aria-label="Thêm nhanh khách hàng"
            className="size-10"
            onClick={() => setIsCreating(true)}
          >
            <Plus className="size-4 text-amber-700" strokeWidth={1.75} aria-hidden />
          </Button>
        )}
      </div>
      {isCreating && (
        <div onKeyDown={(event) => event.stopPropagation()}>
          <CustomerDialog
            shopId={shopId}
            initialName={query.text.trim()}
            onSaved={(customer) => {
              showToast(`Đã thêm khách hàng ${customer.name}.`);
              handleSelect(customer);
              setIsCreating(false);
            }}
            onClose={() => setIsCreating(false)}
          />
        </div>
      )}
    </div>
  );
}
