/**
 * FILE: js/activity.js – NHẬT KÝ THAO TÁC (thêm 25/12/2026).
 * AI GỌI NÓ: reports.html (tab "Nhật ký" của CHỦ) và admin.html (mục "Nhật ký tài khoản" của QUẢN TRỊ).
 *
 * CÔNG DỤNG:
 * - Hiện ai đã làm gì, lúc nào: thu tiền, sửa tiền, huỷ đơn, đổi giá, nhập hàng, kiểm kê, việc về tài khoản.
 *   GET /api/activity?from=...&to=... – máy chủ tự lọc: CHỦ thấy hết, QUẢN TRỊ chỉ thấy việc về tài khoản / đăng nhập.
 * - Lọc theo ngày và theo loại việc. Chỉ xem, không có nút sửa hay xoá.
 *
 * Trang nào dùng thì đặt sẵn các phần tử có id: act-form, act-from, act-to, act-kind, act-count, act-list.
 */
(() => {
  const elForm = document.getElementById('act-form');
  if (!elForm) return;   // trang không có phần nhật ký

  const elFrom = document.getElementById('act-from');
  const elTo = document.getElementById('act-to');
  const elKind = document.getElementById('act-kind');
  const elCount = document.getElementById('act-count');
  const elList = document.getElementById('act-list');
  let rows = [];

  /** Màu của nhãn: việc bớt tiền / huỷ / bị khoá thì đỏ, thêm tiền thì xanh, còn lại xám. */
  function badgeClass(action) {
    if (['PAYMENT_REDUCE', 'ORDER_CANCEL', 'LOGIN_BLOCKED', 'PIN_BLOCKED'].includes(action)) return 'bg-danger-subtle text-danger border border-danger-subtle';
    if (action === 'PAYMENT_COLLECT') return 'bg-success-subtle text-success border border-success-subtle';
    return 'bg-light text-dark border';
  }

  /** Tải nhật ký theo khoảng ngày đang chọn. */
  async function load() {
    const params = new URLSearchParams();
    if (elFrom.value) params.set('from', elFrom.value);
    if (elTo.value) params.set('to', elTo.value);
    elList.innerHTML = '<div class="text-center py-4 text-muted">Đang tải nhật ký…</div>';
    try {
      rows = await Api.get('/api/activity?' + params);
      fillKinds();
      render();
    } catch (err) {
      elList.innerHTML = '';
      Ui.toast(Ui.errorMessage(err), 'danger');
    }
  }

  /** Đổ các loại việc CÓ trong kết quả vào ô lọc, giữ lại lựa chọn cũ nếu còn. */
  function fillKinds() {
    const old = elKind.value;
    // Map: bảng "mã việc -> tên tiếng Việt", tự bỏ mã trùng.
    const kinds = new Map(rows.map((r) => [r.action, r.actionLabel]));
    elKind.innerHTML = '<option value="">Mọi việc</option>'
      + [...kinds].map(([code, label]) => `<option value="${Ui.esc(code)}">${Ui.esc(label)}</option>`).join('');
    elKind.value = kinds.has(old) ? old : '';
  }

  /** Vẽ danh sách. Mọi chữ lấy từ CSDL đều qua Ui.esc để không chạy mã lạ. */
  function render() {
    const shown = elKind.value ? rows.filter((r) => r.action === elKind.value) : rows;
    elCount.textContent = `${shown.length} dòng${rows.length >= 200 ? ' (chỉ hiện 200 dòng mới nhất, thu hẹp ngày để xem thêm)' : ''}`;
    if (shown.length === 0) {
      elList.innerHTML = '<div class="text-center py-4 text-muted">Không có việc nào trong khoảng ngày này.</div>';
      return;
    }
    elList.innerHTML = shown.map((r) => `
      <div class="border-bottom py-2">
        <div class="d-flex flex-wrap align-items-center gap-2">
          <span class="badge ${badgeClass(r.action)}">${Ui.esc(r.actionLabel)}</span>
          <strong>${Ui.esc(r.actorName)}</strong>
          ${r.refLabel ? `<span class="text-muted">${Ui.esc(r.refLabel)}</span>` : ''}
          <span class="small text-muted ms-auto">${Ui.formatDateTime(r.createdAt)}${r.ipAddress ? ' · ' + Ui.esc(r.ipAddress) : ''}</span>
        </div>
        ${r.detail ? `<div class="small mt-1">${Ui.esc(r.detail)}</div>` : ''}
      </div>`).join('');
  }

  // ==================== KHỞI CHẠY ====================
  elForm.addEventListener('submit', (e) => { e.preventDefault(); load(); });
  elKind.addEventListener('change', render);

  Ui.ready().then((me) => {
    if (me.role !== 'OWNER' && me.role !== 'ADMIN') return;
    // Mặc định xem 7 ngày gần nhất. setDate tự lùi sang tháng trước nếu cần.
    const weekAgo = new Date();
    weekAgo.setDate(weekAgo.getDate() - 7);
    elFrom.value = Ui.toIsoDate(weekAgo);
    elTo.value = Ui.toIsoDate();
    const tabBtn = document.getElementById('tab-activity-btn');
    if (tabBtn) tabBtn.addEventListener('shown.bs.tab', load);   // reports.html: mở tab mới tải, và mở lại thì tải mới
    else load();                                                  // admin.html: hiện sẵn trên trang
  });
})();
