# Bộ học phản biện cho bản main

**Muốn học thì bấm đúp `index.html`**, không cần đọc file này. File này dành cho lúc muốn sửa bài hoặc thêm bài.

## Trong thư mục có gì

| Chỗ | Là gì |
|---|---|
| `index.html` | App học. Phần đầu đoạn script (khối `APP`) là tiêu đề, danh sách bài, phần Hướng dẫn |
| `src/` | **Nguồn bài học, sửa ở đây.** Output của terminal viết là `"@@tên@@"` |
| `data/` | Bản đã ghép output, app đọc thư mục này. Không sửa tay, vì chạy lệnh ghép là bị ghi đè |
| `lab/mot-ngay-o-quan.sql` | Database mẫu của bài N2. Đầu file có hướng dẫn nạp |
| `lab/chup-output.sh` | Chụp lại output thật (cần PostgreSQL có database `mot_ngay`) |
| `lab/chup-api.sh`, `chup-java.sh`, `chup-js.sh`, `do-chi-muc.sh`, `thi-nghiem-khoa.sh` | Chụp output cho riêng bài B16, B18, B19, B11, B7. Đầu mỗi file có ghi cần gì |
| `lab/out/` | Output đã chụp, dòng đầu là lệnh |
| `tools/` | Ba công cụ: ghép output, ghi danh sách bài, kiểm tra |

## Sửa một bài

1. Sửa file trong `src/`.
2. Mở terminal ở thư mục này (cần Python và Node.js):

```
python tools/nap-output.py
node tools/cap-nhat-danh-sach.js
node tools/validate.js
```

3. Mở lại `index.html`, bấm Ctrl+F5.

Chỉ sửa một chữ mà máy không có Python thì sửa ở cả `src/` và `data/` cho giống nhau cũng được.

## Một bài gồm những gì

- `lesson`: bài học, mỗi phần tử là một dòng. Viết được: `## tiêu đề`, `- gạch đầu dòng`, `1. đánh số`, bảng `|`, khối ba dấu huyền, `> ` hộp ví dụ, `!! ` hộp hay nhầm, `NOC: ` hộp trả lời hội đồng.
- `cards`: thẻ vấn đáp. `q` câu hỏi, `a` câu trả lời mẫu nói to được, `keys` các ý bắt buộc phải nói, `t` nhãn (`noc` trọng tâm, `theory` lý thuyết, `extra` mở rộng, `linux` dẫn chứng).
- `quiz`: trắc nghiệm. `o` 3 tới 4 lựa chọn, `a` số thứ tự đáp án đúng (đếm từ 0), `e` giải thích.
- `scenarios`: tình huống terminal. Mỗi bước có `task`, `accept` (lệnh nào tính là đúng), `sample` (đáp án mẫu), `out`, `explain`.
- `commands`: bảng tra nhanh. `lab`: gợi ý tự làm thêm.

**Đừng đổi câu hỏi của thẻ nếu chỉ muốn sửa câu trả lời**, vì tiến độ học lưu theo câu hỏi, đổi là mất dấu đã thuộc.

## Nguyên tắc khi viết

- Không bịa. Số liệu lấy từ lần chạy thật, tên file và tên hàm phải có trong code.
- Không giải thích một từ khó bằng một từ khó khác. Kể chuyện ở quán trước, rồi mới tới từ kỹ thuật.
- Chỗ app còn thiếu thì ghi là thiếu.
