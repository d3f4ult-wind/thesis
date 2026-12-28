/* =============================================================================
 * 00-plan.js — LỘ TRÌNH NGÀY 0 + 21 NGÀY (bản main), mỗi ngày khoảng 60 phút
 * -----------------------------------------------------------------------------
 * Ngày 0: ba bài nền nghiệp vụ N1–N3. Tuần 1: bài toán và nghiệp vụ. Tuần 2: thiết kế. Tuần 3: công nghệ, câu bẫy, tổng ôn.
 * Mỗi ngày: day, title, modules (nút mở bài), tasks (checklist có lưu tiến độ).
 * Tick lưu theo vị trí (d1-0, d1-1…) nên muốn thêm việc thì thêm vào CUỐI.
 * ============================================================================= */
registerPlan([
  { day: 0, title: "Học trước tiên: hiểu nghiệp vụ của quán từ đầu", modules: ["N1", "N2", "N3"],
    tasks: [
      "**Buổi 1.** Đọc **N1**: nghiệp vụ là gì, trang nào nối với trang nào, làm ở trang này thì bảng nào đổi, ai được làm gì",
      "Vẽ lại sơ đồ các trang ra giấy mà không nhìn bài, rồi làm Terminal + vấn đáp + trắc nghiệm N1",
      "**Buổi 2.** Đọc **N2**: một ngày ở quán. Mỗi việc tự đoán “bảng nào sẽ đổi” trước khi nhìn đáp án",
      "Terminal N2 (mở từng bảng, tự cộng sổ kho), rồi vấn đáp + trắc nghiệm N2",
      "**Buổi 3.** Đọc **N3**: vì sao thiết kế như vậy, bỏ luật đó đi thì hỏng gì",
      "Terminal N3 (cố tình phá luật xem database chặn), rồi vấn đáp + trắc nghiệm N3",
      "Nói thành tiếng **20 câu tự kiểm tra** ở cuối bài N3, câu nào ấp úng thì đọc lại mục ghi bên cạnh",
      "**Nếu chỉ còn ít ngày trước buổi bảo vệ:** học N1 → N2 → N3 → B20 → B6 → B7 → B8 → B4 → B14, rồi tới các bài còn lại",
    ] },
  // ---------------- TUẦN 1: BÀI TOÁN VÀ NGHIỆP VỤ ----------------
  { day: 1, title: "Đề tài, khách hàng và khảo sát", modules: ["B1"],
    tasks: [
      "Làm **Kiểm tra đầu vào** (nút ở trang Lộ trình) để biết phần nào mình yếu",
      "Đọc **B1**: giới thiệu đề tài 1 phút, khó khăn của quán, ưu tiên số 1, vì sao không dùng Sapo",
      "Tập nói to **phần giới thiệu đề tài 1 phút** (bấm giờ) cho tới khi trôi chảy",
      "Vấn đáp + trắc nghiệm B1",
    ] },
  { day: 2, title: "Yêu cầu, phạm vi, và 41 chỗ lệch đã sửa", modules: ["B2"],
    tasks: [
      "Ôn thông minh 10 phút",
      "Đọc **B2**: khách xác nhận gì, cái gì **không làm** và vì sao, bản dựng khung lệch chỗ nào, sửa ra sao",
      "Tự kể 5 chỗ lệch nặng nhất, mỗi chỗ một câu",
      "Vấn đáp + trắc nghiệm B2",
    ] },
  { day: 3, title: "Use case và đặc tả", modules: ["B3"],
    tasks: [
      "Ôn thông minh 10 phút",
      "Đọc **B3**: tác nhân, use case tổng quát, 5 phân rã, include/extend, đặc tả",
      "Tự vẽ lại use case tổng quát ra giấy trong 5 phút, đối chiếu báo cáo hình 2.1",
      "Vấn đáp + trắc nghiệm B3",
    ] },
  { day: 4, title: "Tài khoản, cửa hàng, phân quyền và PIN", modules: ["B4"],
    tasks: [
      "Ôn thông minh 10 phút",
      "Đọc **B4**: ba loại người, vai trò gắn với cửa hàng, vé và thẻ, đổi người bằng PIN, gõ sai thì khóa lâu dần",
      "Terminal B4",
      "Vấn đáp + trắc nghiệm B4",
    ] },
  { day: 5, title: "Sản phẩm, biến thể, ảnh, nhập từ Excel và từ ảnh", modules: ["B5"],
    tasks: [
      "Ôn thông minh 10 phút",
      "Đọc **B5**: một món cần biết gì, vì sao không sửa thẳng được số tồn, biến thể, che giá nhập, AI được làm gì",
      "Terminal B5",
      "Vấn đáp + trắc nghiệm B5",
    ] },
  { day: 6, title: "Bán hàng (1): giỏ, tính tiền, trả trước, in hóa đơn", modules: ["B6"],
    tasks: [
      "Ôn thông minh 10 phút",
      "Đọc **B6**: giỏ hàng, sáu bước lưu đơn, đặt cọc và nợ, bản chụp giá, in hóa đơn",
      "Tự tính lại ví dụ số trong bài ra giấy",
      "Terminal B6, vấn đáp + trắc nghiệm B6",
    ] },
  { day: 7, title: "Bán hàng (2): khóa, giao dịch, thu nợ, hủy đơn + ôn tuần 1", modules: ["B7"],
    tasks: [
      "Đọc **B7**: hai người cùng bán, bấm lưu hai lần, thu nợ trên hai máy, hủy đơn",
      "Tự vẽ lại biểu đồ trình tự “lưu đơn” ra giấy, đối chiếu báo cáo",
      "Terminal B7, vấn đáp + trắc nghiệm B7",
      "**Ôn tuần 1**: Ôn thông minh 20 thẻ (chỉ lấy thẻ của module đã học), nói to từng câu",
    ] },
  // ---------------- TUẦN 2: THIẾT KẾ ----------------
  { day: 8, title: "Kho: nhập hàng, sổ kho, kiểm kê", modules: ["B8"],
    tasks: [
      "Ôn thông minh 10 phút",
      "Đọc **B8**: phiếu nhập, sổ kho là nơi duy nhất ghi tồn, kiểm kê, sắp hết hàng",
      "Terminal B8, vấn đáp + trắc nghiệm B8",
    ] },
  { day: 9, title: "Thống kê và sổ doanh thu S1a-HKD", modules: ["B9"],
    tasks: [
      "Ôn thông minh 10 phút",
      "Đọc **B9**: doanh thu, lãi gộp, chia giảm giá về từng món, hàng bán chậm, sổ S1a và ngưỡng 1 tỷ một năm",
      "Terminal B9 (tự tính doanh thu bằng SQL), vấn đáp + trắc nghiệm B9",
    ] },
  { day: 10, title: "CSDL (1): 16 bảng, khóa, kiểu dữ liệu, ràng buộc", modules: ["B10"],
    tasks: [
      "Ôn thông minh 10 phút",
      "Đọc **B10**: ERD, khóa chính, khóa ngoại, kiểu dữ liệu cho tiền và số lượng, CHECK, trigger",
      "Tự vẽ ERD rút gọn ra giấy (bảng + quan hệ chính)",
      "Terminal B10, vấn đáp + trắc nghiệm B10",
    ] },
  { day: 11, title: "CSDL (2): chuẩn hóa, giao dịch, vì sao PostgreSQL", modules: ["B11"],
    tasks: [
      "Ôn thông minh 10 phút",
      "Đọc **B11**: chuẩn hóa áp vào bảng của mình, bốn tính chất của giao dịch, mức cô lập, chỉ mục",
      "Tập trả lời 2 câu khó: “CSDL đã chuẩn hóa chưa?” và “phiếu ghi MySQL sao em dùng PostgreSQL?”",
      "Terminal B11, vấn đáp + trắc nghiệm B11",
    ] },
  { day: 12, title: "Kiến trúc và Docker", modules: ["B12"],
    tasks: [
      "Ôn thông minh 10 phút",
      "Đọc **B12**: hai chương trình, ba tầng, năm container, vì sao không chia nhỏ dịch vụ",
      "Terminal B12, vấn đáp + trắc nghiệm B12",
    ] },
  { day: 13, title: "Các biểu đồ trong báo cáo", modules: ["B13"],
    tasks: [
      "Ôn thông minh 10 phút",
      "Đọc **B13**: từng loại biểu đồ vẽ gì, đọc thế nào, chỗ nào dễ bị bắt lỗi",
      "Mở báo cáo, chỉ vào từng hình và nói 2 câu về hình đó",
      "Vấn đáp + trắc nghiệm B13",
    ] },
  { day: 14, title: "Xử lý lỗi, kiểm thử, hạn chế + ôn tuần 2", modules: ["B14"],
    tasks: [
      "Đọc **B14**: lỗi hiện ra sao, mã lỗi, nhật ký, 85 ca kiểm thử, hạn chế và hướng phát triển",
      "Terminal B14, vấn đáp + trắc nghiệm B14",
      "**Ôn tuần 2**: Ôn thông minh 20 thẻ, nói to từng câu",
      "Làm lại **Câu từng sai** của tuần 1 và tuần 2",
    ] },
  // ---------------- TUẦN 3: CÔNG NGHỆ, CÂU BẪY ----------------
  { day: 15, title: "Spring Boot cốt lõi", modules: ["B15"],
    tasks: ["Ôn thông minh 10 phút", "Đọc **B15**: ai tạo ra các lớp, đọc một controller từng dòng", "Terminal B15, vấn đáp + trắc nghiệm B15"] },
  { day: 16, title: "API, đăng nhập và bảo mật", modules: ["B16"],
    tasks: ["Ôn thông minh 10 phút", "Đọc **B16**: đường đi của một yêu cầu, JWT + Redis, CORS, CSP, các kiểu tấn công hay hỏi", "Terminal B16", "Vấn đáp + trắc nghiệm B16"] },
  { day: 17, title: "JPA, giao dịch, Flyway, kiểm thử tự động", modules: ["B17"],
    tasks: ["Ôn thông minh 10 phút", "Đọc **B17**: lớp ứng với bảng, giao dịch, ba dòng khóa, một ca kiểm thử", "Terminal B17", "Vấn đáp + trắc nghiệm B17"] },
  { day: 18, title: "Java hay bị hỏi", modules: ["B18"],
    tasks: ["Ôn thông minh 10 phút", "Đọc **B18**: tiền và số lẻ, hướng đối tượng, enum, interface", "Terminal B18 (mở `jshell` gõ theo), vấn đáp + trắc nghiệm B18"] },
  { day: 19, title: "Giao diện: Next.js, React, TypeScript, và câu hỏi web", modules: ["B19"],
    tasks: ["Ôn thông minh 10 phút", "Đọc **B19**: vì sao dùng React, đọc một component, cookie và localStorage", "Terminal B19 (mở `node` gõ theo), vấn đáp + trắc nghiệm B19"] },
  { day: 20, title: "Câu bẫy: ai làm phần nào, AI, MySQL hay PostgreSQL", modules: ["B20"],
    tasks: [
      "Ôn thông minh 10 phút",
      "Đọc **B20**: kể đồ án trong một phút, trả lời thật về phần đồng nghiệp làm và công cụ AI, cách trả lời khi không biết",
      "Vấn đáp + trắc nghiệm B20",
      "Làm lại **Câu từng sai** của tuần 3",
    ] },
  { day: 21, title: "Tổng ôn trước buổi bảo vệ", modules: ["N3", "B7", "B11", "B20"],
    tasks: [
      "**Thi thử vấn đáp** (10 câu ngẫu nhiên, 60 giây/câu) làm 2 lượt, nói to như trước hội đồng",
      "Trắc nghiệm **Trộn tất cả** 2 lượt",
      "Làm lại toàn bộ **Câu từng sai**",
      "Đọc lại hộp **Trả lời hội đồng** của N3, B7, B11, B20",
      "Chuẩn bị máy: `docker compose up -d` chạy được, có sẵn dữ liệu mẫu, mở sẵn báo cáo, `extend/nghiep-vu`, biên bản phỏng vấn, thư mục `extend/diagram` để sửa hình nếu hội đồng yêu cầu",
      "Nói thành tiếng lại **20 câu tự kiểm tra** ở cuối bài N3",
      "Chạy thử `.\\mvnw.cmd test` một lượt cho quen tay, phòng khi hội đồng bảo “em cho xem”",
    ] },
]);
