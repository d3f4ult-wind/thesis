"use client";

/** Bảng xem lại các dòng Excel. Ô nào sai thì viền đỏ kèm câu lỗi ngay dưới ô, sửa thẳng trên bảng. */
import { Trash2 } from "lucide-react";
import { CELL_CLASS } from "@/components/stock/stock-panel";
import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import { CONTROL_CLASS } from "@/components/ui/field";
import { TABLE_CLASS } from "@/components/ui/table";
import { cn } from "@/lib/utils";
import type { ExcelColumn, ExcelRow } from "@/types/excel";

const HEAD_CLASS =
  "sticky top-0 z-10 whitespace-nowrap border-b border-zinc-200 bg-zinc-50 px-3 py-2.5 font-medium text-zinc-600";
const BOOLEAN_VALUES = ["", "Có", "Không"];

interface ExcelRowsTableProps {
  columns: ExcelColumn[];
  rows: ExcelRow[];
  editedRows: number[];
  onChange: (rowNumber: number, name: string, value: string) => void;
  onDelete: (rowNumber: number) => void;
}

export function hasRowError(row: ExcelRow) {
  return Object.keys(row.errors).length > 0;
}

function isNumeric(column: ExcelColumn) {
  return column.type === "NUMBER" || column.type === "DECIMAL";
}

export function ExcelRowsTable({ columns, rows, editedRows, onChange, onDelete }: ExcelRowsTableProps) {
  function renderControl(row: ExcelRow, column: ExcelColumn) {
    const value = row.values[column.name] ?? "";
    const error = row.errors[column.name];
    const props = {
      "aria-label": `${column.label} dòng ${row.row_number}`,
      "aria-invalid": Boolean(error),
      value,
      className: cn(
        CONTROL_CLASS,
        "h-9 w-full px-2",
        isNumeric(column) && "text-right tabular-nums",
        error && "border-rose-400 bg-rose-50",
      ),
    };
    if (column.type === "BOOLEAN") {
      const options = BOOLEAN_VALUES.includes(value) ? BOOLEAN_VALUES : [...BOOLEAN_VALUES, value];
      return (
        <select {...props} onChange={(event) => onChange(row.row_number, column.name, event.target.value)}>
          {options.map((option) => (
            <option key={option} value={option}>
              {option || "—"}
            </option>
          ))}
        </select>
      );
    }
    return (
      <input
        {...props}
        inputMode={column.type === "NUMBER" ? "numeric" : column.type === "DECIMAL" ? "decimal" : undefined}
        onChange={(event) => onChange(row.row_number, column.name, event.target.value)}
      />
    );
  }

  return (
    <table className={TABLE_CLASS}>
      <thead>
        <tr>
          <th scope="col" className={HEAD_CLASS}>
            Dòng
          </th>
          <th scope="col" className={HEAD_CLASS}>
            Trạng thái
          </th>
          {columns.map((column) => (
            <th key={column.name} scope="col" className={HEAD_CLASS}>
              {column.label}
              {column.required && <span className="text-rose-700"> *</span>}
            </th>
          ))}
          <th scope="col" className={HEAD_CLASS}>
            <span className="sr-only">Thao tác</span>
          </th>
        </tr>
      </thead>
      <tbody>
        {rows.map((row) => (
          <tr key={row.row_number} className="align-top">
            <td className={cn(CELL_CLASS, "tabular-nums text-zinc-600")}>{row.row_number}</td>
            <td className={CELL_CLASS}>
              {editedRows.includes(row.row_number) ? (
                <Badge tone="warning">Chưa kiểm tra</Badge>
              ) : hasRowError(row) ? (
                <Badge tone="danger">Lỗi</Badge>
              ) : (
                <Badge tone="success">Hợp lệ</Badge>
              )}
            </td>
            {columns.map((column) => (
              <td
                key={column.name}
                className={cn(CELL_CLASS, "px-2 py-1.5", column.type === "TEXT" ? "min-w-44" : "min-w-32")}
              >
                {renderControl(row, column)}
                {row.errors[column.name] ? (
                  <p className="mt-1 text-xs text-rose-700">{row.errors[column.name]}</p>
                ) : (
                  row.notes[column.name] && (
                    <p className="mt-1 text-xs tabular-nums text-zinc-600">{row.notes[column.name]}</p>
                  )
                )}
              </td>
            ))}
            <td className={cn(CELL_CLASS, "px-1.5 py-1.5")}>
              <Button
                variant="ghost"
                size="icon"
                title="Bỏ dòng"
                aria-label={`Bỏ dòng ${row.row_number}`}
                className="hover:bg-rose-50 hover:text-rose-700"
                onClick={() => onDelete(row.row_number)}
              >
                <Trash2 className="size-4" strokeWidth={1.75} aria-hidden />
              </Button>
            </td>
          </tr>
        ))}
      </tbody>
    </table>
  );
}
