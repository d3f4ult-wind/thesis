# Thư viện giao diện đặt sẵn trong dự án

Trước 25/12/2026, các trang tải những thư viện này từ `cdn.jsdelivr.net` và Google Fonts. Chuyển về đây vì hai lý do:

1. **An toàn.** Trang bán hàng chạy mã của thư viện ngoài. Nếu trang chứa thư viện bị kẻ xấu sửa file thì mã độc chạy luôn trong
   app của mình và đọc được phiên đăng nhập. Để file trong dự án thì chỉ mình sửa được.
2. **Mất Internet vẫn bán được hàng** khi máy chủ nằm ngay trong quán.

| Thư viện | Phiên bản | Giấy phép | Lấy từ gói npm |
|---|---|---|---|
| Bootstrap | 5.3.3 | MIT | `bootstrap` |
| Bootstrap Icons | 1.11.3 | MIT | `bootstrap-icons` |
| Chart.js | 4.4.4 | MIT | `chart.js` |
| Be Vietnam Pro (phông chữ) | 5.3.1 | OFL-1.1 | `@fontsource/be-vietnam-pro` |

Các file chép nguyên, không sửa. Riêng `be-vietnam-pro.css` là tự viết để khai báo phông.

**Muốn đổi phiên bản:** tạo thư mục mới có số phiên bản mới rồi sửa đường dẫn trong các file `.html`. Đừng chép đè lên thư mục cũ,
vì trình duyệt được phép giữ các file ở đây tới 1 năm (`config/WebConfig`), chép đè thì máy đã mở app vẫn dùng bản cũ.

## Mã kiểm tra SHA-256 (để biết file có bị sửa không)

| File | Dung lượng (byte) | SHA-256 |
|---|---|---|
| `bootstrap-5.3.3/bootstrap.bundle.min.js` | 80721 | `0833b2e9c3a26c258476c46266e6877fc75218625162e0460be9a3a098a61c6c` |
| `bootstrap-5.3.3/bootstrap.min.css` | 232803 | `3c8f27e6009ccfd710a905e6dcf12d0ee3c6f2ac7da05b0572d3e0d12e736fc8` |
| `bootstrap-icons-1.11.3/bootstrap-icons.min.css` | 85875 | `f643d6fe7e679f9de3e16311600c5ef5cd6b098f7a3a8828fcc29255d2b33e62` |
| `bootstrap-icons-1.11.3/fonts/bootstrap-icons.woff` | 176032 | `bb1de989b83970f6f4e54de1cd974c5cba55b73582da5e1b225a6d0edf029483` |
| `bootstrap-icons-1.11.3/fonts/bootstrap-icons.woff2` | 130396 | `476adf42b40325098fcfa8b36ab3e769186bb4f6ce6a249753e2e1a9c22bf99e` |
| `chart.js-4.4.4/chart.umd.js` | 205475 | `fed6a739f8d0f0687174de6cd14745fc0fc7809144ab113d22908a26bf0d7fea` |
