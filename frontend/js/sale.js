/**
 * FILE: frontend/js/sale.js
 * THUỘC MODULE: Bán hàng POS (màn hình index.html).
 * AI GỌI NÓ: frontend/index.html.
 *
 * CÔNG DỤNG (cập nhật D15 – mục 4.7, 5.1 & mục 7):
 * - Tìm kiếm sản phẩm nhanh theo tên/mã & lọc theo dải nút nhóm hàng (GET /api/products).
 * - Quản lý giỏ hàng (đơn nháp trên máy, lưu tạm localStorage).
 * - KHÔNG gửi sellerId trong POST /api/orders vì backend tự lấy người đang đăng nhập.
 * - (05/12/2026 – D22) Số lượng / đơn giá / giảm giá / tiền khách trả kiểm tra CHẶT (Ui.checkQty / checkMoney):
 *   gõ sai -> ô đỏ + câu lỗi ngay dưới ô, không gửi đơn. Trước đây "1.5" ở ô đơn giá âm thầm thành 15 đ,
 *   ô tiền khách trả gõ chữ âm thầm thành 0 (= "nợ toàn bộ").
 * - Lỗi sản phẩm đã ngừng kinh doanh (PRODUCT_INACTIVE) khi giỏ mở từ trước: báo tên món, tải lại danh sách.
 * - Xử lý 409 INSUFFICIENT_STOCK: hiện bảng Sản phẩm – Cần – Còn và cho phép "Vẫn bán" (allowNegativeStock: true).
 * - (21/12/2026 – góp ý của chủ cửa hàng sau buổi demo):
 *   + Thẻ sản phẩm có ẢNH (nếu chủ đã thêm ảnh) – bấm vào ảnh để xem to cho khách, KHÔNG thêm vào giỏ (D24).
 *   + Ô tiền (đơn giá, giảm giá, khách trả) tự chấm hàng nghìn; dòng chữ nhỏ bên dưới đọc số tiền bằng chữ (D26).
 *   + Lưu đơn xong có nút "In hóa đơn" ngay trên dải báo thành công (D25, trang invoice.html).
 * - (25/12/2026 – sửa sau rà soát, design/NHAT_KY_SUA_LOI.md):
 *   + Mỗi giỏ hàng có một MÃ LẦN BẤM LƯU (cartRequestId). Mất mạng rồi bấm lưu lại thì gửi đúng mã cũ, máy chủ không tạo đơn trùng.
 *   + Luôn gửi đơn giá ĐANG HIỆN trên màn hình, nên số tiền khách thấy = số tiền lưu, kể cả khi chủ vừa đổi giá niêm yết.
 *   + Giá niêm yết đổi trong lúc giỏ đang mở -> báo cho người bán biết (syncCartPrices), không tự đổi giá trong giỏ.
 */
(() => {
  const DRAFT_KEY = 'qlbh_sale_draft_v1';

  let currentMe = null;
  let selectedCatId = '';
  let searchResults = [];
  let cart = [];
  // Mã lần bấm lưu của giỏ hiện tại. Giữ nguyên qua mọi lần bấm lưu lại và cả khi F5; chỉ đổi khi bắt đầu giỏ mới.
  let cartRequestId = Ui.newRequestId();
  let pendingOrderPayload = null;
  let searchTimer = null;

  // Tham chiếu DOM
  const elSearchQ = document.getElementById('sale-search-q');
  const elCatChips = document.getElementById('sale-cat-chips');
  const elSearchStatus = document.getElementById('sale-search-status');
  const elSearchResults = document.getElementById('sale-search-results');

  const elCurrentSeller = document.getElementById('sale-current-seller');
  const elCartItems = document.getElementById('cart-items');
  const elCartCountBadge = document.getElementById('cart-count-badge');
  const elDiscount = document.getElementById('sale-discount');
  const elDiscountPreview = document.getElementById('sale-discount-preview');
  const elCustomerName = document.getElementById('sale-customer-name');
  const elCustomerPhone = document.getElementById('sale-customer-phone');
  const elNote = document.getElementById('sale-note');

  const elSubtotal = document.getElementById('summary-subtotal');
  const elSummaryDiscount = document.getElementById('summary-discount');
  const elTotal = document.getElementById('summary-total');
  const elMobileBarTotal = document.getElementById('mobile-bar-total');
  const elSuccessBanner = document.getElementById('order-success-banner');

  const paymentModal = new bootstrap.Modal(document.getElementById('paymentModal'));
  const elPayTotal = document.getElementById('pay-modal-total');
  const elPayMeta = document.getElementById('pay-modal-meta');
  const elPayPaid = document.getElementById('pay-paid-amount');
  const elPayPaidPreview = document.getElementById('pay-paid-preview');
  const elPayPaidError = document.getElementById('pay-paid-error');
  const elPayStatusBox = document.getElementById('pay-status-box');
  const elBtnSubmitOrder = document.getElementById('btn-submit-order');

  const shortageModal = new bootstrap.Modal(document.getElementById('shortageModal'));
  const elShortageRows = document.getElementById('shortage-rows');
  const elBtnForceSell = document.getElementById('btn-force-sell');

  /** Tính thành tiền 1 dòng hàng (làm tròn đồng giống backend). */
  function calcLineTotal(item) {
    return Math.round(Number(item.unitPrice || 0) * Number(item.quantity || 0));
  }

  /** Tính tổng tiền hàng, giảm giá và tổng thanh toán hiện tại của giỏ. */
  function calcTotals() {
    const subtotal = cart.reduce((sum, item) => sum + calcLineTotal(item), 0);
    const discount = Ui.parseMoney(elDiscount.value, 0);
    const total = Math.max(0, subtotal - discount);
    return { subtotal, discount, total };
  }

  /** Lưu tạm giỏ hàng vào localStorage để lỡ F5 trang không mất đơn đang gõ. */
  function saveDraft() {
    try {
      localStorage.setItem(DRAFT_KEY, JSON.stringify({
        cart,
        cartRequestId,   // lưu kèm: F5 sau khi mất mạng rồi bấm lưu lại vẫn là mã cũ -> không trùng đơn
        discount: Ui.parseMoney(elDiscount.value, 0),
        customerName: elCustomerName.value,
        customerPhone: elCustomerPhone.value,
        note: elNote.value,
      }));
    } catch (_) { /* Bỏ qua nếu trình duyệt hạn chế storage */ }
  }

  /** Khôi phục giỏ nháp khi vừa mở lại trang. */
  function restoreDraft() {
    try {
      const raw = localStorage.getItem(DRAFT_KEY);
      if (!raw) return;
      const data = JSON.parse(raw);
      if (Array.isArray(data.cart)) cart = data.cart;
      // Giỏ nháp lưu từ phiên bản cũ chưa có mã -> giữ mã vừa sinh lúc mở trang.
      if (data.cartRequestId) cartRequestId = data.cartRequestId;
      elDiscount.value = data.discount ? Ui.formatMoneyInput(data.discount) : '0';
      elCustomerName.value = data.customerName || '';
      elCustomerPhone.value = data.customerPhone || '';
      elNote.value = data.note || '';
    } catch (_) {
      localStorage.removeItem(DRAFT_KEY);
    }
  }

  /** Xoá sạch giỏ hàng nháp và bắt đầu giỏ mới (mã lần bấm lưu mới). */
  function resetDraft() {
    cart = [];
    cartRequestId = Ui.newRequestId();
    elDiscount.value = '0';
    elCustomerName.value = '';
    elCustomerPhone.value = '';
    elNote.value = '';
    elDiscount.classList.remove('is-invalid');
    localStorage.removeItem(DRAFT_KEY);
    renderCart();
  }

  /** Tải nhóm hàng để dựng dải nút lọc nhanh (chips) trên màn hình bán hàng. */
  async function loadCategories() {
    const cats = await Api.get('/api/categories');
    elCatChips.innerHTML = '<button type="button" class="category-chip active" data-cat-id="">Tất cả nhóm</button>' +
      cats.map((c) => `<button type="button" class="category-chip" data-cat-id="${c.id}">${Ui.esc(c.name)}</button>`).join('');
  }

  /** Gọi GET /api/products theo từ khoá và nhóm đang chọn. */
  async function searchProducts() {
    const params = new URLSearchParams();
    const q = elSearchQ.value.trim();
    if (q) params.set('q', q);
    if (selectedCatId) params.set('categoryId', selectedCatId);

    elSearchStatus.textContent = 'Đang tìm…';
    try {
      searchResults = await Api.get('/api/products' + (params.toString() ? '?' + params : ''));
      renderSearchResults();
      syncCartPrices();
    } catch (err) {
      elSearchStatus.textContent = 'Lỗi tải sản phẩm';
      Ui.toast(Ui.errorMessage(err), 'danger');
    }
  }

  /**
   * (25/12/2026) So giỏ hàng với danh sách sản phẩm vừa tải: cập nhật tồn, và BÁO nếu giá niêm yết vừa đổi.
   *
   * Ví dụ: ấm siêu tốc vào giỏ lúc giá 320.000 đ, sau đó chủ đổi giá thành 350.000 đ. Giỏ vẫn giữ 320.000 đ (giá đã báo khách),
   *        cạnh ô đơn giá hiện 350.000 đ gạch ngang, và có thông báo để người bán tự quyết định có sửa hay không.
   * Tại sao không tự đổi giá trong giỏ? Người bán có thể đã nói giá với khách rồi, tự đổi số tiền là nguy hiểm.
   */
  function syncCartPrices() {
    const changed = [];     // tên các món có giá niêm yết vừa đổi
    let needRender = false; // có gì khác trước thì mới vẽ lại giỏ
    for (const item of cart) {
      const p = searchResults.find((x) => x.id === item.productId);
      if (!p) continue;   // món này không nằm trong kết quả tìm đang hiện -> bỏ qua
      if (Number(p.stockQty) !== Number(item.stockQty)) {
        item.stockQty = Number(p.stockQty);
        item.stockStatus = p.stockStatus;
        needRender = true;
      }
      if (Number(p.salePrice) !== Number(item.listPrice)) {
        item.listPrice = Number(p.salePrice);
        needRender = true;
        // Đơn giá trong giỏ khác giá niêm yết mới thì mới cần báo.
        if (Number(item.unitPrice) !== item.listPrice) changed.push(`"${item.name}" (giá mới ${Api.money(item.listPrice)})`);
      }
    }
    // Đang gõ dở trong giỏ (con trỏ nằm ở một ô của giỏ) thì KHÔNG vẽ lại, vì vẽ lại sẽ mất chữ đang gõ.
    if (needRender && !elCartItems.contains(document.activeElement)) renderCart();
    if (needRender) saveDraft();
    if (changed.length > 0) {
      Ui.toast(`Giá niêm yết vừa đổi: ${changed.join(', ')}. Giỏ vẫn để giá cũ, sửa đơn giá nếu cần.`, 'warning', 9000);
    }
  }

  /** Vẽ thẻ sản phẩm tìm được (mỗi thẻ hiện rõ tên, giá, tồn kho & badge Còn / Sắp hết / Hết). */
  function renderSearchResults() {
    if (searchResults.length === 0) {
      elSearchStatus.textContent = '0 sản phẩm';
      elSearchResults.innerHTML = '<div class="col-12 text-center text-muted py-4">Không tìm thấy sản phẩm phù hợp.</div>';
      return;
    }

    elSearchStatus.textContent = `${searchResults.length} sản phẩm · Bấm để thêm vào đơn`;
    elSearchResults.innerHTML = searchResults.map((p) => {
      const statusCls = p.stockStatus === 'OUT' ? 'stock-out' : (p.stockStatus === 'LOW' ? 'stock-low' : '');
      const stockTextCls = p.stockStatus === 'OUT' ? 'text-danger fw-bold' : 'text-muted';
      const inCart = cart.find((c) => c.productId === p.id);
      return `
        <div class="col-12 col-sm-6">
          <div class="search-result-item h-100 d-flex flex-column justify-content-between ${statusCls}"
               role="button" tabindex="0" data-product-id="${p.id}">
            <div class="d-flex gap-2">
              ${Ui.productThumbHtml(p, 'md') /* (D24) ảnh nhỏ – sản phẩm không có ảnh thì chuỗi rỗng */}
              <div class="flex-grow-1 min-w-0">
                <div class="d-flex justify-content-between align-items-start gap-2 mb-1">
                  <div class="fw-bold lh-sm">${Ui.esc(p.name)}</div>
                  ${inCart ? `<span class="badge bg-primary rounded-pill flex-shrink-0">×${Api.qty(inCart.quantity)}</span>` : ''}
                </div>
                <div class="small text-muted mb-2">
                  ${p.code ? Ui.esc(p.code) + ' · ' : ''}${Ui.esc(p.categoryName)}
                </div>
              </div>
            </div>
            <div class="pt-2 border-top">
              <div class="d-flex justify-content-between align-items-center gap-2 mb-1">
                <span class="fs-5 fw-bold text-primary money">${Api.money(p.salePrice)}</span>
                ${Ui.stockBadge(p.stockStatus)}
              </div>
              <div class="d-flex justify-content-between align-items-center small">
                <span class="${stockTextCls}">Tồn: <strong>${Api.qty(p.stockQty)}</strong> ${Ui.esc(p.unit)}</span>
                <span class="text-success fw-bold"><i class="bi bi-plus-circle-fill me-1"></i>Thêm</span>
              </div>
            </div>
          </div>
        </div>`;
    }).join('');
    // (D24) Tải ảnh cho các thẻ vừa vẽ (chỉ ảnh sắp cuộn tới màn hình mới được tải).
    Ui.hydrateProductImages(elSearchResults);
  }

  /** Thêm sản phẩm vào giỏ; nếu đã có trong giỏ thì cộng thêm 1. */
  function addToCart(productId) {
    const product = searchResults.find((p) => p.id === productId);
    if (!product) return;

    elSuccessBanner.classList.add('d-none');
    const existing = cart.find((item) => item.productId === product.id);
    if (existing) {
      existing.quantity = Math.round((Number(existing.quantity) + 1) * 100) / 100;
      existing.stockQty = Number(product.stockQty);
      existing.stockStatus = product.stockStatus;
    } else {
      cart.push({
        productId: product.id,
        code: product.code || '',
        name: product.name,
        unit: product.unit,
        listPrice: Number(product.salePrice),
        unitPrice: Number(product.salePrice),
        quantity: 1,
        stockQty: Number(product.stockQty),
        stockStatus: product.stockStatus,
      });
    }

    renderCart();
    renderSearchResults();
    saveDraft();
    Ui.toast(`Đã thêm "${product.name}"`, 'info', 1400);
  }

  /** Vẽ giỏ hàng và cập nhật tổng tiền. */
  function renderCart() {
    elCartCountBadge.textContent = `${cart.length} món`;

    if (cart.length === 0) {
      elCartItems.innerHTML = `
        <div class="text-center text-muted py-4 border rounded-3 bg-light">
          <i class="bi bi-cart3 fs-2 d-block mb-1 opacity-50"></i>
          Chưa có món nào. Bấm vào sản phẩm để thêm vào đơn.
        </div>`;
    } else {
      elCartItems.innerHTML = cart.map((item, idx) => {
        const lineTotal = calcLineTotal(item);
        const overStock = item.stockQty !== undefined && Number(item.quantity) > Number(item.stockQty);
        const priceChanged = Number(item.unitPrice) !== Number(item.listPrice);
        return `
          <div class="border rounded-3 p-2 bg-white ${overStock ? 'border-danger bg-danger-subtle bg-opacity-10' : ''}">
            <div class="d-flex justify-content-between align-items-start gap-2 mb-2">
              <div class="min-w-0">
                <div class="fw-bold lh-sm">${Ui.esc(item.name)}</div>
                <div class="small text-muted">
                  Tồn: <strong>${Api.qty(item.stockQty)}</strong> ${Ui.esc(item.unit)}
                  ${overStock ? '<span class="text-danger fw-bold ms-1">(vượt tồn!)</span>' : ''}
                </div>
              </div>
              <button type="button" class="btn btn-outline-danger btn-sm flex-shrink-0"
                      data-action="remove" data-index="${idx}">
                <i class="bi bi-trash3"></i>
                <span>Xoá</span>
              </button>
            </div>

            <div class="row g-2 align-items-end">
              <div class="col-12 col-sm-6">
                <label class="small text-muted d-block mb-1">Số lượng (${Ui.esc(item.unit)})</label>
                <div class="qty-control">
                  <button type="button" class="btn btn-outline-secondary fw-bold" data-action="dec" data-index="${idx}">−</button>
                  <input type="text" inputmode="decimal" class="form-control fw-bold" data-action="qty" data-index="${idx}" value="${Number.isFinite(item.quantity) ? item.quantity : ''}">
                  <button type="button" class="btn btn-outline-secondary fw-bold" data-action="inc" data-index="${idx}">+</button>
                </div>
              </div>
              <div class="col-12 col-sm-6">
                <label class="small text-muted d-block mb-1">
                  Đơn giá (đ)
                  ${priceChanged ? `<span class="text-decoration-line-through ms-1">${Api.money(item.listPrice)}</span>` : ''}
                </label>
                <input type="text" inputmode="numeric" data-money class="form-control text-end fw-semibold"
                       data-action="price" data-index="${idx}" value="${Number.isFinite(item.unitPrice) ? Ui.formatMoneyInput(item.unitPrice) : ''}">
                <div class="form-text text-end money-words small" data-price-words="${idx}">${Number.isFinite(item.unitPrice) ? Ui.moneyToWords(item.unitPrice) : ''}</div>
              </div>
            </div>

            <div class="d-flex justify-content-between align-items-center mt-2 pt-2 border-top">
              <span class="small text-muted">Thành tiền:</span>
              <strong class="fs-5 text-primary money" data-line-total="${idx}">${Api.money(lineTotal)}</strong>
            </div>
          </div>`;
      }).join('');
    }

    updateSummaryDisplay();
  }

  /** Cập nhật số liệu tổng kết nhanh. */
  function updateSummaryDisplay() {
    const { subtotal, discount, total } = calcTotals();
    elDiscountPreview.textContent = Ui.moneyToWords(discount);   // (21/12/2026) số tiền bằng chữ
    elSubtotal.textContent = Api.money(subtotal);
    elSummaryDiscount.textContent = discount > 0 ? '− ' + Api.money(discount) : '0 đ';
    elTotal.textContent = Api.money(total);
    elMobileBarTotal.textContent = Api.money(total);
    elDiscount.classList.toggle('is-invalid', discount > subtotal && subtotal > 0);
  }

  /** Mở modal THANH TOÁN sau khi kiểm tra giỏ hợp lệ. */
  function openPaymentModal() {
    if (cart.length === 0) {
      Ui.toast('Giỏ hàng đang trống. Vui lòng chọn ít nhất 1 sản phẩm.', 'warning');
      return;
    }
    for (const item of cart) {
      // NaN = ô số lượng đang gõ sai (chữ, để trống, 3 chữ số lẻ như 0,125…). Lý do cụ thể đã có ở dòng đỏ dưới ô,
      // nên câu báo ở góc chỉ ghi quy tắc chung (26/12/2026: trước đây gõ 0,125 mà lại báo "phải lớn hơn 0").
      if (!Number.isFinite(item.quantity) || item.quantity <= 0) {
        Ui.toast(`Số lượng của "${item.name}" chưa đúng: phải lớn hơn 0, tối đa 2 chữ số sau dấu phẩy.`, 'warning');
        return;
      }
      if (!Number.isFinite(item.unitPrice) || item.unitPrice < 0) {
        Ui.toast(`Đơn giá của "${item.name}" chưa đúng: chỉ nhập chữ số, không có số lẻ.`, 'warning');
        return;
      }
    }

    // Giảm giá: kiểm tra chặt (không bắt buộc nhập).
    const discountCheck = Ui.checkMoney(elDiscount.value, 'Giảm giá', { required: false });
    if (discountCheck.error) {
      elDiscount.classList.add('is-invalid');
      Ui.toast(discountCheck.error, 'danger');
      elDiscount.focus();
      return;
    }

    const { subtotal, discount, total } = calcTotals();
    if (discount > subtotal) {
      elDiscount.classList.add('is-invalid');
      Ui.toast('Giảm giá không được lớn hơn tổng tiền hàng.', 'danger');
      elDiscount.focus();
      return;
    }

    elPayTotal.textContent = Api.money(total);
    const sellerLabel = currentMe ? currentMe.displayName : '';
    const cust = elCustomerName.value.trim();
    elPayMeta.textContent = `${cart.length} món · Người bán: ${sellerLabel}${cust ? ' · Khách: ' + cust : ''}`;

    document.getElementById('pay-method-cash').checked = true;
    Ui.setMoneyValue(elPayPaid, total);   // "1.500.000" – ô tự chấm hàng nghìn
    elPayPaid.classList.remove('is-invalid');
    elPayPaidError.textContent = '';

    updatePaymentStatusPreview();
    paymentModal.show();
  }

  /** Hiển thị trạng thái thanh toán trước khi gửi (Trả đủ / Đặt cọc – còn nợ / Nợ toàn bộ). */
  function updatePaymentStatusPreview() {
    const { total } = calcTotals();
    const raw = elPayPaid.value.trim();
    elPayPaid.classList.remove('is-invalid');
    elPayPaidError.textContent = '';

    // (25/12/2026) Ô để trống: KHÔNG tự hiểu là "trả đủ" như trước. Người bán xoá số cũ để gõ số mới (hoặc vì khách chưa trả),
    // rồi lỡ bấm Lưu thì đơn thành "đã trả đủ" và quán mất dấu khoản nợ. Bắt nhập rõ, hoặc bấm một trong hai nút cạnh ô.
    if (raw === '') {
      elPayPaidPreview.textContent = '';
      elPayStatusBox.className = 'alert alert-secondary fw-bold mb-0';
      elPayStatusBox.textContent = 'Chưa nhập số tiền khách trả.';
      return;
    }
    const paid = Ui.parseMoney(raw, 0);
    elPayPaidPreview.textContent = Ui.moneyToWords(paid);

    if (paid > total) {
      elPayPaid.classList.add('is-invalid');
      elPayPaidError.textContent = 'Tiền khách trả không được lớn hơn tổng đơn.';
      elPayStatusBox.className = 'alert alert-danger fw-bold mb-0';
      elPayStatusBox.textContent = `Tiền khách trả (${Api.money(paid)}) vượt tổng đơn (${Api.money(total)}).`;
      return;
    }
    if (paid === total) {
      elPayStatusBox.className = 'alert alert-success fw-bold mb-0';
      elPayStatusBox.textContent = 'Trạng thái: Trả đủ';
    } else if (paid === 0) {
      elPayStatusBox.className = 'alert alert-danger fw-bold mb-0';
      elPayStatusBox.textContent = `Trạng thái: Nợ toàn bộ (${Api.money(total)})`;
    } else {
      elPayStatusBox.className = 'alert alert-warning fw-bold mb-0';
      elPayStatusBox.textContent = `Trạng thái: Đặt cọc ${Api.money(paid)}, còn nợ ${Api.money(total - paid)}`;
    }
  }

  /**
   * Đóng gói body POST /api/orders (D15: KHÔNG gửi sellerId – backend tự lấy người đang đăng nhập).
   *
   * unitPrice: LUÔN gửi đơn giá đang hiện (25/12/2026). Trước đây chỉ gửi khi người bán tự sửa giá, còn lại máy chủ tự lấy
   *   giá niêm yết. Nếu chủ đổi giá đúng lúc giỏ đang mở thì đơn lưu theo giá mới, khác số tiền khách vừa trả.
   * clientRequestId: mã của giỏ này, bấm lưu lại bao nhiêu lần cũng chỉ thành một đơn.
   */
  function buildOrderPayload(allowNegativeStock = false) {
    const { total } = calcTotals();
    const methodEl = document.querySelector('input[name="paymentMethod"]:checked');
    const rawPaid = elPayPaid.value.trim();
    const paidAmount = rawPaid === '' ? null : Ui.parseMoney(rawPaid, total);

    return {
      customerName: elCustomerName.value.trim() || null,
      customerPhone: elCustomerPhone.value.trim() || null,
      paymentMethod: methodEl ? methodEl.value : 'CASH',
      discountAmount: Ui.parseMoney(elDiscount.value, 0),
      paidAmount,
      note: elNote.value.trim() || null,
      allowNegativeStock,
      items: cart.map((item) => ({
        productId: item.productId,
        quantity: Number(item.quantity),
        unitPrice: Number(item.unitPrice),
      })),
      clientRequestId: cartRequestId,
    };
  }

  /** Gửi POST /api/orders để lưu đơn và trừ kho trong cùng 1 transaction. */
  async function submitOrder(payload) {
    // Tiền khách trả: để trống hoặc gõ sai (chữ, số lẻ…) -> báo lỗi ngay dưới ô, không gửi.
    if (!payload.allowNegativeStock) {
      const isEmpty = elPayPaid.value.trim() === '';
      const paidCheck = Ui.checkMoney(elPayPaid.value, 'Tiền khách trả');
      if (paidCheck.error) {
        elPayPaid.classList.add('is-invalid');
        elPayPaidError.textContent = isEmpty
          ? 'Chưa nhập số tiền khách trả. Khách trả hết thì bấm "Trả đủ", chưa trả đồng nào thì bấm "Nợ hết (0 đ)".'
          : paidCheck.error;
        elPayPaid.focus();
        return;
      }
    }
    const { total } = calcTotals();
    if (payload.paidAmount !== null && payload.paidAmount > total) {
      updatePaymentStatusPreview();
      return;
    }

    elBtnSubmitOrder.disabled = true;
    elBtnForceSell.disabled = true;

    try {
      const order = await Api.post('/api/orders', payload);
      paymentModal.hide();
      shortageModal.hide();
      pendingOrderPayload = null;

      const debtText = Number(order.remainingAmount) > 0
        ? ` — Còn nợ: <strong class="text-danger">${Api.money(order.remainingAmount)}</strong>`
        : ' — Đã trả đủ';
      elSuccessBanner.innerHTML = `
        <div class="d-flex justify-content-between align-items-start gap-2">
          <div>
            <div class="fw-bold fs-5"><i class="bi bi-check-circle-fill me-2"></i>Đã lưu đơn ${Ui.esc(order.code)}</div>
            <div>Lúc ${Ui.formatDateTime(order.orderDate)} · Người bán: <strong>${Ui.esc(order.sellerName)}</strong> · Tổng: <strong>${Api.money(order.totalAmount)}</strong>${debtText}</div>
            <!-- (21/12/2026 – D25) In hoá đơn ngay sau khi lưu: mở invoice.html trong thẻ mới -->
            <button type="button" class="btn btn-light border fw-bold mt-2" data-print-order="${order.id}">
              <i class="bi bi-printer-fill"></i>
              <span>In hóa đơn</span>
            </button>
          </div>
          <button type="button" class="btn-close" aria-label="Đóng" data-close-banner></button>
        </div>`;
      elSuccessBanner.classList.remove('d-none');

      Ui.toast(`Đã lưu đơn ${order.code}`, 'success', 4200);
      resetDraft();
      await searchProducts();
      window.scrollTo({ top: 0, behavior: 'smooth' });
    } catch (err) {
      if (err.code === 'INSUFFICIENT_STOCK' && Array.isArray(err.details)) {
        pendingOrderPayload = payload;
        paymentModal.hide();
        elShortageRows.innerHTML = err.details.map((s) => `
          <tr>
            <td class="fw-semibold">${Ui.esc(s.productName)}</td>
            <td class="money fw-bold">${Api.qty(s.requested)}</td>
            <td class="money text-danger fw-bold">${Api.qty(s.available)}</td>
          </tr>`).join('');
        shortageModal.show();
      } else if (err.code === 'PRODUCT_INACTIVE') {
        // Món trong giỏ vừa bị ngừng kinh doanh (giỏ mở từ trước): báo tên món, tải lại danh sách để thấy.
        paymentModal.hide();
        Ui.toast(Ui.errorMessage(err), 'danger', 8000);
        await searchProducts();
      } else if (err.code === 'INVALID_PAYMENT') {
        elPayPaid.classList.add('is-invalid');
        elPayPaidError.textContent = Ui.errorMessage(err);
      } else if (err.code === 'INVALID_DISCOUNT') {
        paymentModal.hide();
        elDiscount.classList.add('is-invalid');
        Ui.toast(Ui.errorMessage(err), 'danger');
      } else if (err.code === 'VALIDATION_ERROR') {
        Ui.applyValidationErrors(document.getElementById('payment-form-body'), err.details);
        Ui.toast(Ui.errorMessage(err), 'danger');
      } else if (err.code === 'NETWORK_ERROR') {
        // Đứt mạng giữa chừng: KHÔNG biết máy chủ đã lưu hay chưa. Bấm lại an toàn vì vẫn gửi cùng một mã.
        Ui.toast('Mất kết nối khi đang lưu đơn. Kiểm tra mạng rồi bấm xác nhận lại – bấm lại không tạo thêm đơn trùng.', 'danger', 9000);
      } else if (err.code === 'ORDER_ALREADY_SAVED') {
        await handleAlreadySaved(err, payload);
      } else {
        Ui.toast(Ui.errorMessage(err), 'danger');
      }
    } finally {
      elBtnSubmitOrder.disabled = false;
      elBtnForceSell.disabled = false;
    }
  }

  /**
   * (25/12/2026) Lần bấm trước đơn ĐÃ lưu (chỉ là điện thoại không nhận được trả lời), nhưng sau đó giỏ lại bị sửa.
   * Máy không tự đoán được nên hỏi người bán:
   *   - "Đây là đơn khác" -> đổi mã, gửi lại giỏ hiện tại thành một đơn mới;
   *   - "Để tôi xem lại"  -> giữ nguyên giỏ, người bán mở trang Đơn hàng để kiểm tra đơn đã lưu.
   */
  async function handleAlreadySaved(err, payload) {
    paymentModal.hide();
    shortageModal.hide();
    const saveAsNew = await Ui.confirmModal({
      title: 'Đơn trước đã được lưu',
      message: `${Ui.errorMessage(err)}\n\nNếu chỉ sửa đơn cũ thì đừng lưu thêm, hãy mở trang Đơn hàng để xem lại đơn đó trước.`,
      confirmText: 'Đây là đơn khác, lưu thêm',
      cancelText: 'Để tôi xem lại',
      confirmClass: 'btn-warning',
    });
    if (!saveAsNew) return;
    cartRequestId = Ui.newRequestId();
    saveDraft();
    // "...payload": chép toàn bộ các trường của payload cũ, chỉ thay clientRequestId bằng mã mới.
    await submitOrder({ ...payload, clientRequestId: cartRequestId });
  }

  /** Hỏi xác nhận rồi huỷ giỏ nháp (KHÔNG gọi API). */
  async function handleCancelDraft() {
    if (cart.length === 0) {
      Ui.toast('Giỏ hàng đang trống.', 'info', 1800);
      return;
    }
    const ok = await Ui.confirmModal({
      title: 'Huỷ đơn nháp?',
      message: `Bạn chắc chắn muốn xoá toàn bộ ${cart.length} món trong giỏ hiện tại?`,
      confirmText: 'Xoá giỏ hàng',
      cancelText: 'Giữ lại',
      confirmClass: 'btn-danger',
    });
    if (ok) {
      resetDraft();
      renderSearchResults();
      Ui.toast('Đã huỷ đơn nháp.', 'info', 2200);
    }
  }

  // ==================== GẮN SỰ KIỆN ====================

  elSearchQ.addEventListener('input', () => {
    clearTimeout(searchTimer);
    searchTimer = setTimeout(searchProducts, 250);
  });

  elCatChips.addEventListener('click', (e) => {
    const chip = e.target.closest('[data-cat-id]');
    if (!chip) return;
    selectedCatId = chip.dataset.catId;
    elCatChips.querySelectorAll('.category-chip').forEach((b) => {
      b.classList.toggle('active', b === chip);
    });
    searchProducts();
  });

  elSearchResults.addEventListener('click', (e) => {
    const card = e.target.closest('[data-product-id]');
    if (card) addToCart(Number(card.dataset.productId));
  });
  elSearchResults.addEventListener('keydown', (e) => {
    if (e.key !== 'Enter' && e.key !== ' ') return;
    // Đang đứng ở nút xem ảnh: để nút tự mở ảnh (ui.js), không thêm món vào giỏ.
    if (e.target.closest('[data-zoom-product]')) return;
    const card = e.target.closest('[data-product-id]');
    if (card) {
      e.preventDefault();
      addToCart(Number(card.dataset.productId));
    }
  });

  elCartItems.addEventListener('click', (e) => {
    const btn = e.target.closest('button[data-action]');
    if (!btn) return;
    const idx = Number(btn.dataset.index);
    const item = cart[idx];
    if (!item) return;

    if (btn.dataset.action === 'remove') {
      cart.splice(idx, 1);
    } else if (btn.dataset.action === 'inc') {
      item.quantity = Math.round((Number(item.quantity) + 1) * 100) / 100;
    } else if (btn.dataset.action === 'dec') {
      if (Number(item.quantity) <= 1) cart.splice(idx, 1);
      else item.quantity = Math.round((Number(item.quantity) - 1) * 100) / 100;
    }
    renderCart();
    renderSearchResults();
    saveDraft();
  });

  elCartItems.addEventListener('input', (e) => {
    const input = e.target.closest('input[data-action]');
    if (!input) return;
    const idx = Number(input.dataset.index);
    const item = cart[idx];
    if (!item) return;

    // Kiểm tra chặt ngay khi gõ: sai thì ô đỏ + câu lỗi; giá trị NaN để bước "Thanh toán" chặn lại.
    if (input.dataset.action === 'qty') {
      const r = Ui.checkQty(input.value, 'Số lượng');
      Ui.setFieldError(input, r.error);
      item.quantity = r.error ? NaN : r.value;
    } else if (input.dataset.action === 'price') {
      const r = Ui.checkMoney(input.value, 'Đơn giá');
      Ui.setFieldError(input, r.error);
      item.unitPrice = r.error ? NaN : r.value;
      // (21/12/2026) Dòng chữ nhỏ dưới ô đơn giá: số tiền bằng chữ.
      const wordsEl = elCartItems.querySelector(`[data-price-words="${idx}"]`);
      if (wordsEl) wordsEl.textContent = r.error ? '' : Ui.moneyToWords(r.value);
    }

    const lineEl = elCartItems.querySelector(`[data-line-total="${idx}"]`);
    if (lineEl) lineEl.textContent = Api.money(calcLineTotal(item));
    updateSummaryDisplay();
    saveDraft();
  });

  elCartItems.addEventListener('change', (e) => {
    const changed = e.target.closest('input[data-action]');
    // Ô đang sai thì KHÔNG vẽ lại giỏ (vẽ lại sẽ hiện "NaN" và mất câu báo lỗi) – để người dùng sửa.
    if (changed && changed.classList.contains('is-invalid')) return;
    if (changed) {
      renderCart();
      renderSearchResults();
      saveDraft();
    }
  });

  elDiscount.addEventListener('input', () => { updateSummaryDisplay(); saveDraft(); });
  [elCustomerName, elCustomerPhone, elNote].forEach((el) => el.addEventListener('input', saveDraft));

  document.getElementById('btn-cancel-draft').addEventListener('click', handleCancelDraft);
  document.getElementById('btn-cancel-draft-desktop').addEventListener('click', handleCancelDraft);
  document.getElementById('btn-open-payment-desktop').addEventListener('click', openPaymentModal);
  document.getElementById('btn-open-payment-mobile').addEventListener('click', openPaymentModal);

  elPayPaid.addEventListener('input', updatePaymentStatusPreview);
  document.getElementById('btn-pay-full').addEventListener('click', () => {
    Ui.setMoneyValue(elPayPaid, calcTotals().total);
    updatePaymentStatusPreview();
  });
  // (21/12/2026 – D25) Nút "In hóa đơn" và nút × trên dải báo lưu đơn thành công.
  elSuccessBanner.addEventListener('click', (e) => {
    const btn = e.target.closest('[data-print-order]');
    if (btn) Ui.openInvoice(Number(btn.dataset.printOrder));
    if (e.target.closest('[data-close-banner]')) elSuccessBanner.classList.add('d-none');
  });
  document.getElementById('btn-pay-zero').addEventListener('click', () => {
    elPayPaid.value = '0';
    updatePaymentStatusPreview();
  });
  elBtnSubmitOrder.addEventListener('click', () => submitOrder(buildOrderPayload(false)));
  elBtnForceSell.addEventListener('click', () => {
    if (pendingOrderPayload) submitOrder({ ...pendingOrderPayload, allowNegativeStock: true });
  });

  // ==================== KHỞI CHẠY ====================
  async function init() {
    currentMe = await Ui.ready();
    if (currentMe.role === 'ADMIN') return; // layout.js tự chuyển sang /admin.html

    elCurrentSeller.textContent = `${currentMe.displayName} (${Ui.roleLabel(currentMe.role)})`;
    restoreDraft();
    renderCart();

    try {
      await Promise.all([loadCategories(), searchProducts()]);
    } catch (err) {
      Ui.toast(Ui.errorMessage(err), 'danger');
    }
  }

  init();
})();
