"use client";

import { historyTypeLabel, splitDetail } from "@/components/history/history-format";
import { Checkbox } from "@/components/ui/checkbox";
import { Skeleton } from "@/components/ui/skeleton";
import { TABLE_CLASS } from "@/components/ui/table";
import { cn, formatDateTime } from "@/lib/utils";
import type { ActionHistory } from "@/types/history";

const COLUMNS: { label: string; className?: string }[] = [
  { label: "Thời gian", className: "min-w-44" },
  { label: "Tài khoản", className: "min-w-40" },
  { label: "Thao tác", className: "min-w-44" },
  { label: "Nội dung", className: "w-full min-w-96" },
];

const HEAD_CLASS =
  "sticky top-0 z-10 whitespace-nowrap border-b border-zinc-200 bg-zinc-50 px-3 py-2.5 font-medium text-zinc-600";
const CELL_CLASS = "border-b border-zinc-200 px-3 py-2.5 align-top";

function HistoryContent({ detail }: { detail: string }) {
  const { oldInfo, info } = splitDetail(detail);
  if (oldInfo === null) return <p className="whitespace-pre-line break-words">{info}</p>;
  return (
    <div className="grid grid-cols-2 divide-x divide-zinc-200">
      <div className="min-w-0 pr-3">
        <p className="font-medium">Thông tin cũ</p>
        <p className="whitespace-pre-line break-words text-zinc-600">{oldInfo}</p>
      </div>
      <div className="min-w-0 pl-3">
        <p className="font-medium">Thông tin mới</p>
        <p className="whitespace-pre-line break-words">{info}</p>
      </div>
    </div>
  );
}

interface HistoryTableProps {
  histories: ActionHistory[] | null;
  isLoading: boolean;
  selectedIds: string[];
  onSelect: (ids: string[]) => void;
}

export function HistoryTable({ histories, isLoading, selectedIds, onSelect }: HistoryTableProps) {
  const allIds = histories?.map((history) => history.id) ?? [];
  const isAllSelected = allIds.length > 0 && selectedIds.length === allIds.length;

  function handleToggle(id: string) {
    onSelect(selectedIds.includes(id) ? selectedIds.filter((item) => item !== id) : [...selectedIds, id]);
  }

  return (
    <table aria-busy={isLoading} className={TABLE_CLASS}>
      <thead>
        <tr>
          <th scope="col" className={HEAD_CLASS}>
            <Checkbox
              label="Chọn tất cả thao tác trên trang"
              checked={isAllSelected}
              disabled={isLoading || !histories}
              onChange={() => onSelect(isAllSelected ? [] : allIds)}
            />
          </th>
          {COLUMNS.map(({ label, className }) => (
            <th key={label} scope="col" className={cn(HEAD_CLASS, className)}>
              {label}
            </th>
          ))}
        </tr>
      </thead>
      <tbody className={cn(histories && isLoading && "opacity-50")}>
        {histories === null
          ? Array.from({ length: 8 }, (_, index) => (
              <tr key={index}>
                <td className={CELL_CLASS}>
                  <Skeleton className="size-4" />
                </td>
                {COLUMNS.map(({ label }) => (
                  <td key={label} className={CELL_CLASS}>
                    <Skeleton className="h-5 w-28" />
                  </td>
                ))}
              </tr>
            ))
          : histories.map((history) => (
              <tr key={history.id} className={selectedIds.includes(history.id) ? "bg-yellow-50" : "hover:bg-zinc-50"}>
                <td className={cn(CELL_CLASS, "pt-3")}>
                  <Checkbox
                    label={`Chọn thao tác lúc ${formatDateTime(history.created_at)}`}
                    checked={selectedIds.includes(history.id)}
                    disabled={isLoading}
                    onChange={() => handleToggle(history.id)}
                  />
                </td>
                <td className={cn(CELL_CLASS, "whitespace-nowrap tabular-nums")}>
                  {formatDateTime(history.created_at)}
                </td>
                <td className={cn(CELL_CLASS, "min-w-32")}>
                  <div className="break-words">{history.account_name}</div>
                  <div className="text-xs tabular-nums text-zinc-600">{history.account_phone}</div>
                </td>
                <td className={cn(CELL_CLASS, "whitespace-nowrap")}>
                  {history.type === "STOCK"
                    ? history.action
                    : `${history.action} ${historyTypeLabel(history.type).toLowerCase()}`}
                </td>
                <td className={CELL_CLASS}>
                  <HistoryContent detail={history.detail} />
                </td>
              </tr>
            ))}
      </tbody>
    </table>
  );
}
