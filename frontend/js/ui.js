/**
 * FILE: frontend/js/ui.js
 * THUỘC MODULE: Giao diện dùng chung (Frontend).
 * AI GỌI NÓ: Mọi trang HTML và layout.js.
 *
 * CÔNG DỤNG:
 * - Đổi toàn bộ mã enum từ backend sang tiếng Việt + huy hiệu màu (mục 3.3, cập nhật D15).
 * - Hiển thị thông báo nổi Bootstrap Toast thay cho alert() và hộp xác nhận Bootstrap Modal thay confirm().
 * - Xử lý định dạng ngày YYYY-MM-DD theo giờ Việt Nam, đọc tiền/số lượng, gắn lỗi VALIDATION_ERROR lên ô nhập.
 * - Quản lý thông tin người đang đăng nhập (GET /api/auth/me – đổi đường dẫn khi refactor) dùng chung cho mọi trang.
 * - (05/12/2026 – rà soát lỗi D22) KIỂM TRA SỐ CHẶT: checkMoney / checkQty trả lỗi rõ ràng khi gõ chữ, số âm,
 *   số lẻ sai chỗ, số quá lớn; ô có inputmode="numeric"/"decimal" tự chặn gõ chữ; lỗi JS không bắt được
 *   (promise bị từ chối) được hiện thành thông báo thay vì im lặng.
 * - (21/12/2026 – góp ý của chủ cửa hàng sau buổi demo, design/decisions.md D24–D26):
 *   + Ô TIỀN (thẻ <input> có thuộc tính data-money) tự chấm hàng nghìn ngay khi gõ: gõ 80000 -> ô hiện 80.000.
 *   + moneyToWords(80000) -> "Tám mươi nghìn đồng" cho dòng chữ nhỏ dưới ô tiền và dòng "Bằng chữ" trên hoá đơn.
 *   + Ảnh sản phẩm: tải ảnh có kèm token, ô ảnh nhỏ (thumbnail) + bấm để xem ảnh lớn.
 *   + openInvoice(id): mở trang in hoá đơn (invoice.html) trong thẻ mới.
 */
const Ui = (() => {
  // --- Bảng đổi mã tiếng Anh -> tiếng Việt theo đúng mục 3.3 ---
  const STOCK_BADGE = {
    IN_STOCK: '<span class="badge bg-success-subtle text-success border border-success-subtle badge-stock"><i class="bi bi-check-circle-fill me-1"></i>Còn hàng</span>',
    LOW: '<span class="badge bg-warning-subtle text-warning-emphasis border border-warning-subtle badge-stock"><i class="bi bi-exclamation-triangle-fill me-1"></i>Sắp hết</span>',
    OUT: '<span class="badge bg-danger-subtle text-danger border border-danger-subtle badge-stock"><i class="bi bi-x-circle-fill me-1"></i>Hết hàng</span>',
  };

  const PAYMENT_METHOD_LABEL = {
    CASH: 'Tiền mặt',
    TRANSFER: 'Chuyển khoản',
  };

  const PAYMENT_STATUS_LABEL = {
    PAID: 'Đã trả đủ',
    PARTIAL: 'Đặt cọc – còn nợ',
    UNPAID: 'Chưa trả (nợ)',
  };

  const PAYMENT_STATUS_BADGE = {
    PAID: '<span class="badge bg-success-subtle text-success border border-success-subtle">Đã trả đủ</span>',
    PARTIAL: '<span class="badge bg-warning-subtle text-warning-emphasis border border-warning-subtle">Đặt cọc – còn nợ</span>',
    UNPAID: '<span class="badge bg-danger-subtle text-danger border border-danger-subtle">Chưa trả (nợ)</span>',
  };

  const ORDER_STATUS_LABEL = {
    COMPLETED: 'Hoàn thành',
    CANCELLED: 'Đã huỷ',
  };

  const ORDER_STATUS_BADGE = {
    COMPLETED: '<span class="badge bg-primary-subtle text-primary border border-primary-subtle">Hoàn thành</span>',
    CANCELLED: '<span class="badge bg-secondary-subtle text-secondary border border-secondary-subtle">Đã huỷ</span>',
  };

  const MOVEMENT_TYPE_LABEL = {
    OPENING: 'Tồn đầu',
    SALE: 'Bán hàng',
    CANCEL_SALE: 'Huỷ đơn (hoàn kho)',
    RECEIPT: 'Nhập hàng',
    ADJUSTMENT: 'Kiểm kê',
  };

  const MOVEMENT_TYPE_BADGE = {
    OPENING: '<span class="badge bg-secondary-subtle text-secondary border">Tồn đầu</span>',
    SALE: '<span class="badge bg-primary-subtle text-primary border">Bán hàng</span>',
    CANCEL_SALE: '<span class="badge bg-info-subtle text-info-emphasis border">Huỷ đơn (hoàn kho)</span>',
    RECEIPT: '<span class="badge bg-success-subtle text-success border">Nhập hàng</span>',
    ADJUSTMENT: '<span class="badge bg-warning-subtle text-warning-emphasis border">Kiểm kê</span>',
  };

  const ROLE_LABEL = {
    ADMIN: 'Quản trị viên',
    OWNER: 'Chủ cửa hàng',
    STAFF: 'Nhân viên',
  };

  const ROLE_BADGE = {
    ADMIN: '<span class="badge bg-dark">Quản trị viên</span>',
    OWNER: '<span class="badge bg-primary">Chủ cửa hàng</span>',
    STAFF: '<span class="badge bg-success">Nhân viên</span>',
  };

  /**
   * Tránh lỗi XSS khi đưa văn bản của người dùng vào chuỗi HTML.
   * Ví dụ: esc('<b>A</b>') -> '&lt;b&gt;A&lt;/b&gt;'.
   */
  function esc(s) {
    return String(s ?? '').replace(/[&<>"']/g, (c) => ({
      '&': '&amp;',
      '<': '&lt;',
      '>': '&gt;',
      '"': '&quot;',
      "'": '&#39;',
    }[c]));
  }

  /**
   * Đổi Date thành chuỗi 'YYYY-MM-DD' theo giờ máy địa phương (tránh lệch múi giờ UTC).
   */
  function toIsoDate(d = new Date()) {
    const year = d.getFullYear();
    const month = String(d.getMonth() + 1).padStart(2, '0');
    const day = String(d.getDate()).padStart(2, '0');
    return `${year}-${month}-${day}`;
  }

  /**
   * Định dạng chuỗi ngày giờ ISO từ backend ("2026-12-01T20:15:03") sang định dạng Việt Nam.
   */
  function formatDateTime(isoStr) {
    if (!isoStr) return '-';
    const d = new Date(isoStr);
    if (Number.isNaN(d.getTime())) return String(isoStr);
    return d.toLocaleString('vi-VN', {
      hour: '2-digit',
      minute: '2-digit',
      day: '2-digit',
      month: '2-digit',
      year: 'numeric',
    });
  }

  /**
   * Đọc số nguyên (tiền VND) – bản "dễ dãi", CHỈ dùng để xem trước khi đang gõ (bỏ qua ký tự lạ).
   * Khi LƯU phải dùng checkMoney() để báo lỗi nếu người dùng gõ chữ.
   */
  function parseMoney(val, fallback = 0) {
    if (val === null || val === undefined) return fallback;
    const cleaned = String(val).replace(/[^\d]/g, '');
    if (cleaned === '') return fallback;
    const num = Number(cleaned);
    return Number.isFinite(num) ? Math.round(num) : fallback;
  }

  /** Đọc số lượng (hỗ trợ số lẻ như 45,5 m² hoặc 45.5 m²) – bản dễ dãi; khi LƯU dùng checkQty(). */
  function parseQty(val, fallback = 0) {
    if (val === null || val === undefined) return fallback;
    const cleaned = String(val).trim().replace(',', '.');
    if (cleaned === '') return fallback;
    const num = Number(cleaned);
    return Number.isFinite(num) ? num : fallback;
  }

  // ===== KIỂM TRA SỐ CHẶT (dùng khi bấm Lưu / Xác nhận) =====
  // Giới hạn khớp backend (common/Limits.java): tiền <= 10 tỷ, số lượng <= 1 triệu, tối đa 2 chữ số lẻ.
  const MAX_MONEY = 10_000_000_000;
  const MAX_QTY = 1_000_000;

  /**
   * Kiểm tra một ô TIỀN. Chấp nhận "1500000", "1.500.000", "1,500,000", "1 500 000".
   * Từ chối: chữ ("abc", "1tr5"), số lẻ ("1500,5"), số âm, quá lớn.
   *
   * Ví dụ: checkMoney('1.500.000', 'Giá bán')  -> { value: 1500000, error: null }
   *        checkMoney('15k', 'Giá bán')        -> { value: null, error: 'Giá bán: chỉ được nhập chữ số…' }
   *        checkMoney('', 'Giảm giá', { required: false }) -> { value: null, error: null }
   *
   * @param raw     chuỗi người dùng gõ
   * @param label   tên ô để ghép vào câu báo lỗi
   * @param options { required: bắt buộc nhập (mặc định true), positive: phải > 0 (mặc định false) }
   */
  function checkMoney(raw, label, options = {}) {
    const { required = true, positive = false } = options;
    const text = String(raw ?? '').trim();
    if (text === '') {
      return required ? { value: null, error: `${label}: vui lòng nhập số tiền.` } : { value: null, error: null };
    }
    if (text.startsWith('-')) return { value: null, error: `${label}: không được là số âm.` };
    // Chỉ cho chữ số và dấu phân cách hàng nghìn (. , khoảng trắng) đặt ĐÚNG nhóm 3 chữ số.
    if (!/^\d+$/.test(text) && !/^\d{1,3}([.,\s]\d{3})+$/.test(text)) {
      return { value: null, error: `${label}: chỉ được nhập chữ số (ví dụ 1500000 hoặc 1.500.000), không có số lẻ.` };
    }
    const value = Number(text.replace(/[.,\s]/g, ''));
    if (!Number.isSafeInteger(value)) return { value: null, error: `${label}: số quá lớn.` };
    if (value > MAX_MONEY) return { value: null, error: `${label}: không được lớn hơn 10 tỷ đồng.` };
    if (positive && value <= 0) return { value: null, error: `${label}: phải lớn hơn 0.` };
    return { value, error: null };
  }

  /**
   * Kiểm tra một ô SỐ LƯỢNG. Chấp nhận số nguyên hoặc tối đa 2 chữ số lẻ, dấu lẻ là "," hoặc "." (45,5 / 45.5).
   *
   * Ví dụ: checkQty('45,5', 'Số lượng')  -> { value: 45.5, error: null }
   *        checkQty('ba', 'Số lượng')    -> { value: null, error: 'Số lượng: chỉ được nhập số…' }
   *        checkQty('0', 'Số lượng')     -> { value: null, error: 'Số lượng: phải lớn hơn 0.' } (positive mặc định)
   *
   * @param options { required (mặc định true), positive: phải > 0 (mặc định true; false = cho phép 0) }
   */
  function checkQty(raw, label, options = {}) {
    const { required = true, positive = true } = options;
    const text = String(raw ?? '').trim();
    if (text === '') {
      return required ? { value: null, error: `${label}: vui lòng nhập số lượng.` } : { value: null, error: null };
    }
    if (text.startsWith('-')) return { value: null, error: `${label}: không được là số âm.` };
    if (!/^\d+([.,]\d{1,2})?$/.test(text)) {
      return { value: null, error: `${label}: chỉ được nhập số, tối đa 2 chữ số sau dấu phẩy (ví dụ 3 hoặc 45,5).` };
    }
    const value = Number(text.replace(',', '.'));
    if (value > MAX_QTY) return { value: null, error: `${label}: không được lớn hơn 1.000.000.` };
    if (positive && value <= 0) return { value: null, error: `${label}: phải lớn hơn 0.` };
    return { value, error: null };
  }

  // ===== (21/12/2026) Ô TIỀN TỰ CHẤM HÀNG NGHÌN + ĐỌC SỐ TIỀN THÀNH CHỮ =====

  /** Tối đa 15 chữ số trong ô tiền: vẫn lớn hơn giới hạn 10 tỷ (để checkMoney báo lỗi rõ), nhưng chặn số dài vô lý. */
  const MONEY_MAX_DIGITS = 15;

  /**
   * Chấm hàng nghìn cho số tiền, KHÔNG kèm " đ" – dùng để đặt giá trị vào ô tiền và in cột tiền trên hoá đơn.
   *
   * Ví dụ: formatMoneyInput(80000)      -> "80.000"
   *        formatMoneyInput('1500000')  -> "1.500.000"
   *        formatMoneyInput('0050')     -> "50"      (bỏ số 0 thừa ở đầu)
   *        formatMoneyInput(80000.4)    -> "80.000"  (tiền làm tròn về đồng)
   *        formatMoneyInput('') / null  -> ""
   *
   * @param value số (dữ liệu từ backend) hoặc chuỗi người dùng gõ (bỏ mọi ký tự không phải chữ số)
   */
  function formatMoneyInput(value) {
    if (value === null || value === undefined || value === '') return '';
    let digits;
    if (typeof value === 'number') {
      digits = Number.isFinite(value) ? String(Math.round(Math.abs(value))) : '';
    } else if (/^\d+\.\d{1,2}$/.test(String(value).trim())) {
      // Chuỗi số thập phân kiểu "80000.50" (1–2 chữ số sau dấu chấm). Không nhầm với "80.000" đã chấm hàng nghìn
      // vì nhóm hàng nghìn luôn đủ 3 chữ số.
      digits = String(Math.round(Number(value)));
    } else {
      // "\D" trong biểu thức chính quy = ký tự KHÔNG phải chữ số; cờ "g" = thay ở mọi chỗ.
      digits = String(value).replace(/\D/g, '');
    }
    // "^0+(?=\d)": các số 0 ở đầu mà phía sau vẫn còn chữ số -> bỏ ("0050" -> "50", nhưng "0" giữ nguyên).
    digits = digits.replace(/^0+(?=\d)/, '').slice(0, MONEY_MAX_DIGITS);
    // "\B(?=(\d{3})+(?!\d))": vị trí giữa hai chữ số mà phía sau còn đúng bội số của 3 chữ số -> chèn dấu chấm.
    return digits.replace(/\B(?=(\d{3})+(?!\d))/g, '.');
  }

  /**
   * Đặt giá trị cho một ô tiền (đã chấm hàng nghìn).
   * Ví dụ: Ui.setMoneyValue(elPayPaid, 1500000) -> ô hiện "1.500.000".
   * Không phát sự kiện "input": trang tự cập nhật dòng xem trước ngay sau khi gọi (như trước đây).
   */
  function setMoneyValue(el, value) {
    if (el) el.value = formatMoneyInput(value);
  }

  /** Tên chữ số 0–9 dùng khi đọc số tiền. */
  const DIGIT_WORDS = ['không', 'một', 'hai', 'ba', 'bốn', 'năm', 'sáu', 'bảy', 'tám', 'chín'];

  /**
   * Đọc MỘT nhóm 3 chữ số (1–999) theo cách đọc tiền của người Việt.
   *
   * Ví dụ: readTriple(105, true) -> "một trăm linh năm";   readTriple(21, true) -> "hai mươi mốt"
   *        readTriple(5, false)  -> "không trăm linh năm" (nhóm đứng sau nhóm khác: 1.005 = "một nghìn không trăm linh năm")
   *
   * @param n       số trong nhóm (0 < n < 1000)
   * @param leading true nếu đây là nhóm ĐẦU TIÊN được đọc của cả số (khi đó không đọc "không trăm", "linh")
   */
  function readTriple(n, leading) {
    const hundreds = Math.floor(n / 100);
    const tens = Math.floor(n / 10) % 10;
    const units = n % 10;
    const words = [];
    // Hàng trăm: nhóm đứng sau nhóm khác thì phải đọc cả "không trăm" (1.050.000 -> "một triệu không trăm năm mươi nghìn").
    if (hundreds > 0 || !leading) words.push(`${DIGIT_WORDS[hundreds]} trăm`);
    if (tens === 0) {
      // Hàng chục bằng 0: "linh" (một trăm linh năm); số chỉ có 1 chữ số đứng đầu thì đọc thẳng ("năm").
      if (units > 0) words.push(hundreds > 0 || !leading ? `linh ${DIGIT_WORDS[units]}` : DIGIT_WORDS[units]);
    } else if (tens === 1) {
      // 10–19: "mười", "mười một", ..., riêng 15 là "mười lăm".
      words.push('mười');
      if (units === 5) words.push('lăm');
      else if (units > 0) words.push(DIGIT_WORDS[units]);
    } else {
      // 20–99: "hai mươi", "hai mươi mốt", "hai mươi tư", "hai mươi lăm".
      words.push(`${DIGIT_WORDS[tens]} mươi`);
      if (units === 1) words.push('mốt');
      else if (units === 4) words.push('tư');
      else if (units === 5) words.push('lăm');
      else if (units > 0) words.push(DIGIT_WORDS[units]);
    }
    return words.join(' ');
  }

  /** Đọc số nguyên dương nhỏ hơn 1 tỷ theo 3 nhóm triệu / nghìn / đơn vị. leading: xem readTriple. */
  function readBelowBillion(n, leading) {
    const groups = [Math.floor(n / 1_000_000), Math.floor(n / 1000) % 1000, n % 1000];
    const names = [' triệu', ' nghìn', ''];
    const parts = [];
    groups.forEach((g, i) => {
      if (g === 0) return;   // nhóm toàn số 0 thì bỏ qua: 1.000.500 -> "một triệu năm trăm"
      parts.push(readTriple(g, leading && parts.length === 0) + names[i]);
    });
    return parts.join(' ');
  }

  /** Đọc số nguyên không âm. Từ 1 tỷ trở lên: đọc phần "tỷ" trước (gọi lại chính hàm này), rồi đến phần còn lại. */
  function readNumber(n) {
    if (n === 0) return 'không';
    const billions = Math.floor(n / 1_000_000_000);
    const rest = n % 1_000_000_000;
    const parts = [];
    if (billions > 0) parts.push(`${readNumber(billions)} tỷ`);
    if (rest > 0) parts.push(readBelowBillion(rest, billions === 0));
    return parts.join(' ');
  }

  /**
   * Đọc số tiền thành chữ (viết hoa chữ cái đầu, thêm "đồng") – dòng chữ nhỏ dưới ô tiền và "Bằng chữ" trên hoá đơn.
   *
   * Ví dụ: moneyToWords(80000)      -> "Tám mươi nghìn đồng"
   *        moneyToWords(1050000)    -> "Một triệu không trăm năm mươi nghìn đồng"
   *        moneyToWords(2500000000) -> "Hai tỷ năm trăm triệu đồng"
   *        moneyToWords(0)          -> "Không đồng"
   *
   * @param value số tiền (số) hoặc chuỗi đang gõ ("80.000" cũng được)
   */
  function moneyToWords(value) {
    const n = typeof value === 'string' ? parseMoney(value, 0) : Math.round(Math.abs(Number(value) || 0));
    if (!Number.isSafeInteger(n)) return '';
    const text = readNumber(n);
    return text.charAt(0).toUpperCase() + text.slice(1) + ' đồng';
  }

  /**
   * Tô đỏ MỘT ô nhập và hiện câu lỗi ngay dưới ô (dùng cùng checkMoney / checkQty).
   * Truyền error = null để xoá lỗi của ô đó.
   */
  function setFieldError(inputEl, error) {
    if (!inputEl) return;
    const next = inputEl.nextElementSibling;
    if (next && next.classList.contains('invalid-feedback') && next.dataset.dynamic === 'true') next.remove();
    inputEl.classList.toggle('is-invalid', Boolean(error));
    if (error) {
      const fb = document.createElement('div');
      fb.className = 'invalid-feedback';
      fb.dataset.dynamic = 'true';
      fb.textContent = error;
      inputEl.insertAdjacentElement('afterend', fb);
    }
  }

  // ===== CHẶN GÕ CHỮ VÀO Ô SỐ (áp dụng cho MỌI trang) =====
  // Ô có inputmode="numeric" (tiền, PIN): chỉ giữ chữ số và dấu phân cách . , khoảng trắng.
  // Ô có inputmode="decimal" (số lượng): chỉ giữ chữ số và . ,
  // Dán (paste) "abc123" -> còn "123". Vẫn kiểm tra lại bằng checkMoney/checkQty khi lưu (phòng khi trình duyệt cũ).
  document.addEventListener('input', (e) => {
    const el = e.target;
    if (!(el instanceof HTMLInputElement)) return;
    const mode = el.getAttribute('inputmode');
    let allowed = null;
    if (mode === 'numeric') allowed = el.type === 'password' ? /[^\d]/g : /[^\d.,\s]/g;
    else if (mode === 'decimal') allowed = /[^\d.,]/g;
    else if (mode === 'tel') allowed = /[^\d+().\s-]/g;   // số điện thoại: khớp kiểm tra của backend
    if (!allowed) return;
    const cleaned = el.value.replace(allowed, '');
    if (cleaned !== el.value) {
      const pos = Math.max(0, (el.selectionStart ?? cleaned.length) - (el.value.length - cleaned.length));
      el.value = cleaned;
      try { el.setSelectionRange(pos, pos); } catch (_) { /* một số loại ô không hỗ trợ đặt con trỏ */ }
    }
  });

  // ===== (21/12/2026) Ô TIỀN data-money: CHẤM HÀNG NGHÌN NGAY KHI GÕ =====

  /**
   * Định dạng lại một ô tiền mà vẫn GIỮ ĐÚNG vị trí con trỏ: đếm xem trước con trỏ có bao nhiêu chữ số,
   * định dạng lại, rồi đặt con trỏ ngay sau đúng ngần ấy chữ số.
   *
   * Ví dụ: ô đang "8.000", con trỏ ở cuối, gõ thêm "0" -> ô thành "8.0000" -> sửa ngay thành "80.000", con trỏ vẫn ở cuối.
   *        Dán "1.500.000 đ" -> "1.500.000".  Gõ chữ cái -> bị bỏ.
   */
  function reformatMoneyField(el) {
    const raw = el.value;
    const caret = el.selectionStart ?? raw.length;
    // Số chữ số đứng trước con trỏ, trừ đi các số 0 thừa ở đầu (chúng sẽ bị bỏ khi định dạng).
    const allDigits = raw.replace(/\D/g, '');
    const leadingZeros = allDigits.length - allDigits.replace(/^0+(?=\d)/, '').length;
    const digitsBefore = Math.max(0, raw.slice(0, caret).replace(/\D/g, '').length - leadingZeros);
    const formatted = formatMoneyInput(raw);
    if (formatted === raw) return;
    el.value = formatted;
    // Đi từ trái sang phải, đếm đủ digitsBefore chữ số thì dừng: đó là vị trí con trỏ mới.
    let pos = 0;
    let seen = 0;
    while (pos < formatted.length && seen < digitsBefore) {
      if (formatted[pos] >= '0' && formatted[pos] <= '9') seen += 1;
      pos += 1;
    }
    try { el.setSelectionRange(pos, pos); } catch (_) { /* bỏ qua */ }
  }

  // Tham số thứ 3 "true" = pha CAPTURE: bộ lắng nghe này chạy TRƯỚC các bộ lắng nghe "input" của từng trang.
  // Nhờ vậy trang luôn đọc giá trị đã chấm ("80.000" – checkMoney chấp nhận), không bao giờ gặp "8.0000" đang dở.
  document.addEventListener('input', (e) => {
    const el = e.target;
    if (!(el instanceof HTMLInputElement) || !el.hasAttribute('data-money')) return;
    // Đang gõ bằng bộ gõ ghép chữ (IME) thì chưa sửa – đợi gõ xong (sự kiện compositionend bên dưới).
    if (e.isComposing) return;
    reformatMoneyField(el);
  }, true);

  document.addEventListener('compositionend', (e) => {
    const el = e.target;
    if (el instanceof HTMLInputElement && el.hasAttribute('data-money')) {
      reformatMoneyField(el);
      el.dispatchEvent(new Event('input', { bubbles: true }));
    }
  }, true);

  // Bấm xoá lùi (Backspace) ngay sau dấu chấm: xoá luôn chữ số đứng trước dấu chấm.
  // Không có đoạn này thì người dùng bấm mà "không xoá được gì" (dấu chấm bị xoá rồi lại tự chèn lại).
  // "beforeinput" = sự kiện xảy ra NGAY TRƯỚC khi trình duyệt sửa nội dung ô; preventDefault() = tự xử lý thay trình duyệt.
  document.addEventListener('beforeinput', (e) => {
    const el = e.target;
    if (!(el instanceof HTMLInputElement) || !el.hasAttribute('data-money')) return;
    const start = el.selectionStart;
    if (start === null || start !== el.selectionEnd) return;   // đang bôi đen cả đoạn: để trình duyệt xoá bình thường
    const v = el.value;
    let next = null;
    let caret = start;
    if (e.inputType === 'deleteContentBackward' && start >= 2 && v[start - 1] === '.') {
      next = v.slice(0, start - 2) + v.slice(start);   // bỏ chữ số + dấu chấm đứng trước con trỏ
      caret = start - 2;
    } else if (e.inputType === 'deleteContentForward' && v[start] === '.') {
      next = v.slice(0, start) + v.slice(start + 2);   // phím Delete: bỏ dấu chấm + chữ số đứng sau
    }
    if (next === null) return;
    e.preventDefault();
    el.value = next;
    try { el.setSelectionRange(caret, caret); } catch (_) { /* bỏ qua */ }
    // Phát lại sự kiện "input" như khi gõ: bộ định dạng ở trên + các bộ lắng nghe của trang chạy như thường.
    el.dispatchEvent(new Event('input', { bubbles: true }));
  }, true);

  // ===== (21/12/2026 – D24) ẢNH SẢN PHẨM =====
  // Ảnh nằm sau đăng nhập (GET /api/products/{id}/image cần token) nên không gắn thẳng vào <img src> được:
  // tải bằng Api.blob() rồi tạo đường dẫn tạm "blob:..." (URL.createObjectURL).

  /** Bộ nhớ tạm trong trang: đường dẫn ảnh -> Promise của đường dẫn "blob:" (mỗi ảnh chỉ tải 1 lần). */
  const imageCache = new Map();
  /** Mỗi vùng chứa (bảng, danh sách thẻ) một bộ theo dõi "ảnh đã cuộn tới chưa" – WeakMap tự dọn khi vùng bị xoá. */
  const imageObservers = new WeakMap();

  /** Đường dẫn ảnh; "?v=phiên bản" đổi mỗi khi ảnh đổi nên trình duyệt không bao giờ hiện ảnh cũ. */
  function productImageUrl(productId, version) {
    return `/api/products/${encodeURIComponent(productId)}/image?v=${encodeURIComponent(version)}`;
  }

  /** Tải ảnh (có token) -> Promise<"blob:..."> dùng cho <img src>. Lỗi thì xoá khỏi bộ nhớ tạm để lần sau thử lại. */
  function loadProductImage(productId, version) {
    const url = productImageUrl(productId, version);
    if (!imageCache.has(url)) {
      const promise = Api.blob(url).then((b) => URL.createObjectURL(b));
      promise.catch(() => imageCache.delete(url));
      imageCache.set(url, promise);
    }
    return imageCache.get(url);
  }

  /**
   * HTML ô ảnh nhỏ (thumbnail) của một sản phẩm, bấm vào để xem ảnh lớn. Sản phẩm không có ảnh -> chuỗi rỗng.
   * Sau khi gắn HTML vào trang phải gọi Ui.hydrateProductImages(vùngChứa) để ảnh được tải.
   *
   * @param p    sản phẩm từ GET /api/products (cần id, name, imageVersion)
   * @param size 'sm' (bảng sản phẩm) | 'md' (thẻ bán hàng)
   */
  function productThumbHtml(p, size = 'md') {
    if (!p || p.imageVersion === null || p.imageVersion === undefined) return '';
    return `<button type="button" class="product-thumb product-thumb-${size}" data-zoom-product="${esc(p.id)}"
                    data-zoom-version="${esc(p.imageVersion)}" data-zoom-title="${esc(p.name)}"
                    title="Bấm để xem ảnh lớn" aria-label="Xem ảnh ${esc(p.name)}">
              <img alt="" data-product-image="${esc(p.id)}" data-image-version="${esc(p.imageVersion)}">
            </button>`;
  }

  /** Gắn ảnh thật vào một thẻ <img data-product-image>. */
  async function fillProductImage(img) {
    img.dataset.imageState = 'loading';
    try {
      img.src = await loadProductImage(img.dataset.productImage, img.dataset.imageVersion);
      img.dataset.imageState = 'done';
    } catch (err) {
      img.dataset.imageState = 'error';
      img.closest('.product-thumb')?.classList.add('is-broken');   // "?." = chỉ gọi tiếp nếu tìm thấy
    }
  }

  /**
   * Tải ảnh cho mọi <img data-product-image> trong vùng chứa – CHỈ khi ảnh sắp cuộn tới màn hình (IntersectionObserver),
   * để danh sách 200 sản phẩm không tải 200 ảnh cùng lúc.
   *
   * Ví dụ: elProductRows.innerHTML = ...; Ui.hydrateProductImages(elProductRows);
   */
  function hydrateProductImages(root) {
    if (!root) return;
    imageObservers.get(root)?.disconnect();   // danh sách vừa vẽ lại: bỏ theo dõi các ảnh cũ
    const imgs = root.querySelectorAll('img[data-product-image]:not([data-image-state])');
    if (imgs.length === 0) return;
    if (!('IntersectionObserver' in window)) {
      imgs.forEach(fillProductImage);
      return;
    }
    const observer = new IntersectionObserver((entries) => {
      entries.forEach((entry) => {
        if (!entry.isIntersecting) return;
        observer.unobserve(entry.target);
        fillProductImage(entry.target);
      });
    }, { rootMargin: '300px' });   // tải sớm khi ảnh còn cách màn hình 300px
    imgs.forEach((img) => {
      img.dataset.imageState = 'waiting';
      observer.observe(img);
    });
    imageObservers.set(root, observer);
  }

  /** Hộp xem ảnh lớn (tạo 1 lần, dùng chung). */
  function openImageViewer(productId, version, title) {
    let modalEl = document.getElementById('app-image-viewer');
    if (!modalEl) {
      modalEl = document.createElement('div');
      modalEl.id = 'app-image-viewer';
      modalEl.className = 'modal fade';
      modalEl.tabIndex = -1;
      modalEl.innerHTML = `
        <div class="modal-dialog modal-dialog-centered modal-lg modal-fullscreen-sm-down">
          <div class="modal-content">
            <div class="modal-header py-2">
              <h5 class="modal-title fw-bold" id="app-image-viewer-title"></h5>
              <button type="button" class="btn-close" data-bs-dismiss="modal" aria-label="Đóng"></button>
            </div>
            <div class="modal-body p-2 text-center image-viewer-body">
              <div class="text-muted py-5" id="app-image-viewer-status">Đang tải ảnh…</div>
              <img id="app-image-viewer-img" alt="" class="image-viewer-img d-none">
            </div>
          </div>
        </div>`;
      document.body.appendChild(modalEl);
    }
    const imgEl = document.getElementById('app-image-viewer-img');
    const statusEl = document.getElementById('app-image-viewer-status');
    document.getElementById('app-image-viewer-title').textContent = title || 'Ảnh sản phẩm';
    imgEl.alt = title || 'Ảnh sản phẩm';
    imgEl.classList.add('d-none');
    statusEl.textContent = 'Đang tải ảnh…';
    statusEl.classList.remove('d-none');
    bootstrap.Modal.getOrCreateInstance(modalEl).show();
    loadProductImage(productId, version)
      .then((src) => {
        imgEl.src = src;
        imgEl.classList.remove('d-none');
        statusEl.classList.add('d-none');
      })
      .catch((err) => {
        statusEl.textContent = err.status === 404 ? 'Sản phẩm này chưa có ảnh.' : errorMessage(err);
      });
  }

  // Bấm vào ô ảnh nhỏ ở BẤT KỲ trang nào -> mở ảnh lớn. Pha capture + stopPropagation: cú bấm KHÔNG lọt xuống
  // thẻ/dòng chứa ô ảnh (nếu không, bấm xem ảnh ở trang Bán hàng sẽ thêm luôn món vào giỏ).
  document.addEventListener('click', (e) => {
    const btn = e.target instanceof Element ? e.target.closest('[data-zoom-product]') : null;
    if (!btn) return;
    e.preventDefault();
    e.stopPropagation();
    openImageViewer(btn.dataset.zoomProduct, btn.dataset.zoomVersion, btn.dataset.zoomTitle);
  }, true);

  /**
   * (21/12/2026 – D25) Mở trang in hoá đơn của một đơn hàng trong thẻ (tab) mới.
   * Ví dụ: Ui.openInvoice(125) -> mở /invoice.html?id=125
   */
  function openInvoice(orderId) {
    const w = window.open(`/invoice.html?id=${encodeURIComponent(orderId)}`, '_blank');
    if (!w) toast('Trình duyệt đang chặn mở thẻ mới. Hãy cho phép cửa sổ bật lên (pop-up) cho trang này rồi bấm lại.', 'warning', 7000);
  }

  // ===== LỖI JS KHÔNG ĐƯỢC BẮT (ví dụ quên try/catch khi gọi API) =====
  // Trước đây: nút bấm "không phản hồi", người dùng không biết chuyện gì. Giờ: hiện thông báo lỗi.
  window.addEventListener('unhandledrejection', (e) => {
    const err = e.reason;
    if (err && err.message === 'Chưa đăng nhập') return;   // đang chuyển về trang đăng nhập
    toast(errorMessage(err), 'danger', 6000);
  });

  /** Tạo vùng chứa thông báo nổi Toast nếu chưa tồn tại. */
  function ensureToastContainer() {
    let el = document.getElementById('app-toast-container');
    if (!el) {
      el = document.createElement('div');
      el.id = 'app-toast-container';
      el.className = 'toast-container-app';
      document.body.appendChild(el);
    }
    return el;
  }

  /**
   * Hiện thông báo nổi bằng Bootstrap Toast (thay cho alert()).
   *
   * @param message nội dung tiếng Việt
   * @param type    'success' | 'danger' | 'warning' | 'info'
   * @param delayMs thời gian tự đóng (mặc định 3800ms)
   */
  function toast(message, type = 'info', delayMs = 3800) {
    const styleMap = {
      success: { cls: 'text-bg-success', icon: 'bi-check-circle-fill' },
      danger: { cls: 'text-bg-danger', icon: 'bi-exclamation-octagon-fill' },
      warning: { cls: 'text-bg-warning', icon: 'bi-exclamation-triangle-fill' },
      info: { cls: 'text-bg-primary', icon: 'bi-info-circle-fill' },
    };
    const cfg = styleMap[type] || styleMap.info;

    const container = ensureToastContainer();
    // (25/12/2026) Thông báo rất ngắn (kiểu "Đã thêm ...") chỉ giữ cái mới nhất. Trước đây bấm chọn nhanh nhiều món
    // thì chúng xếp chồng lên nhau, che mất giỏ hàng bên phải.
    const isQuick = delayMs <= 1500;
    if (isQuick) {
      container.querySelectorAll('[data-quick-toast]').forEach((old) => {
        const oldToast = bootstrap.Toast.getInstance(old);   // đối tượng Bootstrap đang giữ đồng hồ đếm giờ của thông báo cũ
        if (oldToast) oldToast.dispose();                    // tắt đồng hồ trước, rồi mới gỡ khỏi trang
        old.remove();
      });
    }
    const el = document.createElement('div');
    if (isQuick) el.setAttribute('data-quick-toast', '');
    el.className = `toast align-items-center ${cfg.cls} border-0 shadow`;
    el.setAttribute('role', 'alert');
    el.setAttribute('aria-live', 'assertive');
    el.setAttribute('aria-atomic', 'true');
    el.innerHTML = `
      <div class="d-flex">
        <div class="toast-body fw-semibold d-flex align-items-center gap-2">
          <i class="bi ${cfg.icon}"></i>
          <span>${esc(message)}</span>
        </div>
        <button type="button" class="btn-close ${type === 'warning' ? '' : 'btn-close-white'} me-2 m-auto"
                data-bs-dismiss="toast" aria-label="Đóng"></button>
      </div>`;
    container.appendChild(el);

    const instance = new bootstrap.Toast(el, { delay: delayMs });
    el.addEventListener('hidden.bs.toast', () => el.remove());
    instance.show();
  }

  /**
   * Đổi mã lỗi nghiệp vụ của backend (bảng mục 3.2) sang câu tiếng Việt dễ hiểu.
   *
   * @param err đối tượng Error từ Api.*
   */
  function errorMessage(err) {
    if (!err) return 'Có lỗi xảy ra, vui lòng thử lại.';
    switch (err.code) {
      case 'FORBIDDEN':
        return err.message || 'Bạn không có quyền thực hiện thao tác này.';
      case 'PIN_INVALID':
        return 'Mã PIN không đúng. Vui lòng kiểm tra lại.';
      case 'PIN_BLOCKED':   // câu của máy chủ có ghi còn phải chờ bao lâu (25/12/2026)
        return err.message || 'Sai PIN quá nhiều lần. Vui lòng thử lại sau.';
      case 'PIN_REQUIRED':
        return err.message || 'Tài khoản Chủ cửa hàng / Nhân viên bắt buộc phải có mã PIN (4–6 chữ số).';
      case 'WRONG_PASSWORD':
        return err.message || 'Mật khẩu hiện tại không đúng.';
      case 'PHONE_TAKEN':   // (refactor) đăng nhập bằng SĐT – thay USERNAME_TAKEN của bản gốc
        return err.message || 'Số điện thoại này đã được dùng cho tài khoản khác.';
      case 'SELLER_NAME_TAKEN':
        return err.message || 'Tên hiển thị này đã trùng với một người bán khác.';
      case 'ROLE_CHANGE_NOT_ALLOWED':
        return err.message || 'Chỉ được đổi vai trò giữa Chủ cửa hàng và Nhân viên.';
      case 'CANNOT_DEACTIVATE_SELF':
        return err.message || 'Không thể tự khoá tài khoản đang đăng nhập.';
      case 'LAST_ADMIN':
        return err.message || 'Không thể khoá quản trị viên cuối cùng của hệ thống.';
      case 'INVALID_DISCOUNT':
        return err.message || 'Giảm giá không được lớn hơn tổng tiền hàng.';
      case 'INVALID_PAYMENT':
        return err.message || 'Tiền khách trả không được lớn hơn tổng đơn.';
      case 'ORDER_CANCELLED':
        return err.message || 'Đơn hàng này đã bị huỷ, không thể thao tác thêm.';
      case 'NO_CHANGE':
        return err.message || 'Số thực tế trùng với số hệ thống, không có thay đổi.';
      case 'INVALID_RANGE':
        return err.message || 'Ngày kết thúc không được nhỏ hơn ngày bắt đầu.';
      case 'INVALID_LIMIT':
      case 'INVALID_DAYS':
        return err.message || 'Tham số số ngày / số lượng nằm ngoài giới hạn cho phép.';
      case 'DATA_CONFLICT':
        return err.message || 'Dữ liệu bị trùng (ví dụ tên nhóm hàng hoặc mã sản phẩm đã tồn tại).';
      case 'NOT_FOUND':
        return err.message || 'Không tìm thấy dữ liệu yêu cầu.';
      case 'NETWORK_ERROR':
        return err.message || 'Không kết nối được máy chủ. Kiểm tra mạng rồi thử lại.';
      case 'INTERNAL_ERROR':
        // Câu từ backend đã có mã lỗi (E-XXXXXX) để báo quản trị viên.
        return err.message || 'Lỗi hệ thống. Lỗi đã được ghi lại cho quản trị viên.';
      default:
        return err.message || 'Có lỗi xảy ra, vui lòng thử lại.';
    }
  }

  /** Xoá trạng thái lỗi đỏ trên toàn bộ ô nhập trong một form. */
  function clearFieldErrors(formEl) {
    if (!formEl) return;
    formEl.querySelectorAll('.is-invalid').forEach((el) => el.classList.remove('is-invalid'));
    formEl.querySelectorAll('.invalid-feedback[data-dynamic="true"]').forEach((el) => el.remove());
  }

  /**
   * Tô đỏ các ô nhập tương ứng khi backend trả về VALIDATION_ERROR.
   *
   * @param formEl  phần tử chứa form
   * @param details object { "tênTrường": "lý do" }
   */
  function applyValidationErrors(formEl, details) {
    if (!formEl || !details || typeof details !== 'object') return false;
    clearFieldErrors(formEl);
    let matched = false;
    for (const [field, msg] of Object.entries(details)) {
      const input = formEl.querySelector(`[name="${field}"], [data-field="${field}"]`);
      if (input) {
        matched = true;
        input.classList.add('is-invalid');
        const fb = document.createElement('div');
        fb.className = 'invalid-feedback';
        fb.dataset.dynamic = 'true';
        fb.textContent = String(msg);
        input.insertAdjacentElement('afterend', fb);
      }
    }
    return matched;
  }

  /**
   * Hộp thoại xác nhận dùng chung (thay confirm() của trình duyệt).
   *
   * Ví dụ: const ok = await Ui.confirmModal({ title: 'Xoá nhóm?', confirmText: 'Xoá' });
   *        if (!ok) return;   // người dùng bấm Quay lại, dấu × hoặc phím Esc
   *
   * Trả về Promise<boolean>: lời hứa sẽ có kết quả true / false SAU KHI hộp thoại đã đóng hẳn.
   *
   * Vì sao phải chờ đóng hẳn (sửa 26/12/2026): hộp thoại của Bootstrap đóng có hiệu ứng mờ dần khoảng 0,3 giây. Trong lúc đó mà gọi
   *   mở lại thì Bootstrap BỎ QUA lệnh mở. Huỷ đơn hỏi hai bước bằng chính hộp này, nên trước đây bấm xong bước 1 thì bước 2 không
   *   hiện ra và không huỷ được đơn.
   */
  function confirmModal(options) {
    const {
      title = 'Xác nhận',
      message = 'Bạn có chắc chắn muốn thực hiện thao tác này?',
      confirmText = 'Xác nhận',
      cancelText = 'Quay lại',
      confirmClass = 'btn-danger',
    } = options || {};

    return new Promise((resolve) => {
      let modalEl = document.getElementById('app-confirm-modal');
      if (!modalEl) {
        modalEl = document.createElement('div');
        modalEl.id = 'app-confirm-modal';
        modalEl.className = 'modal fade';
        modalEl.tabIndex = -1;
        modalEl.innerHTML = `
          <div class="modal-dialog modal-dialog-centered">
            <div class="modal-content">
              <div class="modal-header">
                <h5 class="modal-title fw-bold" id="app-confirm-title"></h5>
                <button type="button" class="btn-close" data-bs-dismiss="modal" aria-label="Đóng"></button>
              </div>
              <div class="modal-body" id="app-confirm-body" style="white-space: pre-line;"></div>
              <div class="modal-footer gap-2">
                <button type="button" class="btn btn-outline-secondary flex-fill" data-bs-dismiss="modal" id="app-confirm-cancel"></button>
                <button type="button" class="btn flex-fill" id="app-confirm-ok"></button>
              </div>
            </div>
          </div>`;
        document.body.appendChild(modalEl);
      }

      document.getElementById('app-confirm-title').textContent = title;
      document.getElementById('app-confirm-body').textContent = message;
      document.getElementById('app-confirm-cancel').textContent = cancelText;
      const okBtn = document.getElementById('app-confirm-ok');
      okBtn.textContent = confirmText;
      okBtn.className = `btn flex-fill ${confirmClass}`;

      const modal = bootstrap.Modal.getOrCreateInstance(modalEl);
      let decided = false;   // true = người dùng đã bấm nút đồng ý

      // Bấm đồng ý: chỉ ghi nhớ rồi cho hộp đóng. Kết quả trả ở onHidden bên dưới, khi hộp đã đóng xong.
      const onOk = () => {
        decided = true;
        modal.hide();
      };
      // Bấm Quay lại hoặc dấu × (hai nút này có data-bs-dismiss nên Bootstrap tự đóng hộp).
      const onDismiss = (e) => {
        if (e.target.closest('[data-bs-dismiss]')) decided = false;
      };
      // Hộp vừa mở xong. Nếu người dùng bấm đồng ý quá nhanh, lúc hộp còn đang hiện dần, thì lệnh đóng ở onOk bị bỏ qua -> đóng lại lần nữa.
      const onShown = () => {
        if (decided) modal.hide();
      };
      // Hộp đã đóng hẳn: gỡ các hàm nghe sự kiện (lần mở sau sẽ gắn cái mới) rồi mới trả kết quả.
      const onHidden = () => {
        okBtn.removeEventListener('click', onOk);
        modalEl.removeEventListener('click', onDismiss);
        modalEl.removeEventListener('shown.bs.modal', onShown);
        modalEl.removeEventListener('hidden.bs.modal', onHidden);
        resolve(decided);
      };

      okBtn.addEventListener('click', onOk);
      modalEl.addEventListener('click', onDismiss);
      modalEl.addEventListener('shown.bs.modal', onShown);
      modalEl.addEventListener('hidden.bs.modal', onHidden);
      modal.show();
    });
  }

  /**
   * Đổ danh sách người bán từ GET /api/sellers vào thẻ <select> (chỉ còn dùng cho bộ lọc trang Đơn hàng – mục 4.6).
   */
  async function initSellerFilterSelect(selectEl) {
    const sellers = await Api.get('/api/sellers');
    selectEl.innerHTML = '<option value="">Tất cả người bán</option>' +
      sellers.map((s) => `<option value="${s.id}">${esc(s.name)}</option>`).join('');
    return sellers;
  }

  /**
   * (25/12/2026) Sinh MÃ LẦN BẤM LƯU cho một giỏ hàng / một phiếu nhập, dạng UUID 36 ký tự.
   *
   * Ví dụ: newRequestId() -> "3f2a9c1e-7b1d-4c55-9a0e-1c2d3e4f5a6b"
   *
   * Dùng để làm gì: gửi kèm khi lưu. Lỡ mất mạng rồi bấm lưu lại thì mã vẫn như cũ -> máy chủ biết đơn này đã lưu,
   * không tạo đơn thứ hai (OrderService.create, bước 0).
   * Tại sao không dùng crypto.randomUUID() cho gọn? Hàm đó chỉ chạy khi trang mở bằng https:// hoặc localhost.
   * Ở nhà mở bằng http://192.168.x.x thì không có -> tự ghép từ crypto.getRandomValues (trang nào cũng có).
   */
  function newRequestId() {
    // Uint8Array(16): mảng 16 số, mỗi số từ 0 đến 255. getRandomValues đổ số ngẫu nhiên vào mảng đó.
    const b = crypto.getRandomValues(new Uint8Array(16));
    // Hai dòng dưới đánh dấu "UUID loại 4 – sinh ngẫu nhiên" theo đúng khuôn chung của UUID.
    b[6] = (b[6] & 0x0f) | 0x40;
    b[8] = (b[8] & 0x3f) | 0x80;
    // Mỗi số -> 2 ký tự hệ 16 (ví dụ 10 -> "0a"), nối lại thành 32 ký tự.
    const h = Array.from(b, (x) => x.toString(16).padStart(2, '0')).join('');
    // slice(a, b): cắt đoạn từ vị trí a tới trước vị trí b -> chèn dấu gạch nối vào đúng chỗ 8-4-4-4-12.
    return `${h.slice(0, 8)}-${h.slice(8, 12)}-${h.slice(12, 16)}-${h.slice(16, 20)}-${h.slice(20)}`;
  }

  /**
   * Chờ phiên đăng nhập (GET /api/auth/me) do layout.js tải xong.
   * Mọi trang chỉ cần gọi: const me = await Ui.ready();
   */
  function ready() {
    if (window.AppSessionReady) return window.AppSessionReady;
    return Api.get('/api/auth/me');
  }

  return {
    esc,
    toIsoDate,
    formatDateTime,
    parseMoney,
    parseQty,
    checkMoney,
    checkQty,
    formatMoneyInput,   // (21/12/2026) 80000 -> "80.000"
    setMoneyValue,      // (21/12/2026) đặt giá trị ô tiền đã chấm hàng nghìn
    moneyToWords,       // (21/12/2026) 80000 -> "Tám mươi nghìn đồng"
    productThumbHtml,   // (21/12/2026 – D24) ảnh sản phẩm
    hydrateProductImages,
    loadProductImage,
    openImageViewer,
    openInvoice,        // (21/12/2026 – D25) in hoá đơn
    newRequestId,       // (25/12/2026) mã lần bấm lưu, chống lưu trùng khi mất mạng
    setFieldError,
    toast,
    errorMessage,
    clearFieldErrors,
    applyValidationErrors,
    confirmModal,
    initSellerFilterSelect,
    ready,
    stockBadge: (s) => STOCK_BADGE[s] || esc(s),
    paymentMethodLabel: (m) => PAYMENT_METHOD_LABEL[m] || esc(m),
    paymentStatusLabel: (s) => PAYMENT_STATUS_LABEL[s] || esc(s),
    paymentStatusBadge: (s) => PAYMENT_STATUS_BADGE[s] || esc(s),
    orderStatusLabel: (s) => ORDER_STATUS_LABEL[s] || esc(s),
    orderStatusBadge: (s) => ORDER_STATUS_BADGE[s] || esc(s),
    movementTypeLabel: (t) => MOVEMENT_TYPE_LABEL[t] || esc(t),
    movementTypeBadge: (t) => MOVEMENT_TYPE_BADGE[t] || esc(t),
    roleLabel: (r) => ROLE_LABEL[r] || esc(r),
    roleBadge: (r) => ROLE_BADGE[r] || esc(r),
  };
})();
