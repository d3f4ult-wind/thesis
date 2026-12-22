---
name: frontend
description: Chuyên gia phát triển giao diện Web App Quản lý kho hàng (WMS) bằng Next.js (App Router), TypeScript và Tailwind CSS với tông màu sáng Trắng - Vàng. Kích hoạt khi tạo hoặc sửa trang, component, bảng dữ liệu, form nhập/xuất kho, hoặc dashboard.
---

# Quy chuẩn Frontend - Hệ thống Quản lý Kho hàng (Next.js)

## 1. Tech Stack & Kiến trúc Next.js
- **Framework:** Next.js App Router + TypeScript (strict, tuyệt đối không dùng `any`).
- **Styling:** Tailwind CSS + `lucide-react` cho icon (chọn icon nét mảnh, đồng nhất `strokeWidth={1.75}`).
- **UI Components:** Ưu tiên cấu trúc chuẩn shadcn/ui (Dialog, Sheet/Drawer, Table, Badge, Select, Toast).
- **Server vs Client Components:**
  - Mặc định dùng Server Component cho `page.tsx` và `layout.tsx`.
  - Chỉ thêm `'use client'` ở các component có tương tác (bảng lọc dữ liệu, form nhập/xuất, modal, biểu đồ, sidebar toggle).

## 2. Hệ thống Thiết kế (Tông Trắng - Vàng)
- Trước khi viết UI hoặc chọn class màu, **BẮT BUỘC** đọc file `design-tokens.md` trong cùng thư mục skill này để lấy đúng mã màu.
- **Nguyên tắc tương phản (Quan trọng):**
  - KHÔNG BAO GIỜ đặt chữ màu trắng (`text-white`) lên nút/nền màu vàng. Nút chính màu vàng PHẢI dùng chữ màu than đậm (`text-zinc-900` hoặc `#18181B`) và font đậm (`font-semibold`).
  - Giao diện ưu tiên nền trắng sạch sẽ, phân tách các khối (Card, Sidebar, Header) bằng viền mảnh (`1px solid #E4E4E7`) thay vì đổ bóng nặng nề.

## 3. Tiêu chuẩn UX cho App Quản lý Kho
- **Số liệu & Mã hàng (SKU):** Mọi cột số lượng tồn kho, giá trị, mã SKU, ngày tháng phải dùng class `tabular-nums` để các con số thẳng hàng dọc khi quét mắt. Mã SKU nên dùng font monospace (`font-mono text-xs`).
- **Mật độ thông tin:** Giao diện kho cần gọn gàng, xem được nhiều dòng dữ liệu. Dùng padding vừa phải cho bảng (`py-2.5 px-3`), cố định header bảng khi cuộn (`sticky top-0`).
- **Trạng thái tồn kho (Badge):** Hiển thị rõ ràng bằng pill badge màu pastel (Còn hàng: xanh lá, Sắp hết/Cảnh báo: vàng hổ phách, Hết hàng: đỏ, Đang điều chuyển: xanh dương).
- **Thao tác nhanh:** Ưu tiên dùng **Drawer (Sheet trượt từ bên phải)** hoặc **Modal** cho các form tạo Phiếu nhập kho / Phiếu xuất kho / Kiểm kê nhanh để người dùng không bị mất ngữ cảnh trang hiện tại.
- **Responsive:** Sidebar bên trái trên desktop (có thể thu gọn), chuyển thành Drawer menu trên mobile/tablet (hỗ trợ nhân viên kho dùng iPad/điện thoại kiểm hàng).

## 4. Quy tắc Code & Kiểm tra
- Tách type/interface dữ liệu kho (Product, Warehouse, StockMovement, Supplier) vào `types/warehouse.ts`.
- Luôn xử lý đủ 3 trạng thái cho mọi màn hình dữ liệu: `Loading` (Skeleton), `Empty` (trạng thái trống kèm nút hành động chính), và `Error`.
- Không tự ý cài thêm thư viện npm ngoài khi chưa hỏi ý kiến người dùng.