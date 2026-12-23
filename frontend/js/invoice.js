/**
 * FILE: js/invoice.js (thêm 21/12/2026 – góp ý của chủ cửa hàng sau buổi demo, design/decisions.md D25)
 * THUỘC MODULE: Đơn hàng – in hoá đơn bán hàng.
 * AI GỌI NÓ: invoice.html (mở từ nút "In hóa đơn" ở trang Bán hàng và chi tiết đơn – Ui.openInvoice(id)).
 *
 * CÔNG DỤNG:
 * - Đọc đơn (GET /api/orders/{id}) và thông tin cửa hàng (GET /api/shop) rồi dựng hoá đơn theo bố cục hoá đơn giấy
 *   của cửa hàng: tên cửa hàng, dòng ngành hàng, ĐC, ĐT – HÓA ĐƠN BÁN HÀNG – khách hàng – bảng hàng – Tổng cộng –
 *   Bằng chữ – ngày tháng – chữ ký Khách hàng / Chủ cửa hàng.
 * - Nhiều khổ giấy (chưa biết máy in của cửa hàng): A4, A5 dọc / ngang, giấy cuộn 80 mm / 58 mm, hoặc tự nhập mm.
 *   Khổ "tờ" (A4, A5) tự kẻ thêm dòng trống cho đủ một trang giống mẫu giấy; khổ "cuộn" in gọn mỗi món 2 dòng.
 * - Tên / điện thoại / địa chỉ khách gõ tạm ở thanh công cụ để IN – KHÔNG gửi về máy chủ, không đổi đơn hàng.
 * - Ghi nhớ khổ giấy, cỡ chữ, các ô đánh dấu trên máy này (localStorage) để lần sau mở là đúng ngay.
 *
 * CÁCH ĐO ĐỂ "VỪA MỘT TRANG": 1 mm = 96 / 25,4 px (trình duyệt coi 1 inch = 96 px = 25,4 mm khi in).
 *   Vẽ hoá đơn chưa có dòng trống -> đo chiều cao -> đo thêm chiều cao 1 dòng -> số dòng trống = phần còn trống / chiều cao dòng.
 *   Hơi tràn trang (ví dụ A5 ngang) -> tự giảm cỡ chữ từng nấc 5 % (tối đa 25 %) cho vừa 1 trang; đơn quá dài thì để
 *   in nhiều trang (dòng tiêu đề bảng tự lặp lại ở đầu mỗi trang).
 */
(() => {
  const SETTINGS_KEY = 'qlbh_invoice_settings_v1';
  const MM_TO_PX = 96 / 25.4;
  /** Chừa thêm 3 mm phòng sai số làm tròn của trình duyệt / máy in (tránh tràn sang trang 2 chỉ vì vài px). */
  const SAFETY_MM = 3;

  /**
   * Các khổ giấy. w, h: rộng, cao (mm) – h = 0 nghĩa là giấy cuộn (cao theo nội dung).
   * pad: lề trong (mm). layout: 'full' = bảng có kẻ ô như mẫu giấy; 'roll' = gọn cho máy in nhiệt.
   * basePt: cỡ chữ gốc (pt) trước khi nhân tỷ lệ người dùng chọn.
   */
  const PAPERS = {
    A4: { label: 'A4 dọc (210 × 297 mm)', w: 210, h: 297, pad: 12, layout: 'full', basePt: 12 },
    A5: { label: 'A5 dọc (148 × 210 mm)', w: 148, h: 210, pad: 8, layout: 'full', basePt: 10 },
    A5L: { label: 'A5 ngang (210 × 148 mm)', w: 210, h: 148, pad: 8, layout: 'full', basePt: 10 },
    K80: { label: 'Giấy cuộn 80 mm (máy in nhiệt)', w: 80, h: 0, pad: 4, layout: 'roll', basePt: 9.5 },
    K58: { label: 'Giấy cuộn 58 mm (máy in nhiệt)', w: 58, h: 0, pad: 2.5, layout: 'roll', basePt: 8 },
    CUSTOM: { label: 'Tự nhập kích thước (mm)…' },
  };
  const SCALES = [80, 90, 100, 110, 120, 130];
  const DEFAULT_SETTINGS = { paper: 'A4', scale: 100, fill: true, numberEmpty: true, customW: 100, customH: 150 };

  let order = null;
  let shop = null;
  let settings = loadSettings();
  let renderTimer = null;

  // Tham chiếu DOM
  const elPaper = document.getElementById('opt-paper');
  const elCustomWrap = document.getElementById('opt-custom-wrap');
  const elCustomW = document.getElementById('opt-custom-w');
  const elCustomH = document.getElementById('opt-custom-h');
  const elScale = document.getElementById('opt-scale');
  const elFill = document.getElementById('opt-fill');
  const elNumber = document.getElementById('opt-number');
  const elCustName = document.getElementById('cust-name');
  const elCustPhone = document.getElementById('cust-phone');
  const elCustAddress = document.getElementById('cust-address');
  const elBtnPrint = document.getElementById('btn-print');
  const elAlerts = document.getElementById('tb-alerts');
  const elOrderCode = document.getElementById('tb-order-code');
  const elPreview = document.getElementById('inv-preview');
  const elSheet = document.getElementById('inv-sheet');
  const elPageStyle = document.getElementById('page-size-style');
  const elFitNote = document.getElementById('tb-fit-note');

  // ==================== CÀI ĐẶT (nhớ trên máy) ====================

  /** Đọc cài đặt đã lưu; lỗi / chưa có -> mặc định. "{ ...a, ...b }" = gộp 2 đối tượng, khoá của b đè lên a. */
  function loadSettings() {
    try {
      const saved = JSON.parse(localStorage.getItem(SETTINGS_KEY) || 'null');
      const merged = { ...DEFAULT_SETTINGS, ...(saved || {}) };
      if (!PAPERS[merged.paper]) merged.paper = DEFAULT_SETTINGS.paper;
      if (!SCALES.includes(Number(merged.scale))) merged.scale = 100;
      return merged;
    } catch (_) {
      return { ...DEFAULT_SETTINGS };
    }
  }

  function saveSettings() {
    try {
      localStorage.setItem(SETTINGS_KEY, JSON.stringify(settings));
    } catch (_) { /* trình duyệt chặn lưu trữ: chỉ mất phần "nhớ", vẫn in được */ }
  }

  /**
   * Khổ giấy đang chọn (đã tính sẵn cho khổ "Tự nhập").
   * Ví dụ: tự nhập 100 × 0 -> giấy cuộn rộng 100 mm, bố cục 'roll' (hẹp hơn 120 mm thì dùng bố cục gọn).
   */
  function currentPaper() {
    if (settings.paper !== 'CUSTOM') return PAPERS[settings.paper];
    const w = clamp(Number(settings.customW) || 100, 40, 420);
    const hRaw = Number(settings.customH) || 0;
    const h = hRaw === 0 ? 0 : clamp(hRaw, 60, 600);
    const layout = w >= 120 ? 'full' : 'roll';
    const basePt = layout === 'full' ? clamp(12 * w / 210, 9, 13) : clamp(9.5 * w / 80, 7.5, 10.5);
    return { label: 'Tự nhập', w, h, pad: w >= 120 ? 8 : 3, layout, basePt };
  }

  function clamp(v, min, max) {
    return Math.min(max, Math.max(min, v));
  }

  // ==================== DỰNG NỘI DUNG HOÁ ĐƠN ====================

  /** Chuỗi chấm "......" để ghi tay khi thiếu thông tin (giống dòng chấm trên hoá đơn giấy). */
  function dots(n = 30) {
    return '.'.repeat(n);
  }

  /** Dòng giới thiệu ngành hàng: cho phép nhiều dòng, ngăn bằng dấu "|" trong APP_SHOP_DESCRIPTION. */
  function descriptionLines() {
    const text = shop && shop.description ? String(shop.description) : '';
    return text.split(/\s*\|\s*|\\n|\n/).map((t) => t.trim()).filter(Boolean);
  }

  /** "Ngày 21 tháng 12 năm 2026" theo giờ máy (ngày tạo đơn). padStart(2, '0'): 5 -> "05". */
  function dateLine(isoStr) {
    const d = isoStr ? new Date(isoStr) : new Date();
    if (Number.isNaN(d.getTime())) return 'Ngày ...... tháng ...... năm ........';
    return `Ngày ${String(d.getDate()).padStart(2, '0')} tháng ${String(d.getMonth() + 1).padStart(2, '0')} năm ${d.getFullYear()}`;
  }

  /** Phần đầu: tên cửa hàng, dòng ngành hàng, địa chỉ, điện thoại. Chưa cấu hình -> dòng chấm. */
  function headerHtml() {
    const name = shop && shop.name ? Ui.esc(shop.name) : `CỬA HÀNG ${dots(28)}`;
    const desc = descriptionLines().map((t) => `<div class="inv-desc">${Ui.esc(t)}</div>`).join('');
    const address = shop && shop.address ? Ui.esc(shop.address) : dots(48);
    const phone = shop && shop.phone ? Ui.esc(shop.phone) : dots(32);
    return `
      <div class="inv-head">
        <div class="inv-shop">${name}</div>
        ${desc}
        <div class="inv-contact">ĐC: ${address}</div>
        <div class="inv-contact">ĐT: ${phone}</div>
      </div>
      <div class="inv-title">HÓA ĐƠN BÁN HÀNG</div>
      <div class="inv-no">Số: ${Ui.esc(order.code)}</div>`;
  }

  /** Các dòng khách hàng (Tên khách hàng, Địa chỉ, Điện thoại nếu có). */
  function customerHtml() {
    const name = elCustName.value.trim();
    const phone = elCustPhone.value.trim();
    const address = elCustAddress.value.trim();
    return `
      <div class="inv-line"><span class="lbl">Tên khách hàng:</span><span class="fill">${Ui.esc(name)}</span></div>
      <div class="inv-line"><span class="lbl">Địa chỉ:</span><span class="fill">${Ui.esc(address)}</span></div>
      ${phone ? `<div class="inv-line"><span class="lbl">Điện thoại:</span><span class="fill">${Ui.esc(phone)}</span></div>` : ''}`;
  }

  /** Dòng "Bằng chữ" + (nếu còn nợ) đã trả / còn nợ. */
  function wordsHtml() {
    const remaining = Number(order.remainingAmount || 0);
    const debt = order.status !== 'CANCELLED' && remaining > 0
      ? `<div class="inv-debt">Khách đã trả: <b>${Api.money(order.paidAmount)}</b> – Còn nợ: <b>${Api.money(remaining)}</b></div>`
      : '';
    return `
      <div class="inv-line inv-words"><span class="lbl">Bằng chữ:</span><span class="fill">${Ui.esc(Ui.moneyToWords(order.totalAmount))}</span></div>
      ${debt}`;
  }

  /** Ngày tháng + 2 ô chữ ký. */
  function footerHtml() {
    return `
      <div class="inv-date">${dateLine(order.orderDate)}</div>
      <div class="inv-sign">
        <div><b>Khách hàng</b><i>(Ký, ghi rõ họ tên)</i></div>
        <div><b>Chủ cửa hàng</b><i>(Ký, ghi rõ họ tên)</i></div>
      </div>
      ${order.status === 'CANCELLED' ? '<div class="inv-void">ĐÃ HUỶ</div>' : ''}`;
  }

  /** "2 cái", "45,5 m²" */
  function qtyText(it) {
    return `${Api.qty(it.quantity)} ${Ui.esc(it.unit || '')}`.trim();
  }

  /**
   * Bố cục "tờ" (A4, A5, tự nhập ≥ 120 mm): bảng kẻ ô STT | Tên hàng | Số lượng | Đơn giá | Thành tiền.
   * @param emptyRows số dòng trống kẻ thêm sau các món (để giống mẫu giấy)
   */
  function fullHtml(emptyRows) {
    const items = order.items || [];
    const rows = items.map((it, i) => `
      <tr>
        <td class="c-stt">${i + 1}</td>
        <td class="c-name">${Ui.esc(it.productName)}</td>
        <td class="c-qty">${qtyText(it)}</td>
        <td class="c-money">${Ui.formatMoneyInput(it.unitPrice)}</td>
        <td class="c-money">${Ui.formatMoneyInput(it.lineTotal)}</td>
      </tr>`);
    for (let k = 0; k < emptyRows; k += 1) {
      const no = settings.numberEmpty ? items.length + k + 1 : '';
      rows.push(`<tr class="r-empty"><td class="c-stt">${no}</td><td></td><td></td><td></td><td></td></tr>`);
    }
    const hasDiscount = Number(order.discountAmount) > 0;
    // Có giảm giá: thêm 2 dòng "Cộng tiền hàng", "Giảm giá" trước "Tổng cộng" để số liệu khớp với nhau.
    const totals = `
      ${hasDiscount ? `
        <tr><td colspan="4" class="t-label">Cộng tiền hàng</td><td class="c-money">${Ui.formatMoneyInput(order.subtotal)}</td></tr>
        <tr><td colspan="4" class="t-label">Giảm giá</td><td class="c-money">${Ui.formatMoneyInput(order.discountAmount)}</td></tr>` : ''}
      <tr class="t-total"><td colspan="4" class="t-label">Tổng cộng</td><td class="c-money">${Ui.formatMoneyInput(order.totalAmount)}</td></tr>`;
    // Dòng tổng nằm trong <tbody> thứ hai (KHÔNG dùng <tfoot>: tfoot sẽ bị in lặp lại ở cuối mỗi trang).
    return `
      <div class="inv">
        ${headerHtml()}
        ${customerHtml()}
        <table class="inv-table">
          <colgroup>
            <col style="width: 8%"><col style="width: 42%"><col style="width: 14%"><col style="width: 17%"><col style="width: 19%">
          </colgroup>
          <thead><tr><th>STT</th><th>Tên hàng</th><th>Số lượng</th><th>Đơn giá</th><th>Thành tiền</th></tr></thead>
          <tbody>${rows.join('')}</tbody>
          <tbody>${totals}</tbody>
        </table>
        ${wordsHtml()}
        ${footerHtml()}
      </div>`;
  }

  /** Bố cục "cuộn" (80 / 58 mm): mỗi món 2 dòng – tên; "SL × đơn giá ..... thành tiền". */
  function rollHtml() {
    const items = (order.items || []).map((it, i) => `
      <div class="ri-item">
        <div class="ri-name">${i + 1}. ${Ui.esc(it.productName)}</div>
        <div class="ri-row"><span>${qtyText(it)} × ${Ui.formatMoneyInput(it.unitPrice)}</span><span>${Ui.formatMoneyInput(it.lineTotal)}</span></div>
      </div>`).join('');
    const hasDiscount = Number(order.discountAmount) > 0;
    return `
      <div class="inv roll">
        ${headerHtml()}
        ${customerHtml()}
        <div class="inv-sep"></div>
        ${items}
        <div class="inv-sep"></div>
        ${hasDiscount ? `
          <div class="ri-row"><span>Cộng tiền hàng</span><span>${Ui.formatMoneyInput(order.subtotal)}</span></div>
          <div class="ri-row"><span>Giảm giá</span><span>${Ui.formatMoneyInput(order.discountAmount)}</span></div>` : ''}
        <div class="ri-row ri-total"><span>TỔNG CỘNG</span><span>${Ui.formatMoneyInput(order.totalAmount)}</span></div>
        ${wordsHtml()}
        ${footerHtml()}
      </div>`;
  }

  // ==================== VẼ + ĐO + ĐẶT KHỔ GIẤY ====================

  /** Ghi luật @page (khổ giấy khi in). margin: 0 -> trình duyệt không in đầu / chân trang; lề nằm trong tờ (padding). */
  function setPageSize(wMm, hMm) {
    elPageStyle.textContent = `@page { size: ${wMm}mm ${hMm}mm; margin: 0; }`;
  }

  /** Chiều cao (px) phần nội dung đang vẽ trong tờ. */
  function contentHeightPx() {
    const inv = elSheet.querySelector('.inv');
    return inv ? inv.getBoundingClientRect().height : 0;
  }

  /** Đặt cỡ chữ của tờ = cỡ gốc của khổ giấy × tỷ lệ (%). */
  function setFontScale(paper, scalePercent) {
    elSheet.style.setProperty('--inv-font', `${(paper.basePt * scalePercent / 100).toFixed(2)}pt`);
  }

  /** Vẽ lại toàn bộ hoá đơn theo cài đặt hiện tại. */
  function render() {
    if (!order) return;
    const paper = currentPaper();
    // Đo ở tỷ lệ xem trước 100 % (thu nhỏ để vừa màn hình làm SAU khi đo).
    elPreview.style.setProperty('--preview-zoom', '1');
    elSheet.style.width = `${paper.w}mm`;
    elSheet.style.padding = `${paper.pad}mm`;
    elSheet.style.minHeight = paper.h ? `${paper.h}mm` : '';
    setFontScale(paper, settings.scale);
    elFitNote.textContent = '';

    if (paper.layout === 'roll') {
      elSheet.innerHTML = rollHtml();
      // Giấy cuộn: trang cao đúng bằng nội dung (+ lề) -> máy in nhiệt cắt giấy ngay sau hoá đơn.
      const hMm = paper.h || Math.ceil(contentHeightPx() / MM_TO_PX + 2 * paper.pad + 2);
      setPageSize(paper.w, hMm);
    } else {
      elSheet.innerHTML = fullHtml(0);
      const availablePx = (paper.h - 2 * paper.pad - SAFETY_MM) * MM_TO_PX;
      if (paper.h && contentHeightPx() > availablePx) {
        // Hơi tràn trang: giảm cỡ chữ từng nấc 5 % (tối đa 25 %, không dưới 70 %) cho vừa 1 trang.
        let fittedScale = null;
        for (let s = settings.scale - 5; s >= Math.max(70, settings.scale - 25); s -= 5) {
          setFontScale(paper, s);
          if (contentHeightPx() <= availablePx) {
            fittedScale = s;
            break;
          }
        }
        if (fittedScale) {
          elFitNote.textContent = `Đã tự thu nhỏ chữ còn ${fittedScale} % để hoá đơn vừa 1 trang.`;
        } else {
          setFontScale(paper, settings.scale);   // vẫn không vừa (đơn quá dài) -> giữ cỡ chữ đã chọn, in nhiều trang
          elFitNote.textContent = 'Đơn dài hơn 1 trang: bảng sẽ in tiếp sang trang sau (dòng tiêu đề bảng tự lặp lại).';
        }
      }
      if (settings.fill && paper.h) {
        const baseHeight = contentHeightPx();
        if (baseHeight < availablePx) {
          elSheet.innerHTML = fullHtml(1);
          const rowHeight = contentHeightPx() - baseHeight;
          const rows = rowHeight > 0 ? Math.floor((availablePx - baseHeight) / rowHeight) : 0;
          elSheet.innerHTML = fullHtml(Math.max(0, rows));
        }
      }
      setPageSize(paper.w, paper.h);
    }
    fitPreviewToScreen(paper);
  }

  /** Điện thoại màn hình hẹp: thu nhỏ bản XEM TRƯỚC cho vừa bề ngang (không ảnh hưởng bản in). */
  function fitPreviewToScreen(paper) {
    const sheetPx = paper.w * MM_TO_PX;
    const availablePx = document.documentElement.clientWidth - 16;
    const zoom = sheetPx > availablePx ? Math.max(0.3, availablePx / sheetPx) : 1;
    elPreview.style.setProperty('--preview-zoom', zoom.toFixed(3));
  }

  /** Vẽ lại sau khi người dùng ngừng gõ 200 ms (tránh vẽ lại liên tục khi đang gõ địa chỉ). */
  function renderSoon() {
    clearTimeout(renderTimer);
    renderTimer = setTimeout(render, 200);
  }

  // ==================== THANH CÔNG CỤ ====================

  function fillToolbar() {
    elPaper.innerHTML = Object.entries(PAPERS)
      .map(([key, p]) => `<option value="${key}">${Ui.esc(p.label)}</option>`).join('');
    elScale.innerHTML = SCALES.map((s) => `<option value="${s}">${s} %</option>`).join('');
    elPaper.value = settings.paper;
    elScale.value = String(settings.scale);
    elFill.checked = Boolean(settings.fill);
    elNumber.checked = Boolean(settings.numberEmpty);
    elCustomW.value = String(settings.customW);
    elCustomH.value = String(settings.customH);
    syncToolbarState();
  }

  /** Ẩn / hiện ô "tự nhập" và các ô chỉ có nghĩa với khổ tờ (dòng trống). */
  function syncToolbarState() {
    elCustomWrap.classList.toggle('d-none', settings.paper !== 'CUSTOM');
    const paper = currentPaper();
    const isSheet = paper.layout === 'full' && paper.h > 0;
    elFill.disabled = !isSheet;
    elNumber.disabled = !isSheet || !settings.fill;
  }

  function addAlert(html, type = 'warning') {
    elAlerts.insertAdjacentHTML('beforeend', `<div class="alert alert-${type} py-2 mb-2 small">${html}</div>`);
  }

  function onSettingChanged() {
    settings.paper = elPaper.value;
    settings.scale = Number(elScale.value);
    settings.fill = elFill.checked;
    settings.numberEmpty = elNumber.checked;
    settings.customW = Number(String(elCustomW.value).replace(/\D/g, '')) || 0;
    settings.customH = Number(String(elCustomH.value).replace(/\D/g, '')) || 0;
    saveSettings();
    syncToolbarState();
    renderSoon();
  }

  [elPaper, elScale, elFill, elNumber].forEach((el) => el.addEventListener('change', onSettingChanged));
  [elCustomW, elCustomH].forEach((el) => el.addEventListener('input', onSettingChanged));
  [elCustName, elCustPhone, elCustAddress].forEach((el) => el.addEventListener('input', renderSoon));
  window.addEventListener('resize', () => { if (order) fitPreviewToScreen(currentPaper()); });

  elBtnPrint.addEventListener('click', () => {
    clearTimeout(renderTimer);
    render();          // chắc chắn bản in là bản mới nhất (vừa gõ địa chỉ xong bấm In ngay)
    window.print();
  });

  document.getElementById('btn-close').addEventListener('click', () => {
    window.close();
    // Trang không do nút "In hóa đơn" mở (ví dụ gõ thẳng địa chỉ) thì trình duyệt không cho đóng -> về trang Đơn hàng.
    setTimeout(() => { location.href = '/orders.html'; }, 300);
  });

  // ==================== KHỞI CHẠY ====================
  async function init() {
    fillToolbar();
    const id = new URLSearchParams(location.search).get('id');
    if (!id || !/^\d+$/.test(id)) {
      elSheet.innerHTML = '';
      addAlert('Thiếu mã đơn hàng. Hãy mở trang này bằng nút <strong>In hóa đơn</strong> ở trang Bán hàng hoặc Đơn hàng.', 'danger');
      return;
    }
    try {
      // Promise.all: gọi 2 API cùng lúc, đợi cả 2 xong.
      [order, shop] = await Promise.all([Api.get(`/api/orders/${id}`), Api.get('/api/shop')]);
    } catch (err) {
      elSheet.innerHTML = '';
      addAlert(Ui.esc(Ui.errorMessage(err)), 'danger');
      return;
    }
    document.title = `Hóa đơn ${order.code}`;
    elOrderCode.textContent = `– Đơn ${order.code}`;
    elCustName.value = order.customerName || '';
    elCustPhone.value = order.customerPhone || '';

    if (order.status === 'CANCELLED') {
      addAlert('Đơn này <strong>đã bị huỷ</strong> – hoá đơn in ra có chữ “ĐÃ HUỶ”.', 'danger');
    }
    if (!shop || !shop.name || !shop.address || !shop.phone) {
      addAlert('Chưa cấu hình đủ thông tin cửa hàng (tên, địa chỉ, điện thoại) nên phần đầu hoá đơn đang là dòng chấm để ghi tay. '
        + 'Người cài đặt điền các biến <code>APP_SHOP_NAME</code>, <code>APP_SHOP_DESCRIPTION</code>, <code>APP_SHOP_ADDRESS</code>, '
        + '<code>APP_SHOP_PHONE</code> (xem deploy/README.md).', 'info');
    }
    elBtnPrint.disabled = false;
    render();
  }

  init();
})();
