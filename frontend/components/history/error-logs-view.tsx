"use client";

/**
 * LỖI HỆ THỐNG. Máy chủ gặp lỗi bất ngờ thì người dùng chỉ thấy một mã lỗi, không thấy chi tiết kỹ thuật.
 * Họ đọc mã cho quản trị viên, quản trị viên tìm mã đó ở đây để biết hỏng chỗ nào.
 */
import { useState } from "react";
import { Bug, Eye } from "lucide-react";
import { CELL_CLASS, StockPanel, type StockColumn } from "@/components/stock/stock-panel";
import { useStockQuery } from "@/components/stock/use-stock-query";
import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import { CONTROL_CLASS } from "@/components/ui/field";
import { Overlay, OverlayBody, OverlayFooter } from "@/components/ui/overlay";
import { useToast } from "@/components/ui/toast";
import { errorMessage } from "@/lib/api";
import { searchErrorLogs, updateErrorLog } from "@/lib/history";
import { useQuery } from "@/lib/use-query";
import { cn, formatDateTime } from "@/lib/utils";
import type { ErrorLog } from "@/types/history";

const COLUMNS: StockColumn[] = [
  { label: "Mã lỗi" },
  { label: "Thời gian" },
  { label: "Lỗi" },
  { label: "Người gặp" },
  { label: "Trạng thái" },
  { label: "Thao tác", className: "text-right" },
];

function ErrorLogSheet({ log, onChanged, onClose }: { log: ErrorLog; onChanged: () => void; onClose: () => void }) {
  const showToast = useToast();
  const [isSubmitting, setIsSubmitting] = useState(false);
  const isResolved = log.resolved_at !== null;

  async function handleResolve() {
    setIsSubmitting(true);
    try {
      await updateErrorLog(log.id, !isResolved);
      showToast(isResolved ? "Đã chuyển về chưa xử lý." : `Đã đánh dấu xử lý xong lỗi ${log.code}.`);
      onChanged();
    } catch (cause) {
      showToast(errorMessage(cause), "error");
      setIsSubmitting(false);
    }
  }

  return (
    <Overlay title={`Lỗi ${log.code}`} placement="wide" isBusy={isSubmitting} onClose={onClose}>
      <OverlayBody>
        <dl className="grid grid-cols-[auto_1fr] gap-x-6 gap-y-1.5 text-sm">
          <dt className="text-zinc-600">Thời gian</dt>
          <dd className="tabular-nums">{formatDateTime(log.created_at)}</dd>
          <dt className="text-zinc-600">Người gặp</dt>
          <dd>{log.account_name ?? "Chưa đăng nhập"}</dd>
          <dt className="text-zinc-600">Đang gọi</dt>
          <dd className="break-all font-mono text-xs">
            {log.method} {log.path}
          </dd>
          <dt className="text-zinc-600">Loại lỗi</dt>
          <dd className="break-all font-mono text-xs">{log.error_type}</dd>
          <dt className="text-zinc-600">Nội dung</dt>
          <dd className="break-words">{log.message ?? "—"}</dd>
        </dl>
        {log.stack_trace && (
          <div className="space-y-1.5">
            <h3 className="text-sm font-medium">Vết lỗi (gửi cho người lập trình)</h3>
            <pre className="max-h-96 overflow-auto rounded-lg border border-zinc-200 bg-zinc-50 p-3 text-xs">
              {log.stack_trace}
            </pre>
          </div>
        )}
      </OverlayBody>
      <OverlayFooter>
        <Button variant="outline" disabled={isSubmitting} onClick={onClose}>
          Đóng
        </Button>
        <Button loading={isSubmitting} onClick={handleResolve}>
          {isResolved ? "Chuyển về chưa xử lý" : "Đã xử lý xong"}
        </Button>
      </OverlayFooter>
    </Overlay>
  );
}

export function ErrorLogsView() {
  const query = useStockQuery();
  const [isOpenOnly, setIsOpenOnly] = useState(true);
  const [opened, setOpened] = useState<ErrorLog | null>(null);
  const body = {
    ...query.paging,
    filters: isOpenOnly ? [{ name: "resolved_at" as const, type: "NULL" as const }] : [],
  };
  const result = useQuery(`error-logs:${JSON.stringify(body)}`, (signal) => searchErrorLogs(body, signal));

  return (
    <div className="flex min-h-full flex-col gap-4 lg:h-full">
      <h1 className="shrink-0 text-xl font-semibold">Lỗi hệ thống</h1>
      <StockPanel
        label="Lỗi hệ thống"
        searchLabel="Tìm mã lỗi"
        errorTitle="Không tải được nhật ký lỗi"
        emptyIcon={Bug}
        query={query}
        result={result}
        columns={COLUMNS}
        action={
          <select
            aria-label="Trạng thái xử lý"
            value={isOpenOnly ? "open" : "all"}
            onChange={(event) => {
              setIsOpenOnly(event.target.value === "open");
              query.setPageIndex(1);
            }}
            className={CONTROL_CLASS}
          >
            <option value="open">Chưa xử lý</option>
            <option value="all">Tất cả</option>
          </select>
        }
        emptyTitle={isOpenOnly ? "Không có lỗi nào chưa xử lý" : "Chưa có lỗi nào"}
        emptyDescription="Máy chủ gặp lỗi bất ngờ thì tự ghi vào đây."
        renderRow={(log) => (
          <tr key={log.id} className="hover:bg-yellow-50">
            <td className={cn(CELL_CLASS, "whitespace-nowrap font-mono text-xs font-medium")}>{log.code}</td>
            <td className={cn(CELL_CLASS, "whitespace-nowrap tabular-nums")}>{formatDateTime(log.created_at)}</td>
            <td className={cn(CELL_CLASS, "min-w-60")}>
              <p className="break-words">{log.message ?? log.error_type}</p>
              <p className="break-all font-mono text-xs text-zinc-600">
                {log.method} {log.path}
              </p>
            </td>
            <td className={cn(CELL_CLASS, "whitespace-nowrap text-zinc-600")}>{log.account_name ?? "—"}</td>
            <td className={CELL_CLASS}>
              {log.resolved_at ? <Badge tone="success">Đã xử lý</Badge> : <Badge tone="warning">Chưa xử lý</Badge>}
            </td>
            <td className={cn(CELL_CLASS, "text-right")}>
              <Button
                variant="ghost"
                size="icon"
                title="Xem chi tiết"
                aria-label={`Xem lỗi ${log.code}`}
                onClick={() => setOpened(log)}
              >
                <Eye className="size-4" strokeWidth={1.75} aria-hidden />
              </Button>
            </td>
          </tr>
        )}
      />
      {opened && (
        <ErrorLogSheet
          log={opened}
          onChanged={() => {
            setOpened(null);
            result.reload();
          }}
          onClose={() => setOpened(null)}
        />
      )}
    </div>
  );
}
