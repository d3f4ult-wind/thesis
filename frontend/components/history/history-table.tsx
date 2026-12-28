"use client";

/** Bảng nhật ký thao tác. Bản cũ có ô chọn để xóa nhật ký, đã bỏ: nhật ký xóa được thì không còn dùng để đối chất. */
import { changedLines, filledLines, historyAction, splitDetail } from "@/components/history/history-format";
import { Skeleton } from "@/components/ui/skeleton";
import { TABLE_CLASS } from "@/components/ui/table";
import { cn, formatDateTime } from "@/lib/utils";
import type { ActionHistory } from "@/types/history";

const COLUMNS: { label: string; className?: string }[] = [
  { label: "Thời gian", className: "min-w-44" },
  { label: "Người làm", className: "min-w-40" },
  { label: "Thao tác", className: "min-w-44" },
  { label: "Nội dung", className: "w-full min-w-96" },
];

const HEAD_CLASS =
  "sticky top-0 z-10 whitespace-nowrap border-b border-zinc-200 bg-zinc-50 px-3 py-2.5 font-medium text-zinc-600";
const CELL_CLASS = "border-b border-zinc-200 px-3 py-2.5 align-top";

function InfoColumn({ title, info, changed }: { title: string; info: string; changed: Set<string> }) {
  return (
    <div className="min-w-0 pr-3">
      <p className="font-medium">{title}</p>
      {info.split("\n").map(
        (line, index) =>
          // Hai dòng đầu là mã và tên, còn lại chỉ hiện dòng đã đổi
          (index < 2 || changed.has(line)) && (
            <p key={index} className={cn("break-words", changed.has(line) ? "font-medium" : "text-zinc-500")}>
              {line}
            </p>
          ),
      )}
    </div>
  );
}

function HistoryContent({ detail }: { detail: string }) {
  const { oldInfo, info } = splitDetail(detail);
  if (oldInfo === null) return <p className="whitespace-pre-line break-words">{filledLines(info).join("\n")}</p>;
  const changed = changedLines(oldInfo, info);
  return (
    <div className="grid grid-cols-2 gap-3">
      <InfoColumn title="Trước" info={oldInfo} changed={changed} />
      <InfoColumn title="Sau" info={info} changed={changed} />
    </div>
  );
}

interface HistoryTableProps {
  histories: ActionHistory[] | null;
  isLoading: boolean;
  /** Quản trị viên xem nhật ký của nhiều cửa hàng nên cần thêm tên cửa hàng. */
  isShopShown?: boolean;
}

export function HistoryTable({ histories, isLoading, isShopShown = false }: HistoryTableProps) {
  return (
    <table aria-busy={isLoading} className={TABLE_CLASS}>
      <thead>
        <tr>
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
                {COLUMNS.map(({ label }) => (
                  <td key={label} className={CELL_CLASS}>
                    <Skeleton className="h-5 w-28" />
                  </td>
                ))}
              </tr>
            ))
          : histories.map((history) => (
              <tr key={history.id} className="hover:bg-zinc-50">
                <td className={cn(CELL_CLASS, "whitespace-nowrap tabular-nums")}>
                  {formatDateTime(history.created_at)}
                </td>
                <td className={CELL_CLASS}>
                  <p className="font-medium">{history.account_name}</p>
                  <p className="text-xs tabular-nums text-zinc-600">{history.account_phone}</p>
                </td>
                <td className={cn(CELL_CLASS, "whitespace-nowrap")}>
                  <p>{historyAction(history)}</p>
                  {isShopShown && history.shop_name && <p className="text-xs text-zinc-600">{history.shop_name}</p>}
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
