"use client";

/** Chọn thuộc tính cho một sản phẩm, mỗi hàng một cặp: "Chiều dài" là "60 cm". Mỗi thuộc tính chỉ chọn một giá trị. */
import { Plus, X } from "lucide-react";
import type { AttributeRow } from "@/components/products/product-form";
import { Button } from "@/components/ui/button";
import { CONTROL_CLASS } from "@/components/ui/field";
import { cn } from "@/lib/utils";
import type { ProductAttribute } from "@/types/warehouse";

interface AttributeRowsProps {
  attributes: ProductAttribute[];
  rows: AttributeRow[];
  error?: string;
  onChange: (rows: AttributeRow[]) => void;
}

export function AttributeRows({ attributes, rows, error, onChange }: AttributeRowsProps) {
  const unused = attributes.filter((attribute) => !rows.some((row) => row.attributeId === attribute.id));

  function handleAdd() {
    onChange([...rows, { attributeId: unused.length === 1 ? unused[0].id : "", valueId: "" }]);
  }

  function handleUpdate(index: number, next: AttributeRow) {
    onChange(rows.map((row, position) => (position === index ? next : row)));
  }

  return (
    <fieldset className="space-y-2">
      <legend className="sr-only">Thuộc tính</legend>
      <div className="flex items-center justify-between">
        <span aria-hidden className="text-sm font-medium">
          Thuộc tính
        </span>
        <Button
          variant="outline"
          size="icon"
          title="Thêm thuộc tính"
          aria-label="Thêm hàng thuộc tính"
          disabled={rows.length >= attributes.length}
          onClick={handleAdd}
        >
          <Plus className="size-4" strokeWidth={1.75} aria-hidden />
        </Button>
      </div>
      {rows.map((row, index) => {
        const selected = attributes.find((attribute) => attribute.id === row.attributeId);
        const options = attributes.filter((attribute) => attribute === selected || unused.includes(attribute));
        return (
          <div key={index} className="grid grid-cols-[minmax(0,1fr)_minmax(0,1fr)_auto] items-center gap-2">
            <select
              aria-label={`Thuộc tính ${index + 1}`}
              value={row.attributeId}
              onChange={(event) => handleUpdate(index, { attributeId: event.target.value, valueId: "" })}
              className={cn(CONTROL_CLASS, error && !row.attributeId && "border-rose-400")}
            >
              <option value="">Chọn thuộc tính</option>
              {options.map((attribute) => (
                <option key={attribute.id} value={attribute.id}>
                  {attribute.name}
                </option>
              ))}
            </select>
            <select
              aria-label={`Giá trị ${index + 1}`}
              value={row.valueId}
              disabled={!selected}
              onChange={(event) => handleUpdate(index, { ...row, valueId: event.target.value })}
              className={cn(CONTROL_CLASS, error && !row.valueId && "border-rose-400")}
            >
              <option value="">Chọn giá trị</option>
              {selected?.values.map((value) => (
                <option key={value.id} value={value.id}>
                  {value.value}
                </option>
              ))}
            </select>
            <Button
              variant="ghost"
              size="icon"
              title="Bỏ hàng này"
              aria-label={`Bỏ thuộc tính ${selected?.name ?? index + 1}`}
              onClick={() => onChange(rows.filter((_, position) => position !== index))}
            >
              <X className="size-4" strokeWidth={1.75} aria-hidden />
            </Button>
          </div>
        );
      })}
      {error && (
        <p role="alert" className="text-sm text-rose-700">
          {error}
        </p>
      )}
    </fieldset>
  );
}
