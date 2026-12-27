# Hai chương trình tự thử app

| File | Thử gì | Trả lời được câu hỏi nào |
|---|---|---|
| `ThuDongThoi.java` | Bắn nhiều yêu cầu **cùng một lúc** vào app thật | "Hai người cùng bán cái cuối cùng thì sao?", "Bấm lưu hai lần có ra hai đơn không?" |
| `ThuBaoMat.java` | Đóng vai người dùng xấu, làm những việc app phải chặn | "Em kiểm tra bảo mật thế nào?", "Nhân viên có xem được doanh thu không?" |
| `ApiClient.java` | Phần dùng chung của hai file trên, không chạy riêng | |

Khác với test trong `backend/src/test` (chạy bằng `mvnw test`, không cần MySQL), hai chương trình này cần **app đang chạy thật với MySQL thật**.

## Cách chạy

Cần Java 22 trở lên. Dự án dùng Java 25 nên máy đã có sẵn, gõ `java -version` để kiểm tra.

**Cửa sổ PowerShell thứ nhất: mở app ở chế độ demo.** Hai dòng đầu cho app dùng một database riêng, để đơn thử không lẫn vào dữ liệu demo hay mang đi trình bày:

```powershell
cd E:\thesis\backend
$env:MYSQL_DATABASE = "thu"
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=demo"
```

App tự tạo database `thu_demo` rồi nạp dữ liệu mẫu. Đợi tới khi thấy dòng `Started BackendApplication`.

**Cửa sổ thứ hai: chạy thử.**

```powershell
cd E:\thesis
java tools\ThuDongThoi.java
java tools\ThuBaoMat.java
```

Xong thì đóng cửa sổ thứ nhất. Lần sau mở app bình thường (cửa sổ mới, không gõ dòng `$env:`) là app lại dùng database cũ.

## Kết quả phải thấy

`ThuDongThoi`:

```
1. Kho còn đúng 1 cái, 10 máy cùng bấm bán
   ĐẠT   1 máy bán được, 9 máy được báo thiếu hàng, tồn còn 0

2. Cùng một giỏ hàng, bấm lưu 8 lần cùng lúc
   ĐẠT   tạo ra 1 đơn, kho trừ 1

3. 20 máy bán một món, đúng lúc chủ sửa giá món đó 20 lần
   ĐẠT   0 yêu cầu bị lỗi, kho trừ đúng 20

4. 20 đơn cùng lúc, nửa số đơn xếp món A trước B, nửa còn lại xếp B trước A
   ĐẠT   0 đơn bị kẹt, mỗi món trừ đúng 20 và 20

5. 10 máy cùng thu nợ một đơn, máy nào cũng đang nhìn số cũ
   ĐẠT   1 máy thu được, 9 máy được báo tải lại, khách đã trả 10000

6. Bán 5 cái rồi 5 máy cùng huỷ đơn đó
   ĐẠT   1 máy huỷ được, tồn quay về đúng như trước khi bán (lệch 0)

7. Cùng một phiếu nhập 7 cái, bấm lưu 5 lần cùng lúc
   ĐẠT   tạo ra 1 phiếu, kho cộng 7

8. Cộng sổ kho của cả 3 món rồi so với tồn
   ĐẠT   0 món bị lệch

KẾT QUẢ: 8/8 ĐẠT
```

`ThuBaoMat` có 15 mục, dòng cuối phải là `KẾT QUẢ: 15/15 ĐẠT`.

## Bỏ khoá ra thì hỏng thế nào (nên tự làm một lần)

Kết quả toàn ĐẠT thì có thể bị hỏi lại: *"lỡ chương trình thử của em viết sai, lúc nào cũng báo ĐẠT thì sao?"*. Cách trả lời hay nhất là làm hỏng app rồi chạy lại:

1. Mở `backend/src/main/java/com/thesis/backend/repository/catalog/ProductRepository.java`, tìm hàm `findAllByIdForUpdate`.
2. Thêm `//` vào trước dòng `@Lock(LockModeType.PESSIMISTIC_WRITE)` ngay trên hàm đó.
3. Chạy lại app, rồi chạy lại `ThuDongThoi`.

Kết quả lúc thử ngày 26/12/2026 (mỗi lần chạy số có thể khác nhau, vì tuỳ máy nào chen được trước):

```
1. Kho còn đúng 1 cái, 10 máy cùng bấm bán
   HỎNG  2 máy bán được, 0 máy được báo thiếu hàng, tồn còn 0
         đáng lẽ: 1 máy bán được, 9 máy được báo thiếu hàng, tồn còn 0
3. 20 máy bán một món, đúng lúc chủ sửa giá món đó 20 lần
   HỎNG  11 yêu cầu bị lỗi, kho trừ đúng 5
8. Cộng sổ kho của cả 3 món rồi so với tồn
   HỎNG  3 món bị lệch

KẾT QUẢ: 4/8 ĐẠT
```

Đọc kết quả mục 1: kho có **1** cái mà **2** máy bán được, và tồn vẫn ghi là 0. Hai máy cùng đọc thấy "còn 1", cùng tính 1 − 1 = 0, cùng ghi 0. Đây đúng là chuyện mà cái khoá sinh ra để ngăn.

**Làm xong nhớ xoá `//` đi.** Kiểm tra bằng `git diff`: không được còn thay đổi nào ở `ProductRepository.java` ngoài những chỗ có từ trước.

## Lưu ý

- App không ở chế độ demo thì cả hai chương trình tự dừng, không ghi gì. Nên không sợ chạy nhầm lên dữ liệu của quán.
- `ThuDongThoi` tạo khoảng 45 đơn tên khách là "Khách thử" và 3 sản phẩm thử (chạy xong thì ngừng kinh doanh). `ThuBaoMat` tạo 3 tài khoản "Kẻ dò", "Bị dò" (chạy xong thì khoá).
- Chạy `ThuBaoMat` nhiều lần liên tục trong một giờ thì chính máy đang chạy sẽ bị app khoá đăng nhập 5 phút, vì sai mật khẩu quá 30 lần từ một máy. Đó là app làm đúng. Khởi động lại app là hết.
- Muốn xoá hẳn database thử: mở MySQL Workbench, chạy `DROP DATABASE thu_demo;`. Đọc kỹ tên trước khi bấm.
