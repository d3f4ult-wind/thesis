"use client";

import { useState } from "react";
import { Pencil, Plus, Trash2 } from "lucide-react";
import { DetailCard } from "@/components/products/detail-card";
import { UnitDialog } from "@/components/products/unit-dialog";
import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import { ConfirmDialog } from "@/components/ui/confirm-dialog";
import { formatNumber } from "@/lib/utils";
import type { ProductDetail, ProductUnit } from "@/types/warehouse";

type OpenPanel = { type: "create" } | { type: "edit" | "delete"; unit: ProductUnit };

export interface UnitActions {
  create: (baseUnit: ProductUnit | undefined, name: string, conversionRate: number | null) => Promise<void>;
  update: (unit: ProductUnit, name: string, conversionRate: number | null) => Promise<void>;
  remove: (unit: ProductUnit) => Promise<void>;
}

interface UnitSectionProps {
  root: ProductDetail;
  actions: UnitActions;
}

export function UnitSection({ root, actions }: UnitSectionProps) {
  const [panel, setPanel] = useState<OpenPanel | null>(null);
  const baseUnit = root.units.find((unit) => !unit.parent_id);
  const units = baseUnit ? [baseUnit, ...root.units.filter((unit) => unit.parent_id)] : [];

  function closePanel() {
    setPanel(null);
  }

  function deleteDescription(unit: ProductUnit) {
    const isBase = !unit.parent_id;
    const extra = isBase && units.length > 1 ? ` ${units.length - 1} đơn vị quy đổi cũng sẽ bị xóa.` : "";
    return `Xóa đơn vị ${unit.name}?${extra} Sản phẩm đang dùng sẽ trở về chưa chọn đơn vị.`;
  }

  return (
    <DetailCard
      title="Đơn vị tính"
      action={
        <Button variant="outline" className="h-9 px-3" onClick={() => setPanel({ type: "create" })}>
          <Plus className="size-4" strokeWidth={1.75} aria-hidden />
          Thêm
        </Button>
      }
    >
      {units.length === 0 ? (
        <p className="px-4 py-6 text-sm text-zinc-600">
          Chưa có đơn vị tính. Thêm đơn vị gốc trước, sau đó thêm các đơn vị quy đổi như thùng, hộp.
        </p>
      ) : (
        <ul className="divide-y divide-zinc-200">
          {units.map((unit) => (
            <li key={unit.id} className="flex items-center gap-2 py-2 pl-4 pr-3 text-sm">
              <span className="min-w-0 flex-1 break-words font-medium">{unit.name}</span>
              {unit.conversion_rate === null ? (
                <Badge tone="warning">Đơn vị gốc</Badge>
              ) : (
                <span className="tabular-nums text-zinc-600">
                  = {formatNumber(unit.conversion_rate)} {baseUnit?.name}
                </span>
              )}
              <span className="flex shrink-0">
                <Button
                  variant="ghost"
                  size="icon"
                  title="Sửa"
                  aria-label={`Sửa đơn vị ${unit.name}`}
                  onClick={() => setPanel({ type: "edit", unit })}
                >
                  <Pencil className="size-4" strokeWidth={1.75} aria-hidden />
                </Button>
                <Button
                  variant="ghost"
                  size="icon"
                  title="Xóa"
                  aria-label={`Xóa đơn vị ${unit.name}`}
                  className="hover:bg-rose-50 hover:text-rose-700"
                  onClick={() => setPanel({ type: "delete", unit })}
                >
                  <Trash2 className="size-4" strokeWidth={1.75} aria-hidden />
                </Button>
              </span>
            </li>
          ))}
        </ul>
      )}

      {panel?.type === "create" && (
        <UnitDialog
          baseUnit={baseUnit}
          onSubmit={async (name, conversionRate) => {
            await actions.create(baseUnit, name, conversionRate);
            closePanel();
          }}
          onClose={closePanel}
        />
      )}
      {panel?.type === "edit" && (
        <UnitDialog
          unit={panel.unit}
          baseUnit={panel.unit.parent_id ? baseUnit : undefined}
          onSubmit={async (name, conversionRate) => {
            await actions.update(panel.unit, name, conversionRate);
            closePanel();
          }}
          onClose={closePanel}
        />
      )}
      {panel?.type === "delete" && (
        <ConfirmDialog
          title="Xóa đơn vị"
          description={deleteDescription(panel.unit)}
          confirmLabel="Xóa đơn vị"
          isDangerous
          onConfirm={async () => {
            await actions.remove(panel.unit);
            closePanel();
          }}
          onClose={closePanel}
        />
      )}
    </DetailCard>
  );
}
