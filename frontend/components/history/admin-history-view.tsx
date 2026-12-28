"use client";

/** NHẬT KÝ TÀI KHOẢN, quản trị viên xem: ai tạo, khóa, đổi mật khẩu của ai, và các lần bị dò mã PIN. */
import { ADMIN_HISTORY_TYPES } from "@/components/history/history-format";
import { HistoryList } from "@/components/history/history-list";
import { searchAdminHistory } from "@/lib/history";

export function AdminHistoryView() {
  return (
    <div className="flex min-h-full flex-col gap-4 lg:h-full">
      <div className="shrink-0">
        <h1 className="text-xl font-semibold">Nhật ký tài khoản</h1>
        <p className="text-sm text-zinc-600">
          Chuyện tiền và kho nằm ở nhật ký của từng cửa hàng, chỉ chủ cửa hàng xem được.
        </p>
      </div>
      <HistoryList
        name="admin"
        types={ADMIN_HISTORY_TYPES}
        isShopShown
        emptyDescription="Các lần tạo, khóa tài khoản và đổi mật khẩu sẽ hiện ở đây."
        onSearch={searchAdminHistory}
      />
    </div>
  );
}
