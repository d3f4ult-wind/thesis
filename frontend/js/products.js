/**
 * FILE: frontend/js/products.js
 * THUỘC MODULE: Danh mục (Sản phẩm, Nhóm hàng, Nhà phân phối).
 * AI GỌI NÓ: frontend/products.html.
 *
 * CÔNG DỤNG (cập nhật phân quyền D15 – mục 4.3, 4.4, 4.5, 5.5 & mục 7):
 * - OWNER: đầy đủ tìm kiếm, thêm, sửa, ngừng kinh doanh sản phẩm; thêm/sửa/ẩn nhóm hàng & NPP; xem giá nhập.
 * - STAFF: chỉ xem và tìm kiếm; mọi nút thêm/sửa/ẩn và cột giá nhập được ẩn (backend cũng chặn 403).
 *
 * (05/12/2026 – rà soát "kịch bản xấu", D22/D23):
 * - Nhóm hàng / NPP đã ẩn mà sản phẩm vẫn đang gắn: ô chọn trong form sửa vẫn hiện "(đã ẩn)" để lưu KHÔNG làm
 *   mất liên kết (trước đây ô bị trống -> lưu là xoá NPP khỏi sản phẩm).
 * - Công tắc "Hiện cả mục đã ẩn": hiện sản phẩm ngừng kinh doanh, nhóm / NPP đã ẩn kèm nút "Khôi phục".
 * - Giá / số lượng kiểm tra chặt (Ui.checkMoney / Ui.checkQty): gõ chữ -> báo lỗi đúng ô, không âm thầm thành 0.
 * - Ẩn nhóm còn sản phẩm: backend chặn (CATEGORY_IN_USE) và báo rõ số sản phẩm; ẩn NPP: báo số sản phẩm vẫn giữ NPP.
 *
 * (21/12/2026 – góp ý của chủ cửa hàng sau buổi demo):
 * - GIÁ NHẬP bị che (••••••) ở bảng sản phẩm, bấm "Hiện" mới thấy và tự che lại sau 30 giây; trong form sửa, ô giá nhập
 *   bị làm nhoè cho đến khi bấm vào ô hoặc bấm "Hiện" (D26). Giá bán vẫn hiện bình thường.
 * - ẢNH SẢN PHẨM (không bắt buộc, D24): chọn / chụp ảnh -> trình duyệt thu nhỏ (cạnh dài tối đa 1280px, JPEG, < 1 MB)
 *   -> bấm "Lưu sản phẩm" thì lưu sản phẩm trước rồi mới gửi ảnh (POST /api/products/{id}/image) hoặc xoá ảnh
 *   (DELETE .../image). Ảnh lỗi KHÔNG làm mất thông tin sản phẩm vừa lưu – chỉ báo để chủ thử lại.
 * - Ô giá tự chấm hàng nghìn; dòng chữ nhỏ dưới ô đọc số tiền bằng chữ (D26).
 * - (25/12/2026) Bấm sửa sản phẩm thì tải lại sản phẩm mới nhất từ máy chủ rồi mới mở form; lúc lưu gửi kèm hai giá đã thấy
 *   lúc mở form, để không ghi đè giá mà người khác (hoặc phiếu nhập) vừa đổi. Xem design/NHAT_KY_SUA_LOI.md, lỗi số 5.
 */
(() => {
  let isOwner = false;
  let products = [];
  let categories = [];      // TẤT CẢ nhóm hàng (kể cả đã ẩn – trường active)
  let suppliers = [];       // TẤT CẢ nhà phân phối (kể cả đã ngừng hợp tác)
  let showHidden = false;   // công tắc "Hiện cả mục đã ẩn" (chỉ CHỦ)
  let searchTimer = null;
  // Giá bán / giá nhập lúc MỞ form sửa (null khi thêm mới) – gửi lại cho máy chủ để kiểm tra có ai vừa đổi giá không.
  let editBase = null;

  const elQ = document.getElementById('q');
  const elFilterCat = document.getElementById('category');
  const elProductRows = document.getElementById('product-rows');
  const elProductCards = document.getElementById('product-cards');
  const elBadgeProduct = document.getElementById('badge-product-count');
  const elBadgeCategory = document.getElementById('badge-category-count');
  const elBadgeSupplier = document.getElementById('badge-supplier-count');

  const productModal = new bootstrap.Modal(document.getElementById('productModal'));
  const elProductForm = document.getElementById('product-form');
  const elProdId = document.getElementById('prod-id');
  const elProdName = document.getElementById('prod-name');
  const elProdCode = document.getElementById('prod-code');
  const elProdCategory = document.getElementById('prod-category');
  const elProdSupplier = document.getElementById('prod-supplier');
  const elProdUnit = document.getElementById('prod-unit');
  const elProdSalePrice = document.getElementById('prod-sale-price');
  const elProdCostPrice = document.getElementById('prod-cost-price');
  const elProdSalePreview = document.getElementById('prod-sale-preview');
  const elProdCostPreview = document.getElementById('prod-cost-preview');
  const elProdThreshold = document.getElementById('prod-threshold');
  const elProdInitialStock = document.getElementById('prod-initial-stock');
  const elProdInitialWrap = document.getElementById('prod-initial-stock-wrap');
  const elProdCurrentWrap = document.getElementById('prod-current-stock-wrap');
  const elProdCurrentText = document.getElementById('prod-current-stock-text');
  const elBtnDeleteProduct = document.getElementById('btn-delete-product');
  // (21/12/2026) Che giá nhập + ảnh sản phẩm
  const elProductTable = document.getElementById('product-table');
  const elBtnToggleCost = document.getElementById('btn-toggle-cost');
  const elBtnPeekCost = document.getElementById('btn-peek-cost');
  const elImagePreview = document.getElementById('prod-image-preview');
  const elImageEmpty = document.getElementById('prod-image-empty');
  const elImageFile = document.getElementById('prod-image-file');
  const elImageHint = document.getElementById('prod-image-hint');
  const elBtnPickImageText = document.getElementById('btn-pick-image-text');
  const elBtnRemoveImage = document.getElementById('btn-remove-image');
  const elBtnUndoImage = document.getElementById('btn-undo-image');

  const categoryModal = new bootstrap.Modal(document.getElementById('categoryModal'));
  const elCategoryList = document.getElementById('category-list');
  const elCategoryForm = document.getElementById('category-form');
  const elCatId = document.getElementById('cat-id');
  const elCatName = document.getElementById('cat-name');

  const supplierModal = new bootstrap.Modal(document.getElementById('supplierModal'));
  const elSupplierRows = document.getElementById('supplier-rows');
  const elSupplierCards = document.getElementById('supplier-cards');
  const elSupplierForm = document.getElementById('supplier-form');
  const elSupId = document.getElementById('sup-id');
  const elSupName = document.getElementById('sup-name');
  const elSupPhone = document.getElementById('sup-phone');
  const elSupAddress = document.getElementById('sup-address');
  const elSupNote = document.getElementById('sup-note');
  const elShowHidden = document.getElementById('show-hidden');

  /** Nhãn "Đã ẩn" nhỏ cạnh tên. */
  const hiddenBadge = (text = 'Đã ẩn') => `<span class="badge badge-hidden ms-1">${text}</span>`;

  /** Danh sách đang dùng (active) – cho ô chọn trong form và bộ lọc. */
  const activeOnly = (list) => list.filter((x) => x.active !== false);

  /** Danh sách để HIỂN THỊ ở tab: đang dùng, hoặc tất cả khi bật công tắc. */
  const visibleList = (list) => (showHidden ? list : activeOnly(list));

  // ==================== 1. NHÓM HÀNG ====================
  async function loadCategories() {
    // Lấy cả nhóm đã ẩn để: (1) form sửa sản phẩm hiện đúng nhóm cũ, (2) khôi phục khi bật công tắc.
    categories = await Api.get('/api/categories?includeInactive=true');
    const active = activeOnly(categories);
    elBadgeCategory.textContent = String(active.length);

    const prevFilter = elFilterCat.value;
    elFilterCat.innerHTML = '<option value="">Tất cả nhóm hàng</option>' +
      visibleList(categories).map((c) => `<option value="${c.id}">${Ui.esc(c.name)}${c.active === false ? ' (đã ẩn)' : ''}</option>`).join('');
    if (categories.some((c) => String(c.id) === prevFilter)) elFilterCat.value = prevFilter;

    fillCategorySelect(null);

    renderCategories();
  }

  /**
   * Đổ ô chọn nhóm hàng trong form sản phẩm: các nhóm đang dùng
   * + nhóm hiện tại của sản phẩm nếu nhóm đó đã bị ẩn (để lưu không bị mất / không bị đổi nhóm).
   */
  function fillCategorySelect(currentId) {
    const list = activeOnly(categories);
    const current = categories.find((c) => c.id === currentId);
    if (current && current.active === false) list.push(current);
    elProdCategory.innerHTML = list.length === 0
      ? '<option value="">-- Chưa có nhóm hàng --</option>'
      : list.map((c) => `<option value="${c.id}">${Ui.esc(c.name)}${c.active === false ? ' (đã ẩn)' : ''}</option>`).join('');
  }

  function renderCategories() {
    const list = visibleList(categories);
    if (list.length === 0) {
      elCategoryList.innerHTML = '<div class="text-center text-muted py-4 bg-white border rounded-3">Chưa có nhóm hàng nào.</div>';
      return;
    }
    elCategoryList.innerHTML = list.map((c) => {
      const hidden = c.active === false;
      let actions = '';
      if (isOwner && hidden) {
        actions = `<button type="button" class="btn btn-outline-success btn-sm" data-cat-restore="${c.id}">Khôi phục</button>`;
      } else if (isOwner) {
        actions = `
              <button type="button" class="btn btn-outline-primary btn-sm" data-cat-edit="${c.id}">Sửa</button>
              <button type="button" class="btn btn-outline-danger btn-sm" data-cat-del="${c.id}">Ẩn nhóm</button>`;
      }
      return `
      <div class="card ${hidden ? 'is-hidden-item' : ''}">
        <div class="card-body py-2 px-3 d-flex justify-content-between align-items-center flex-wrap gap-2">
          <div class="fw-bold d-flex align-items-center gap-2">
            <i class="bi bi-tag-fill text-primary"></i>
            <span>${Ui.esc(c.name)}</span>${hidden ? hiddenBadge() : ''}
          </div>
          ${actions ? `<div class="d-flex gap-2">${actions}</div>` : ''}
        </div>
      </div>`;
    }).join('');
  }

  function openCategoryModal(cat = null) {
    if (!isOwner) return;
    Ui.clearFieldErrors(elCategoryForm);
    elCatId.value = cat ? String(cat.id) : '';
    elCatName.value = cat ? cat.name : '';
    document.getElementById('categoryModalTitle').textContent = cat ? 'Sửa nhóm hàng' : 'Thêm nhóm hàng';
    categoryModal.show();
    setTimeout(() => elCatName.focus(), 180);
  }

  async function saveCategory(e) {
    e.preventDefault();
    Ui.clearFieldErrors(elCategoryForm);
    const id = elCatId.value;
    const name = elCatName.value.trim();
    if (!name) {
      Ui.applyValidationErrors(elCategoryForm, { name: 'Vui lòng nhập tên nhóm hàng.' });
      return;
    }
    const btn = document.getElementById('btn-save-category');
    btn.disabled = true;
    try {
      if (id) {
        await Api.put(`/api/categories/${id}`, { name });
        Ui.toast('Đã cập nhật nhóm hàng.', 'success');
      } else {
        await Api.post('/api/categories', { name });
        Ui.toast('Đã thêm nhóm hàng mới.', 'success');
      }
      categoryModal.hide();
      await loadCategories();
      await searchProducts();
    } catch (err) {
      if (err.code === 'VALIDATION_ERROR') Ui.applyValidationErrors(elCategoryForm, err.details);
      Ui.toast(Ui.errorMessage(err), 'danger');
    } finally {
      btn.disabled = false;
    }
  }

  async function deleteCategory(id) {
    const cat = categories.find((c) => c.id === id);
    if (!cat || !isOwner) return;
    const ok = await Ui.confirmModal({
      title: 'Ẩn nhóm hàng?',
      message: `Bạn chắc chắn muốn ẩn nhóm hàng "${cat.name}"?\n`
        + 'Chỉ ẩn được khi nhóm KHÔNG còn sản phẩm đang kinh doanh. Dữ liệu cũ vẫn được giữ, có thể khôi phục.',
      confirmText: 'Ẩn nhóm hàng',
      confirmClass: 'btn-danger',
    });
    if (!ok) return;
    try {
      await Api.del(`/api/categories/${id}`);
      Ui.toast(`Đã ẩn nhóm "${cat.name}".`, 'success');
      await loadCategories();
    } catch (err) {
      // CATEGORY_IN_USE: backend báo rõ "còn N sản phẩm đang kinh doanh…" -> hiện lâu hơn để kịp đọc.
      Ui.toast(Ui.errorMessage(err), 'danger', err.code === 'CATEGORY_IN_USE' ? 8000 : undefined);
    }
  }

  /** Khôi phục nhóm hàng đã ẩn (POST /api/categories/{id}/restore). */
  async function restoreCategory(id) {
    try {
      const cat = await Api.post(`/api/categories/${id}/restore`);
      Ui.toast(`Đã khôi phục nhóm "${cat.name}".`, 'success');
      await loadCategories();
    } catch (err) {
      Ui.toast(Ui.errorMessage(err), 'danger');
    }
  }

  // ==================== 2. NHÀ PHÂN PHỐI ====================
  async function loadSuppliers() {
    suppliers = await Api.get('/api/suppliers?includeInactive=true');
    elBadgeSupplier.textContent = String(activeOnly(suppliers).length);
    fillSupplierSelect(null);
    renderSuppliers();
  }

  /**
   * Đổ ô chọn NPP trong form sản phẩm: các NPP đang hợp tác
   * + NPP hiện tại của sản phẩm nếu đã ngừng hợp tác (giữ nguyên khi lưu – xem đầu file).
   */
  function fillSupplierSelect(currentId) {
    const list = activeOnly(suppliers);
    const current = suppliers.find((s) => s.id === currentId);
    if (current && current.active === false) list.push(current);
    elProdSupplier.innerHTML = '<option value="">-- Không chọn --</option>' +
      list.map((s) => `<option value="${s.id}">${Ui.esc(s.name)}${s.active === false ? ' (ngừng hợp tác)' : ''}</option>`).join('');
  }

  /** Nút thao tác cho một NPP: đang hợp tác -> Sửa / Ẩn; đã ngừng -> Khôi phục. */
  function supplierActions(s, extraCls = '') {
    if (s.active === false) {
      return `<button type="button" class="btn btn-outline-success btn-sm ${extraCls}" data-sup-restore="${s.id}">Khôi phục</button>`;
    }
    return `<button type="button" class="btn btn-outline-primary btn-sm me-1 ${extraCls}" data-sup-edit="${s.id}">Sửa</button>
          <button type="button" class="btn btn-outline-danger btn-sm ${extraCls}" data-sup-del="${s.id}">Ẩn</button>`;
  }

  function renderSuppliers() {
    const list = visibleList(suppliers);
    if (list.length === 0) {
      elSupplierRows.innerHTML = '<tr><td colspan="5" class="text-center py-4 text-muted">Chưa có nhà phân phối nào.</td></tr>';
      elSupplierCards.innerHTML = '<div class="text-center py-4 text-muted bg-white border rounded-3">Chưa có nhà phân phối nào.</div>';
      return;
    }
    elSupplierRows.innerHTML = list.map((s) => `
      <tr class="${s.active === false ? 'is-hidden-item' : ''}">
        <td class="fw-bold">${Ui.esc(s.name)}${s.active === false ? hiddenBadge('Ngừng hợp tác') : ''}</td>
        <td>${Ui.esc(s.phone || '-')}</td>
        <td>${Ui.esc(s.address || '-')}</td>
        <td class="small text-muted">${Ui.esc(s.note || '-')}</td>
        <td class="text-end text-nowrap owner-only-col">
          ${supplierActions(s)}
        </td>
      </tr>`).join('');

    elSupplierCards.innerHTML = list.map((s) => `
      <div class="mobile-card ${s.active === false ? 'is-hidden-item' : ''}">
        <div class="fw-bold mb-1">${Ui.esc(s.name)}${s.active === false ? hiddenBadge('Ngừng hợp tác') : ''}</div>
        ${s.phone ? `<div class="small">SĐT: <strong>${Ui.esc(s.phone)}</strong></div>` : ''}
        ${s.address ? `<div class="small text-muted">Địa chỉ: ${Ui.esc(s.address)}</div>` : ''}
        ${s.note ? `<div class="small text-muted">Ghi chú: ${Ui.esc(s.note)}</div>` : ''}
        ${isOwner ? `
          <div class="d-flex gap-2 mt-2 pt-2 border-top">
            ${supplierActions(s, 'flex-fill')}
          </div>` : ''}
      </div>`).join('');
  }

  function openSupplierModal(sup = null) {
    if (!isOwner) return;
    Ui.clearFieldErrors(elSupplierForm);
    elSupId.value = sup ? String(sup.id) : '';
    elSupName.value = sup ? sup.name : '';
    elSupPhone.value = sup ? (sup.phone || '') : '';
    elSupAddress.value = sup ? (sup.address || '') : '';
    elSupNote.value = sup ? (sup.note || '') : '';
    document.getElementById('supplierModalTitle').textContent = sup ? 'Sửa nhà phân phối' : 'Thêm nhà phân phối';
    supplierModal.show();
    setTimeout(() => elSupName.focus(), 180);
  }

  async function saveSupplier(e) {
    e.preventDefault();
    Ui.clearFieldErrors(elSupplierForm);
    const id = elSupId.value;
    const body = {
      name: elSupName.value.trim(),
      phone: elSupPhone.value.trim() || null,
      address: elSupAddress.value.trim() || null,
      note: elSupNote.value.trim() || null,
    };
    if (!body.name) {
      Ui.applyValidationErrors(elSupplierForm, { name: 'Vui lòng nhập tên nhà phân phối.' });
      return;
    }
    const btn = document.getElementById('btn-save-supplier');
    btn.disabled = true;
    try {
      if (id) {
        await Api.put(`/api/suppliers/${id}`, body);
        Ui.toast('Đã cập nhật nhà phân phối.', 'success');
      } else {
        await Api.post('/api/suppliers', body);
        Ui.toast('Đã thêm nhà phân phối mới.', 'success');
      }
      supplierModal.hide();
      await loadSuppliers();
    } catch (err) {
      if (err.code === 'VALIDATION_ERROR') Ui.applyValidationErrors(elSupplierForm, err.details);
      Ui.toast(Ui.errorMessage(err), 'danger');
    } finally {
      btn.disabled = false;
    }
  }

  async function deleteSupplier(id) {
    const sup = suppliers.find((s) => s.id === id);
    if (!sup || !isOwner) return;
    const ok = await Ui.confirmModal({
      title: 'Ngừng hợp tác với nhà phân phối?',
      message: `Ẩn nhà phân phối "${sup.name}"?\n\n`
        + '• Sản phẩm đang gắn NPP này VẪN GIỮ tên NPP và vẫn bán bình thường.\n'
        + '• Không chọn được NPP này cho sản phẩm mới hoặc phiếu nhập mới.\n'
        + '• Có thể khôi phục lại sau.',
      confirmText: 'Ẩn nhà phân phối',
      confirmClass: 'btn-danger',
    });
    if (!ok) return;
    try {
      const res = await Api.del(`/api/suppliers/${id}`);
      const count = res && res.productCount ? res.productCount : 0;
      Ui.toast(count > 0
        ? `Đã ẩn "${sup.name}". ${count} sản phẩm vẫn giữ tên NPP này.`
        : `Đã ẩn "${sup.name}".`, 'success', 5000);
      await loadSuppliers();
      await searchProducts();
    } catch (err) {
      Ui.toast(Ui.errorMessage(err), 'danger');
    }
  }

  /** Hợp tác lại với NPP đã ngừng (POST /api/suppliers/{id}/restore). */
  async function restoreSupplier(id) {
    try {
      const sup = await Api.post(`/api/suppliers/${id}/restore`);
      Ui.toast(`Đã khôi phục nhà phân phối "${sup.name}".`, 'success');
      await loadSuppliers();
      await searchProducts();
    } catch (err) {
      Ui.toast(Ui.errorMessage(err), 'danger');
    }
  }

  // ==================== 3. SẢN PHẨM ====================
  async function searchProducts() {
    const params = new URLSearchParams();
    const q = elQ.value.trim();
    const categoryId = elFilterCat.value;
    if (q) params.set('q', q);
    if (categoryId) params.set('categoryId', categoryId);
    if (showHidden) params.set('includeInactive', 'true');

    try {
      products = await Api.get('/api/products' + (params.toString() ? '?' + params : ''));
      elBadgeProduct.textContent = String(products.length);
      renderProducts();
    } catch (err) {
      Ui.toast(Ui.errorMessage(err), 'danger');
    }
  }

  function renderProducts() {
    if (products.length === 0) {
      elProductRows.innerHTML = '<tr><td colspan="7" class="text-center py-4 text-muted">Không tìm thấy sản phẩm nào.</td></tr>';
      elProductCards.innerHTML = '<div class="text-center py-4 text-muted bg-white border rounded-3">Không tìm thấy sản phẩm nào.</div>';
      return;
    }

    elProductRows.innerHTML = products.map((p) => `
      <tr class="${isOwner ? 'clickable-row' : ''} ${p.active === false ? 'is-hidden-item' : ''}" ${isOwner ? `data-prod-edit="${p.id}"` : ''}>
        <td>
          <div class="d-flex align-items-center gap-2">
            ${Ui.productThumbHtml(p, 'sm') /* (D24) ảnh nhỏ, bấm để xem to – không mở form sửa */}
            <div class="min-w-0">
              <div class="fw-bold">${Ui.esc(p.name)}${p.active === false ? hiddenBadge('Ngừng kinh doanh') : ''}</div>
              <div class="small text-muted">
                ${p.code ? Ui.esc(p.code) : 'Chưa có mã'}${supplierText(p)}
              </div>
              ${restoreButton(p)}
            </div>
          </div>
        </td>
        <td>${Ui.esc(p.categoryName)}${p.categoryActive === false ? ' <span class="small text-muted">(nhóm đã ẩn)</span>' : ''}</td>
        <td>${Ui.esc(p.unit)}</td>
        <td class="money fw-bold text-primary">${Api.money(p.salePrice)}</td>
        <td class="money text-muted owner-only-col cost-cell">
          <button type="button" class="btn-cost-one" aria-pressed="false"
                  data-cost-one="${p.id /* (26/12/2026) bấm: chỉ hiện giá nhập của RIÊNG sản phẩm này – xem toggleOneCost() */}"
                  title="Bấm để xem / che riêng giá nhập của sản phẩm này" aria-label="Xem giá nhập của ${Ui.esc(p.name)}">
            <span class="cost-mask">••••••<i class="bi bi-eye"></i></span><span class="cost-value">${Api.money(p.costPrice)}</span>
          </button>
        </td>
        <td class="money fw-bold">${Api.qty(p.stockQty)}</td>
        <td>${Ui.stockBadge(p.stockStatus)}</td>
      </tr>`).join('');

    elProductCards.innerHTML = products.map((p) => {
      const cardCls = p.stockStatus === 'OUT' ? 'row-out' : (p.stockStatus === 'LOW' ? 'row-low' : '');
      return `
        <div class="mobile-card ${cardCls} ${isOwner ? 'clickable-row' : ''} ${p.active === false ? 'is-hidden-item' : ''}" ${isOwner ? `data-prod-edit="${p.id}"` : ''}>
          <div class="d-flex justify-content-between align-items-start gap-2">
            <div class="d-flex gap-2 min-w-0">
              ${Ui.productThumbHtml(p, 'md')}
              <div class="min-w-0">
                <div class="fw-bold">${Ui.esc(p.name)}${p.active === false ? hiddenBadge('Ngừng kinh doanh') : ''}</div>
                ${restoreButton(p)}
                <div class="small text-muted">${Ui.esc(p.categoryName)} · ĐVT: ${Ui.esc(p.unit)}</div>
              </div>
            </div>
            <div class="text-end flex-shrink-0">
              <div class="fw-bold text-primary money">${Api.money(p.salePrice)}</div>
              ${Ui.stockBadge(p.stockStatus)}
            </div>
          </div>
          <div class="d-flex justify-content-between align-items-center mt-2 pt-2 border-top small">
            <span>Tồn kho: <strong>${Api.qty(p.stockQty)}</strong> ${Ui.esc(p.unit)}</span>
            ${isOwner ? '<span class="text-primary fw-semibold">Bấm để sửa ›</span>' : ''}
          </div>
        </div>`;
    }).join('');
    // (D24) Tải ảnh nhỏ cho bảng (máy tính) và thẻ (điện thoại) – vùng đang bị ẩn thì ảnh chưa tải.
    Ui.hydrateProductImages(elProductRows);
    Ui.hydrateProductImages(elProductCards);
  }

  // ==================== (21/12/2026 – D26) CHE GIÁ NHẬP ====================
  // Chủ cửa hàng: "giá nhập phải được ẩn đi (có nút hiện lên) vì đề phòng khách hàng tò mò nhìn lén".
  // Che bằng giao diện (khách đứng cạnh không đọc được); NHÂN VIÊN thì không bao giờ thấy cột này (CSS role-staff).
  //
  // Có HAI cách xem (cách 2 thêm ngày 26/12/2026):
  //   1. Nút "Hiện hết" trên đầu cột: hiện giá nhập của MỌI sản phẩm. Dùng lúc quầy vắng khách, cần so nhiều món.
  //   2. Bấm vào ô "••••••" của một dòng: chỉ hiện sản phẩm đó. Dùng lúc khách đang đứng cạnh hỏi bớt giá, chủ chỉ cần liếc
  //      giá nhập của đúng một món, không để lộ giá các món khác.
  // Cả hai cách đều tự che lại sau 30 giây, hoặc khi rời trang.
  const COST_AUTO_HIDE_MS = 30000;   // hiện xong 30 giây thì tự che lại
  let costHideTimer = null;          // đồng hồ của cách 1 (cả cột)
  let costOneTimer = null;           // đồng hồ của cách 2 (một dòng)

  /** Hiện (true) / che (false) cả cột Giá nhập trong bảng sản phẩm. */
  function setCostRevealed(revealed) {
    clearTimeout(costHideTimer);
    hideOneCost();   // đổi sang xem cả cột (hoặc che cả cột) thì bỏ trạng thái "đang xem riêng một dòng"
    elProductTable.classList.toggle('cost-revealed', revealed);
    elBtnToggleCost.setAttribute('aria-pressed', String(revealed));
    elBtnToggleCost.innerHTML = revealed
      ? '<i class="bi bi-eye-slash"></i><span>Che hết</span>'
      : '<i class="bi bi-eye"></i><span>Hiện hết</span>';
    if (revealed) costHideTimer = setTimeout(() => setCostRevealed(false), COST_AUTO_HIDE_MS);
  }

  /** Che lại ô đang được xem riêng (nếu có). Gọi thừa cũng không sao. */
  function hideOneCost() {
    clearTimeout(costOneTimer);
    const opened = elProductRows.querySelector('.btn-cost-one.is-open');
    if (!opened) return;
    opened.classList.remove('is-open');
    opened.setAttribute('aria-pressed', 'false');
  }

  /**
   * Bấm vào ô giá nhập của MỘT dòng: đang che thì hiện, đang hiện thì che lại.
   *
   * Mỗi lúc chỉ hiện một dòng: bấm sang dòng khác thì dòng trước tự che. Ví dụ đang xem giá nhập của ấm siêu tốc (272.000 đ),
   * bấm sang nồi cơm thì ấm siêu tốc lại thành "••••••".
   */
  function toggleOneCost(btn) {
    const wasOpen = btn.classList.contains('is-open');
    hideOneCost();
    if (wasOpen) return;   // bấm lần hai vào chính ô đó -> chỉ che lại
    btn.classList.add('is-open');
    btn.setAttribute('aria-pressed', 'true');
    costOneTimer = setTimeout(hideOneCost, COST_AUTO_HIDE_MS);
  }

  /**
   * Trạng thái ô Giá nhập trong form sửa:
   * 'hidden' = đang nhoè | 'shown' = đã bấm nút Hiện | 'focus' = tạm hiện vì đang gõ trong ô (rời ô thì nhoè lại).
   */
  let costPeek = 'hidden';

  function applyCostPeek() {
    const masked = costPeek === 'hidden';
    elProdCostPrice.classList.toggle('peek-masked', masked);
    elProdCostPreview.classList.toggle('peek-masked', masked);
    elBtnPeekCost.setAttribute('aria-pressed', String(!masked));
    elBtnPeekCost.innerHTML = masked
      ? '<i class="bi bi-eye"></i><span>Hiện</span>'
      : '<i class="bi bi-eye-slash"></i><span>Che</span>';
  }

  // ==================== (21/12/2026 – D24) ẢNH SẢN PHẨM TRONG FORM ====================
  const IMAGE_MAX_BYTES = 1024 * 1024;              // khớp backend: ProductImageService.MAX_BYTES (1 MB)
  const IMAGE_SOURCE_MAX_BYTES = 25 * 1024 * 1024;  // ảnh gốc trên 25 MB: từ chối luôn (máy yếu xử lý rất lâu)
  // Các mức thử khi thu nhỏ: [cạnh dài nhất (px), chất lượng JPEG 0–1]. Ảnh điện thoại thường đạt ngay mức đầu (~200–400 KB).
  const IMAGE_STEPS = [[1280, 0.82], [1280, 0.7], [960, 0.7], [720, 0.62]];

  /**
   * Ảnh trong form:
   * - current: ảnh đang có trên máy chủ { id, version } hoặc null
   * - pendingBlob / pendingUrl: ảnh MỚI đã thu nhỏ, chờ bấm Lưu (pendingUrl là đường dẫn tạm "blob:" để xem trước)
   * - remove: true = chủ đã bấm "Bỏ ảnh" -> xoá ảnh trên máy chủ khi bấm Lưu
   */
  let imageForm = { current: null, pendingBlob: null, pendingUrl: null, remove: false };

  /** Vẽ một ảnh (đã giải mã) lên canvas với cạnh dài tối đa maxSide rồi xuất JPEG. Trả về Promise<Blob>. */
  function drawToJpeg(img, maxSide, quality) {
    const scale = Math.min(1, maxSide / Math.max(img.naturalWidth, img.naturalHeight));
    const w = Math.max(1, Math.round(img.naturalWidth * scale));
    const h = Math.max(1, Math.round(img.naturalHeight * scale));
    const canvas = document.createElement('canvas');
    canvas.width = w;
    canvas.height = h;
    const ctx = canvas.getContext('2d');
    ctx.fillStyle = '#ffffff';     // nền trắng: ảnh PNG trong suốt đổi sang JPEG không bị nền đen
    ctx.fillRect(0, 0, w, h);
    ctx.drawImage(img, 0, 0, w, h);
    return new Promise((resolve) => canvas.toBlob(resolve, 'image/jpeg', quality));
  }

  /**
   * Thu nhỏ ảnh người dùng chọn xuống dưới 1 MB (JPEG). Ảnh chụp điện thoại 4–8 MB thường còn khoảng 200–400 KB.
   * Trình duyệt hiện nay tự xoay ảnh theo hướng chụp (thông tin EXIF) khi giải mã, nên ảnh không bị nằm ngang.
   *
   * @param file  đối tượng File từ <input type="file">
   * @returns Promise<Blob> ảnh JPEG đã thu nhỏ
   * @throws Error với câu tiếng Việt: không phải ảnh / ảnh gốc quá lớn / không đọc được (ví dụ HEIC trên Windows)
   */
  function compressImage(file) {
    return new Promise((resolve, reject) => {
      if (!file.type.startsWith('image/')) {
        reject(new Error('File này không phải ảnh. Hãy chọn ảnh JPG hoặc PNG.'));
        return;
      }
      if (file.size > IMAGE_SOURCE_MAX_BYTES) {
        reject(new Error('Ảnh gốc quá lớn (trên 25 MB). Hãy chọn ảnh khác.'));
        return;
      }
      const srcUrl = URL.createObjectURL(file);
      const img = new Image();   // thẻ <img> tạo bằng JS, không gắn vào trang – chỉ để trình duyệt giải mã ảnh
      img.onload = async () => {
        URL.revokeObjectURL(srcUrl);   // giải phóng đường dẫn tạm của ảnh gốc
        try {
          for (const [side, quality] of IMAGE_STEPS) {
            const blob = await drawToJpeg(img, side, quality);
            if (blob && blob.size <= IMAGE_MAX_BYTES) {
              resolve(blob);
              return;
            }
          }
          reject(new Error('Không thu nhỏ được ảnh xuống dưới 1 MB. Hãy chọn ảnh khác.'));
        } catch (err) {
          reject(err);
        }
      };
      img.onerror = () => {
        URL.revokeObjectURL(srcUrl);
        reject(new Error('Không đọc được ảnh này (có thể là định dạng HEIC của iPhone). Hãy chọn ảnh JPG hoặc PNG.'));
      };
      img.src = srcUrl;
    });
  }

  /** Vẽ lại khung ảnh + các nút theo trạng thái imageForm. */
  function renderImageForm() {
    const { current, pendingUrl, remove } = imageForm;
    const showImage = Boolean(pendingUrl) || (Boolean(current) && !remove);
    elImagePreview.classList.toggle('d-none', !showImage);
    elImageEmpty.classList.toggle('d-none', showImage);
    elBtnRemoveImage.classList.toggle('d-none', !showImage);
    elBtnUndoImage.classList.toggle('d-none', !(remove && current && !pendingUrl));
    elBtnPickImageText.textContent = showImage ? 'Đổi ảnh' : 'Chọn / chụp ảnh';

    if (pendingUrl) {
      elImagePreview.src = pendingUrl;
      elImageHint.innerHTML = 'Ảnh <strong>mới</strong> – sẽ được lưu khi bấm <strong>Lưu sản phẩm</strong>.';
    } else if (current && !remove) {
      elImagePreview.removeAttribute('src');
      // Ảnh đang có trên máy chủ: tải có kèm token (Ui.loadProductImage có bộ nhớ tạm, mở lại không tải lại).
      Ui.loadProductImage(current.id, current.version)
        .then((src) => { if (imageForm.current === current && !imageForm.pendingUrl) elImagePreview.src = src; })
        .catch(() => { elImageHint.textContent = 'Không tải được ảnh hiện tại. Có thể chọn ảnh khác để thay.'; });
      elImageHint.innerHTML = 'Bấm <strong>Đổi ảnh</strong> để thay, <strong>Bỏ ảnh</strong> để xoá.';
    } else if (remove && current) {
      elImageHint.innerHTML = 'Ảnh cũ sẽ bị <strong>xoá</strong> khi bấm <strong>Lưu sản phẩm</strong>.';
    } else {
      elImageHint.innerHTML = 'Ảnh to sẽ được thu nhỏ tự động trước khi gửi (dưới 1 MB). Ảnh được lưu khi bấm <strong>Lưu sản phẩm</strong>.';
    }
  }

  /** Bỏ ảnh mới đang chờ (giải phóng đường dẫn tạm "blob:" để không tốn bộ nhớ). */
  function discardPendingImage() {
    if (imageForm.pendingUrl) URL.revokeObjectURL(imageForm.pendingUrl);
    imageForm.pendingBlob = null;
    imageForm.pendingUrl = null;
  }

  /** Người dùng vừa chọn file ảnh: kiểm tra + thu nhỏ rồi hiện xem trước. */
  async function handleImagePicked() {
    const file = elImageFile.files && elImageFile.files[0];
    elImageFile.value = '';   // xoá lựa chọn để chọn lại đúng file đó vẫn nhận được sự kiện "change"
    if (!file) return;
    elImageHint.textContent = 'Đang thu nhỏ ảnh…';
    try {
      const blob = await compressImage(file);
      discardPendingImage();
      imageForm.pendingBlob = blob;
      imageForm.pendingUrl = URL.createObjectURL(blob);
      imageForm.remove = false;
      renderImageForm();
    } catch (err) {
      renderImageForm();
      Ui.toast(err.message, 'danger', 6000);
    }
  }

  /**
   * Sau khi lưu sản phẩm xong: gửi ảnh mới hoặc xoá ảnh (nếu có thay đổi).
   * @returns chuỗi mô tả để ghép vào thông báo, ví dụ " (kèm ảnh)"; không đổi ảnh -> ""
   */
  async function saveImageChanges(productId) {
    if (imageForm.pendingBlob) {
      // FormData = "phong bì" gửi file: trường "file" khớp @RequestParam("file") ở CatalogController.
      const fd = new FormData();
      fd.append('file', imageForm.pendingBlob, 'anh-san-pham.jpg');
      await Api.upload(`/api/products/${productId}/image`, fd);
      return ' (kèm ảnh)';
    }
    if (imageForm.remove && imageForm.current) {
      await Api.del(`/api/products/${productId}/image`);
      return ' (đã xoá ảnh)';
    }
    return '';
  }

  /** " · Tên NPP" (kèm "(ngừng hợp tác)" nếu NPP đã ẩn). */
  function supplierText(p) {
    if (!p.supplierName) return '';
    return ' · ' + Ui.esc(p.supplierName) + (p.supplierActive === false ? ' (ngừng hợp tác)' : '');
  }

  /** Nút "Kinh doanh lại" cho sản phẩm đã ngừng (chỉ CHỦ). */
  function restoreButton(p) {
    if (!isOwner || p.active !== false) return '';
    return `<button type="button" class="btn btn-outline-success btn-sm mt-1" data-prod-restore="${p.id}">Kinh doanh lại</button>`;
  }

  /** Kinh doanh lại sản phẩm (POST /api/products/{id}/restore). */
  async function restoreProduct(id) {
    try {
      const prod = await Api.post(`/api/products/${id}/restore`);
      Ui.toast(`"${prod.name}" đã được kinh doanh lại.`, 'success');
      await searchProducts();
    } catch (err) {
      // CATEGORY_INACTIVE: nhóm của sản phẩm đang bị ẩn -> backend nhắc khôi phục nhóm trước.
      Ui.toast(Ui.errorMessage(err), 'danger', 6000);
    }
  }

  /** (21/12/2026) Dòng chữ nhỏ dưới ô giá: số tiền BẰNG CHỮ ("Tám mươi nghìn đồng"). */
  function updatePricePreviews() {
    elProdSalePreview.textContent = Ui.moneyToWords(Ui.parseMoney(elProdSalePrice.value, 0));
    elProdCostPreview.textContent = Ui.moneyToWords(Ui.parseMoney(elProdCostPrice.value, 0));
  }

  /**
   * (25/12/2026) Bấm vào một sản phẩm để sửa: tải lại sản phẩm đó từ máy chủ RỒI mới mở form.
   * Tại sao? Danh sách trên màn hình có thể đã mở từ sáng. Trong lúc đó giá nhập đã đổi theo phiếu nhập mới;
   * mở form bằng số cũ rồi bấm lưu là ghi đè mất giá mới.
   */
  async function openProductForEdit(id) {
    if (!isOwner) return;
    try {
      openProductModal(await Api.get(`/api/products/${id}`));
    } catch (err) {
      Ui.toast(Ui.errorMessage(err), 'danger');
    }
  }

  function openProductModal(prod = null) {
    if (!isOwner) return;
    Ui.clearFieldErrors(elProductForm);
    const isEdit = Boolean(prod);

    editBase = isEdit ? { salePrice: Number(prod.salePrice), costPrice: Number(prod.costPrice) } : null;

    document.getElementById('productModalTitle').textContent = isEdit ? 'Sửa thông tin sản phẩm' : 'Thêm sản phẩm mới';
    elProdId.value = isEdit ? String(prod.id) : '';
    elProdName.value = isEdit ? prod.name : '';
    elProdCode.value = isEdit ? (prod.code || '') : '';
    // Đổ lại 2 ô chọn, giữ nhóm / NPP hiện tại của sản phẩm kể cả khi chúng đã bị ẩn (xem đầu file).
    fillCategorySelect(isEdit ? prod.categoryId : null);
    fillSupplierSelect(isEdit ? prod.supplierId : null);
    const firstActiveCat = activeOnly(categories)[0];
    elProdCategory.value = isEdit ? String(prod.categoryId) : (firstActiveCat ? String(firstActiveCat.id) : '');
    elProdSupplier.value = isEdit && prod.supplierId ? String(prod.supplierId) : '';
    elProdUnit.value = isEdit ? prod.unit : '';
    Ui.setMoneyValue(elProdSalePrice, isEdit ? prod.salePrice : '');   // "1.500.000"
    Ui.setMoneyValue(elProdCostPrice, isEdit ? prod.costPrice : '');
    elProdThreshold.value = isEdit ? String(prod.lowStockThreshold ?? 0) : '0';
    elProdInitialStock.value = '0';

    elProdInitialWrap.classList.toggle('d-none', isEdit);
    elProdCurrentWrap.classList.toggle('d-none', !isEdit);
    elBtnDeleteProduct.classList.toggle('d-none', !isEdit || prod.active === false);
    if (isEdit) elProdCurrentText.textContent = `${Api.qty(prod.stockQty)} ${prod.unit}`;

    updatePricePreviews();
    // (D26) Sửa sản phẩm: giá nhập nhoè cho đến khi chủ bấm vào ô / bấm "Hiện". Thêm mới: hiện luôn để gõ.
    costPeek = isEdit ? 'hidden' : 'shown';
    applyCostPeek();
    // (D24) Ảnh: bắt đầu từ ảnh đang có của sản phẩm (nếu có), chưa có thay đổi nào.
    discardPendingImage();
    imageForm = {
      current: isEdit && prod.imageVersion !== null && prod.imageVersion !== undefined
        ? { id: prod.id, version: prod.imageVersion } : null,
      pendingBlob: null,
      pendingUrl: null,
      remove: false,
    };
    renderImageForm();
    productModal.show();
    setTimeout(() => elProdName.focus(), 180);
  }

  async function saveProduct(e) {
    e.preventDefault();
    Ui.clearFieldErrors(elProductForm);
    const id = elProdId.value;
    const isEdit = Boolean(id);

    const errors = {};
    const name = elProdName.value.trim();
    const categoryId = elProdCategory.value ? Number(elProdCategory.value) : null;
    const unit = elProdUnit.value.trim();
    const salePriceRaw = elProdSalePrice.value.trim();
    const costPriceRaw = elProdCostPrice.value.trim();

    if (!name) errors.name = 'Vui lòng nhập tên sản phẩm.';
    if (!categoryId) errors.categoryId = 'Vui lòng chọn nhóm hàng.';
    if (!unit) errors.unit = 'Vui lòng nhập đơn vị tính.';
    // Kiểm tra số CHẶT: gõ chữ / số lẻ / số âm / quá lớn -> báo lỗi đúng ô (trước đây "abc" âm thầm thành 0 đ).
    const salePrice = Ui.checkMoney(salePriceRaw, 'Giá bán');
    const costPrice = Ui.checkMoney(costPriceRaw, 'Giá nhập');
    const threshold = Ui.checkQty(elProdThreshold.value, 'Ngưỡng sắp hết', { required: false, positive: false });
    const initial = isEdit ? { value: 0, error: null }
      : Ui.checkQty(elProdInitialStock.value, 'Tồn đầu kỳ', { required: false, positive: false });
    if (salePrice.error) errors.salePrice = salePrice.error;
    if (costPrice.error) errors.costPrice = costPrice.error;
    if (threshold.error) errors.lowStockThreshold = threshold.error;
    if (initial.error) errors.initialStock = initial.error;

    if (Object.keys(errors).length > 0) {
      Ui.applyValidationErrors(elProductForm, errors);
      Ui.toast(Object.values(errors)[0], 'warning');
      return;
    }
    // Giá bán thấp hơn giá nhập: vẫn cho lưu (có lúc bán xả hàng) nhưng hỏi lại cho chắc.
    if (salePrice.value < costPrice.value) {
      const okLoss = await Ui.confirmModal({
        title: 'Giá bán thấp hơn giá nhập?',
        message: `Giá bán ${Api.money(salePrice.value)} thấp hơn giá nhập ${Api.money(costPrice.value)} – bán sẽ bị lỗ.\nVẫn lưu?`,
        confirmText: 'Vẫn lưu',
        confirmClass: 'btn-warning',
      });
      if (!okLoss) return;
    }

    const body = {
      code: elProdCode.value.trim() || null,
      name,
      categoryId,
      supplierId: elProdSupplier.value ? Number(elProdSupplier.value) : null,
      unit,
      salePrice: salePrice.value,
      costPrice: costPrice.value,
      lowStockThreshold: threshold.value ?? 0,
    };
    if (!isEdit) body.initialStock = initial.value ?? 0;
    if (isEdit && editBase) {
      // Giá đã thấy lúc mở form. Lệch với CSDL -> máy chủ trả 409 CONCURRENT_UPDATE, không ghi đè.
      body.expectedSalePrice = editBase.salePrice;
      body.expectedCostPrice = editBase.costPrice;
    }

    const btn = document.getElementById('btn-save-product');
    btn.disabled = true;
    try {
      // Bước 1: lưu thông tin sản phẩm (sản phẩm mới -> nhận về id để gửi ảnh ở bước 2).
      const saved = isEdit ? await Api.put(`/api/products/${id}`, body) : await Api.post('/api/products', body);
      // Bước 2 (D24): gửi / xoá ảnh. Lỗi ở đây KHÔNG huỷ bước 1 – thông tin đã lưu, chỉ báo để thử lại ảnh.
      let imageNote = '';
      try {
        imageNote = await saveImageChanges(saved.id);
      } catch (imgErr) {
        Ui.toast(`Đã lưu "${name}" nhưng CHƯA lưu được ảnh: ${Ui.errorMessage(imgErr)} Mở lại sản phẩm để thử lại.`, 'warning', 9000);
      }
      Ui.toast(isEdit ? `Đã cập nhật "${name}"${imageNote}.` : `Đã thêm sản phẩm "${name}"${imageNote}.`, 'success');
      productModal.hide();
      await searchProducts();
    } catch (err) {
      if (err.code === 'VALIDATION_ERROR') Ui.applyValidationErrors(elProductForm, err.details);
      Ui.toast(Ui.errorMessage(err), 'danger');
    } finally {
      btn.disabled = false;
    }
  }

  async function deleteCurrentProduct() {
    const id = Number(elProdId.value);
    const prod = products.find((p) => p.id === id);
    if (!prod || !isOwner) return;
    const ok = await Ui.confirmModal({
      title: 'Ngừng kinh doanh sản phẩm?',
      message: `Bạn chắc chắn muốn ngừng kinh doanh "${prod.name}"?\nSản phẩm sẽ bị ẩn khỏi màn hình bán hàng nhưng đơn hàng cũ vẫn được giữ nguyên.`,
      confirmText: 'Ngừng kinh doanh',
      confirmClass: 'btn-danger',
    });
    if (!ok) return;
    try {
      await Api.del(`/api/products/${id}`);
      productModal.hide();
      Ui.toast(`Đã ngừng kinh doanh "${prod.name}".`, 'success');
      await searchProducts();
    } catch (err) {
      Ui.toast(Ui.errorMessage(err), 'danger');
    }
  }

  // ==================== GẮN SỰ KIỆN ====================
  elQ.addEventListener('input', () => { clearTimeout(searchTimer); searchTimer = setTimeout(searchProducts, 250); });
  elFilterCat.addEventListener('change', searchProducts);
  document.getElementById('btn-add-product').addEventListener('click', () => openProductModal(null));

  [elProductRows, elProductCards].forEach((container) => {
    container.addEventListener('click', (e) => {
      if (!isOwner) return;
      // Nút "Kinh doanh lại" nằm TRONG dòng có thể bấm để sửa -> xử lý trước và dừng.
      const restoreBtn = e.target.closest('[data-prod-restore]');
      if (restoreBtn) {
        restoreProduct(Number(restoreBtn.dataset.prodRestore));
        return;
      }
      // (26/12/2026) Ô giá nhập cũng nằm trong dòng -> xử lý trước và dừng, để bấm xem giá nhập KHÔNG mở form sửa.
      // Đang hiện cả cột thì ô này không có gì để hiện thêm, coi như bấm vào dòng bình thường.
      const costBtn = e.target.closest('[data-cost-one]');
      if (costBtn && !elProductTable.classList.contains('cost-revealed')) {
        toggleOneCost(costBtn);
        return;
      }
      const target = e.target.closest('[data-prod-edit]');
      if (!target) return;
      openProductForEdit(Number(target.dataset.prodEdit));
    });
  });

  elProdSalePrice.addEventListener('input', updatePricePreviews);
  elProdCostPrice.addEventListener('input', updatePricePreviews);

  // (D26) Che / hiện giá nhập
  elBtnToggleCost.addEventListener('click', () => setCostRevealed(!elProductTable.classList.contains('cost-revealed')));
  // Rời trang (chuyển thẻ, tắt màn hình điện thoại) -> che lại ngay, cả cách xem một dòng lẫn cả cột.
  document.addEventListener('visibilitychange', () => { if (document.hidden) setCostRevealed(false); });
  // "pointerdown" + preventDefault: bấm nút KHÔNG làm ô giá nhập mất focus (nếu không, rời ô sẽ đổi trạng thái trước khi bấm).
  elBtnPeekCost.addEventListener('pointerdown', (e) => e.preventDefault());
  elBtnPeekCost.addEventListener('click', () => {
    costPeek = costPeek === 'hidden' ? 'shown' : 'hidden';
    applyCostPeek();
  });
  elProdCostPrice.addEventListener('focus', () => {
    if (costPeek === 'hidden') {
      costPeek = 'focus';   // chủ bấm vào ô để sửa giá nhập -> hiện tạm
      applyCostPeek();
    }
  });
  elProdCostPrice.addEventListener('blur', () => {
    if (costPeek === 'focus') {
      costPeek = 'hidden';
      applyCostPeek();
    }
  });

  // (D24) Ảnh sản phẩm trong form
  elImageFile.addEventListener('change', handleImagePicked);
  elBtnRemoveImage.addEventListener('click', () => {
    discardPendingImage();
    imageForm.remove = Boolean(imageForm.current);
    renderImageForm();
  });
  elBtnUndoImage.addEventListener('click', () => {
    imageForm.remove = false;
    renderImageForm();
  });
  // Đóng form: bỏ ảnh mới chưa lưu (giải phóng bộ nhớ) và nhoè lại giá nhập.
  document.getElementById('productModal').addEventListener('hidden.bs.modal', () => {
    discardPendingImage();
    elImagePreview.removeAttribute('src');
    costPeek = 'hidden';
    applyCostPeek();
  });
  elProductForm.addEventListener('submit', saveProduct);
  elBtnDeleteProduct.addEventListener('click', deleteCurrentProduct);

  document.getElementById('btn-add-category').addEventListener('click', () => openCategoryModal(null));
  elCategoryForm.addEventListener('submit', saveCategory);
  elCategoryList.addEventListener('click', (e) => {
    if (!isOwner) return;
    const editBtn = e.target.closest('[data-cat-edit]');
    if (editBtn) {
      const cat = categories.find((c) => c.id === Number(editBtn.dataset.catEdit));
      if (cat) openCategoryModal(cat);
      return;
    }
    const delBtn = e.target.closest('[data-cat-del]');
    if (delBtn) {
      deleteCategory(Number(delBtn.dataset.catDel));
      return;
    }
    const restoreBtn = e.target.closest('[data-cat-restore]');
    if (restoreBtn) restoreCategory(Number(restoreBtn.dataset.catRestore));
  });

  document.getElementById('btn-add-supplier').addEventListener('click', () => openSupplierModal(null));
  elSupplierForm.addEventListener('submit', saveSupplier);
  [elSupplierRows, elSupplierCards].forEach((container) => {
    container.addEventListener('click', (e) => {
      if (!isOwner) return;
      const editBtn = e.target.closest('[data-sup-edit]');
      if (editBtn) {
        const sup = suppliers.find((s) => s.id === Number(editBtn.dataset.supEdit));
        if (sup) openSupplierModal(sup);
        return;
      }
      const delBtn = e.target.closest('[data-sup-del]');
      if (delBtn) {
        deleteSupplier(Number(delBtn.dataset.supDel));
        return;
      }
      const restoreBtn = e.target.closest('[data-sup-restore]');
      if (restoreBtn) restoreSupplier(Number(restoreBtn.dataset.supRestore));
    });
  });

  // Công tắc "Hiện cả mục đã ẩn": vẽ lại cả 3 tab (danh mục đã có sẵn đủ, sản phẩm thì tải lại).
  elShowHidden.addEventListener('change', async () => {
    showHidden = elShowHidden.checked;
    renderCategories();
    renderSuppliers();
    await loadCategories();   // bộ lọc nhóm hàng có / không có nhóm đã ẩn
    await searchProducts();
  });

  // ==================== KHỞI CHẠY ====================
  async function init() {
    const me = await Ui.ready();
    if (me.role === 'ADMIN') return;
    isOwner = me.role === 'OWNER';

    try {
      await Promise.all([loadCategories(), loadSuppliers()]);
      await searchProducts();
    } catch (err) {
      Ui.toast(Ui.errorMessage(err), 'danger');
    }
  }

  init();
})();
