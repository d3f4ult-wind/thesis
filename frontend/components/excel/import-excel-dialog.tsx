"use client";

/**
 * NHẬP TỪ EXCEL HOẶC TỪ ẢNH, dùng chung cho danh sách sản phẩm và hàng nhà phân phối vừa giao.
 *
 * Ba bước: đọc file, xem và sửa lỗi ngay trên bảng, rồi mới lưu. Còn một dòng lỗi thì không lưu dòng nào.
 * Cửa sổ này không tự quyết lưu vào đâu: nơi mở nó truyền vào hàm onSubmit.
 */
import { useRef, useState } from "react";
import { CircleCheck, Download, FileSpreadsheet, Sparkles, Upload } from "lucide-react";
import { ExcelRowsTable, hasRowError } from "@/components/excel/excel-rows-table";
import { Button } from "@/components/ui/button";
import { ConfirmDialog } from "@/components/ui/confirm-dialog";
import { Overlay, OverlayFooter } from "@/components/ui/overlay";
import { Pagination } from "@/components/ui/pagination";
import { StateMessage } from "@/components/ui/state-message";
import { useToast } from "@/components/ui/toast";
import { errorMessage } from "@/lib/api";
import {
  checkExcelRows,
  downloadTemplate,
  MAX_AI_IMAGES,
  MAX_EXCEL_SIZE,
  readExcel,
  readProductImages,
} from "@/lib/excel";
import { IMAGE_ACCEPT } from "@/lib/image";
import { createRequestId } from "@/lib/request-id";
import type { ExcelColumn, ExcelImportResponse, ExcelImportType, ExcelRow } from "@/types/excel";

type Task = "template" | "read" | "check" | "import";

interface ImportExcelDialogProps {
  shopId: string;
  type: ExcelImportType;
  title: string;
  isImage?: boolean;
  submitLabel: string;
  /**
   * Làm gì với các dòng đã hết lỗi. Trả null là xong, nơi gọi tự đóng cửa sổ. Trả về kết quả là vẫn còn dòng lỗi,
   * hiện lại cho người dùng sửa. requestId giữ nguyên suốt lúc cửa sổ mở, để bấm hai lần cũng chỉ lưu một lần.
   */
  onSubmit: (rows: ExcelRow[], requestId: string) => Promise<ExcelImportResponse | null>;
  onClose: () => void;
}

export function ImportExcelDialog({
  shopId,
  type,
  title,
  isImage = false,
  submitLabel,
  onSubmit,
  onClose,
}: ImportExcelDialogProps) {
  const showToast = useToast();
  const fileRef = useRef<HTMLInputElement>(null);
  const [requestId] = useState(createRequestId);
  const [columns, setColumns] = useState<ExcelColumn[]>([]);
  const [rows, setRows] = useState<ExcelRow[]>([]);
  const [editedRows, setEditedRows] = useState<number[]>([]);
  const [isChecked, setIsChecked] = useState(true);
  const [isErrorOnly, setIsErrorOnly] = useState(false);
  const [paging, setPaging] = useState({ pageIndex: 1, pageSize: 20 });
  const [task, setTask] = useState<Task | null>(null);
  const [isLeaving, setIsLeaving] = useState(false);

  const errorRows = rows.filter(hasRowError);
  const visibleRows = isErrorOnly ? errorRows : rows;
  const pageCount = Math.max(1, Math.ceil(visibleRows.length / paging.pageSize));
  const pageIndex = Math.min(paging.pageIndex, pageCount);
  const pageRows = visibleRows.slice((pageIndex - 1) * paging.pageSize, pageIndex * paging.pageSize);

  function showResult(result: ExcelImportResponse) {
    setColumns(result.columns);
    setRows(result.rows);
    setEditedRows([]);
    setIsChecked(true);
    setIsErrorOnly(result.rows.some(hasRowError) && !result.rows.every(hasRowError));
    setPaging((current) => ({ ...current, pageIndex: 1 }));
  }

  async function run(nextTask: Task, action: () => Promise<void>) {
    setTask(nextTask);
    try {
      await action();
    } catch (cause) {
      showToast(errorMessage(cause), "error");
    } finally {
      setTask(null);
    }
  }

  function handleImages(files: File[]) {
    if (files.length > MAX_AI_IMAGES) {
      showToast(`Mỗi lần chỉ được chọn tối đa ${MAX_AI_IMAGES} ảnh.`, "error");
      return;
    }
    run("read", async () => {
      showResult(await readProductImages(shopId, files));
      setIsErrorOnly(false);
    });
  }

  function handleFiles(files: File[]) {
    const file = files[0];
    if (!file) return;
    if (isImage) {
      handleImages(files);
      return;
    }
    if (!file.name.toLowerCase().endsWith(".xlsx")) {
      showToast("Vui lòng chọn file Excel định dạng .xlsx.", "error");
      return;
    }
    if (file.size > MAX_EXCEL_SIZE) {
      showToast("File Excel không được vượt quá 5MB.", "error");
      return;
    }
    run("read", async () => showResult(await readExcel(shopId, type, file)));
  }

  function handleChange(rowNumber: number, name: string, value: string) {
    setRows((current) =>
      current.map((row) =>
        row.row_number === rowNumber ? { ...row, values: { ...row.values, [name]: value } } : row,
      ),
    );
    setEditedRows((current) => (current.includes(rowNumber) ? current : [...current, rowNumber]));
    setIsChecked(false);
  }

  function handleDelete(rowNumber: number) {
    setRows((current) => current.filter((row) => row.row_number !== rowNumber));
    setEditedRows((current) => current.filter((item) => item !== rowNumber));
    setIsChecked(false);
  }

  function handleSubmit() {
    run("import", async () => {
      const result = await onSubmit(rows, requestId);
      if (!result) return;
      showResult(result);
      showToast("Dữ liệu vừa thay đổi, còn dòng lỗi nên chưa nhập dòng nào.", "error");
    });
  }

  function handleClose() {
    if (rows.length > 0) setIsLeaving(true);
    else onClose();
  }

  const templateButton = (
    <Button
      variant="outline"
      loading={task === "template"}
      disabled={task !== null}
      onClick={() => run("template", () => downloadTemplate(shopId, type))}
    >
      <Download className="size-4" strokeWidth={1.75} aria-hidden />
      Tải file mẫu
    </Button>
  );

  return (
    <>
      <Overlay title={title} placement="full" isBusy={task !== null} onClose={handleClose}>
        <input
          ref={fileRef}
          type="file"
          accept={isImage ? IMAGE_ACCEPT : ".xlsx"}
          multiple={isImage}
          aria-label={isImage ? "Chọn ảnh" : "Chọn file Excel"}
          className="hidden"
          onChange={(event) => {
            handleFiles(Array.from(event.target.files ?? []));
            event.target.value = "";
          }}
        />
        {rows.length === 0 ? (
          <div className="min-h-0 flex-1 overflow-y-auto">
            <StateMessage
              icon={isImage ? Sparkles : FileSpreadsheet}
              title={isImage ? "Chọn ảnh để AI đọc sản phẩm" : "Chọn file Excel để nhập"}
              description={
                isImage
                  ? `Ảnh hóa đơn nhập hàng, bảng giá hoặc danh sách hàng. Tối đa ${MAX_AI_IMAGES} ảnh JPG, PNG, WEBP. Ảnh được gửi tới Google Gemini để đọc. Bạn sẽ xem lại và sửa trước khi lưu.`
                  : "Tải file mẫu, điền dữ liệu rồi chọn file. Tối đa 1.000 dòng, 5MB. Bạn sẽ xem lại và sửa trước khi lưu; dữ liệu đã có không bị thay đổi."
              }
              action={
                <div className="flex flex-wrap justify-center gap-2">
                  {!isImage && templateButton}
                  <Button loading={task === "read"} disabled={task !== null} onClick={() => fileRef.current?.click()}>
                    <Upload className="size-4" strokeWidth={1.75} aria-hidden />
                    {isImage ? (task === "read" ? "AI đang đọc ảnh…" : "Chọn ảnh") : "Chọn file"}
                  </Button>
                </div>
              }
            />
          </div>
        ) : (
          <>
            <div className="flex shrink-0 flex-wrap items-center gap-x-4 gap-y-2 border-b border-zinc-200 px-5 py-3 text-sm">
              <p aria-live="polite" className="tabular-nums text-zinc-600">
                {rows.length} dòng: <span className="text-emerald-700">{rows.length - errorRows.length} hợp lệ</span>,{" "}
                <span className="text-rose-700">{errorRows.length} lỗi</span>
                {!isChecked && " (đã sửa, cần kiểm tra lại)"}
              </p>
              {isImage && <p className="text-amber-700">AI có thể đọc sai, hãy đối chiếu với ảnh trước khi nhập.</p>}
              <label className="flex items-center gap-2">
                <input
                  type="checkbox"
                  checked={isErrorOnly}
                  onChange={(event) => {
                    setIsErrorOnly(event.target.checked);
                    setPaging((current) => ({ ...current, pageIndex: 1 }));
                  }}
                  className="size-4 accent-yellow-500"
                />
                Chỉ hiện dòng lỗi
              </label>
              <Button
                variant="outline"
                className="ml-auto"
                loading={task === "read"}
                disabled={task !== null}
                onClick={() => fileRef.current?.click()}
              >
                <Upload className="size-4" strokeWidth={1.75} aria-hidden />
                {isImage ? "Chọn ảnh khác" : "Chọn file khác"}
              </Button>
            </div>
            <fieldset disabled={task !== null} className="min-h-0 min-w-0 flex-1 overflow-auto">
              {pageRows.length === 0 ? (
                <StateMessage
                  icon={CircleCheck}
                  title="Không còn dòng lỗi"
                  description="Bỏ chọn “Chỉ hiện dòng lỗi” để xem tất cả các dòng."
                />
              ) : (
                <ExcelRowsTable
                  columns={columns}
                  rows={pageRows}
                  editedRows={editedRows}
                  onChange={handleChange}
                  onDelete={handleDelete}
                />
              )}
            </fieldset>
            <Pagination
              pageIndex={pageIndex}
              pageSize={paging.pageSize}
              totalItems={visibleRows.length}
              onPageChange={(next) => setPaging((current) => ({ ...current, pageIndex: next }))}
              onPageSizeChange={(pageSize) => setPaging({ pageIndex: 1, pageSize })}
            />
          </>
        )}
        {rows.length > 0 && (
          <OverlayFooter>
            <Button variant="outline" disabled={task !== null} onClick={handleClose}>
              Hủy
            </Button>
            <Button
              variant={isChecked ? "outline" : "primary"}
              loading={task === "check"}
              disabled={task !== null}
              onClick={() => run("check", async () => showResult(await checkExcelRows(shopId, type, rows)))}
            >
              Kiểm tra lại
            </Button>
            <Button
              loading={task === "import"}
              disabled={task !== null || !isChecked || errorRows.length > 0}
              title={isChecked && errorRows.length === 0 ? undefined : "Cần sửa hết lỗi và kiểm tra lại trước khi nhập"}
              onClick={handleSubmit}
            >
              {submitLabel} ({rows.length} dòng)
            </Button>
          </OverlayFooter>
        )}
      </Overlay>
      {isLeaving && (
        <ConfirmDialog
          title="Bỏ dữ liệu đang nhập"
          description="Các dòng đang xem lại chưa được lưu và sẽ bị bỏ."
          confirmLabel="Bỏ dữ liệu"
          isDangerous
          onConfirm={async () => onClose()}
          onClose={() => setIsLeaving(false)}
        />
      )}
    </>
  );
}
