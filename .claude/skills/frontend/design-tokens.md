# Design Tokens: Tông Trắng - Vàng (Warm Industrial Light Theme)

## 1. Bảng màu cốt lõi (Tailwind mapping)
- **Nền chính (App Canvas):** `#FAFAFA` (`bg-zinc-50`) - Trắng xám cực nhẹ giúp làm nổi bật các thẻ trắng.
- **Nền Card / Table / Sidebar:** `#FFFFFF` (`bg-white`).
- **Viền (Borders & Dividers):** `#E4E4E7` (`border-zinc-200`), viền nhấn nhẹ khi hover: `#D4D4D8` (`border-zinc-300`).

## 2. Màu Vàng chủ đạo (Primary Brand - Amber/Gold)
- **Nút hành động chính (Primary CTA - vd: "Tạo phiếu nhập", "Lưu"):**
  - Nền: `#FACC15` (`bg-yellow-400`) | Hover: `#EAB308` (`hover:bg-yellow-500`)
  - Chữ: `#18181B` (`text-zinc-900 font-semibold`)
- **Điểm nhấn nhẹ / Active Tab / Selected Row:**
  - Nền: `#FEF9C3` (`bg-yellow-50` hoặc `bg-yellow-100/70`)
  - Viền nhấn hoặc thanh indicator bên trái sidebar: `#EAB308` (`border-yellow-500`)
  - Chữ active: `#854D0E` (`text-yellow-800` hoặc `text-zinc-900 font-medium`)
- **Icon Highlight:** Nền tròn/vuông `bg-yellow-100`, icon màu `text-amber-700` (`#B45309`).

## 3. Màu chữ (Typography)
- **Tiêu đề & Số liệu chính:** `#18181B` (`text-zinc-900`)
- **Nội dung bảng / Mô tả:** `#52525B` (`text-zinc-600`)
- **Nhãn phụ / Placeholder:** `#A1A1AA` (`text-zinc-400`)

## 4. Màu trạng thái kho (Semantic Badges)
- **Còn hàng / Hoàn tất nhập:** `bg-emerald-50 text-emerald-700 border border-emerald-200`
- **Sắp hết hàng / Chờ duyệt:** `bg-amber-50 text-amber-800 border border-amber-200`
- **Hết hàng / Hủy phiếu:** `bg-rose-50 text-rose-700 border border-rose-200`
- **Đang vận chuyển / Kiểm kê:** `bg-sky-50 text-sky-700 border border-sky-200`

## 5. Bo góc & Đổ bóng
- Card & Container: `rounded-xl border border-zinc-200 shadow-xs`
- Button & Input: `rounded-lg`
- Input Focus Ring: `focus:outline-none focus:ring-2 focus:ring-yellow-400/50 focus:border-yellow-500`