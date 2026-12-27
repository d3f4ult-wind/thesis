/**
 * FILE: js/login.js – trang đăng nhập (login.html). Tách ra file riêng ngày 25/12/2026.
 *
 * Tại sao không viết <script> thẳng trong login.html như trước? Máy chủ giờ gửi kèm quy định CSP "chỉ chạy script nằm trong file
 * .js của chính trang này" (config/SecurityConfig). Nhờ vậy nếu có kẻ chèn được một đoạn <script> vào trang thì trình duyệt
 * không chạy; đổi lại, script của mình cũng phải nằm trong file.
 *
 * CÔNG DỤNG:
 * - Gửi POST /api/auth/login {phone, password, rememberMe} dạng JSON.
 *   Thành công -> server trả {"access_token": "..."} và đặt cookie refresh_token (HttpOnly – JavaScript không đọc được).
 * - Báo lỗi: sai SĐT / mật khẩu, tài khoản bị khoá, sai quá nhiều lần (429 LOGIN_BLOCKED), mất mạng.
 * - Chế độ demo: hiện danh sách tài khoản dùng thử lấy từ GET /api/auth/demo-accounts. Chạy thật thì API này trả danh sách rỗng
 *   nên không hiện gì (trước đây mật khẩu demo viết thẳng trong trang, chạy thật vẫn thấy).
 */
(() => {
  const form = document.getElementById('login-form');
  const btnLogin = document.getElementById('btn-login');
  const msgBox = document.getElementById('msg');
  const elPhone = document.getElementById('phone');
  const elPass = document.getElementById('password');

  /** Hiện một thông báo phía trên form. type: danger (đỏ), warning (vàng), info (xanh). */
  function showMessage(type, icon, text) {
    msgBox.innerHTML = `<div class="alert alert-${type} d-flex align-items-center gap-2"><i class="bi ${icon}"></i><span></span></div>`;
    msgBox.querySelector('span').textContent = text;   // textContent: hiện nguyên văn, không chạy HTML lạ
  }

  // ==================== BƯỚC 1: GỬI FORM ====================
  form.addEventListener('submit', async (e) => {
    e.preventDefault();                  // chặn trình duyệt tự gửi form kiểu cũ (mật khẩu sẽ hiện trên thanh địa chỉ)
    if (!form.reportValidity()) return;  // ô bắt buộc còn trống -> trình duyệt tự báo
    btnLogin.disabled = true;            // chặn bấm hai lần liên tiếp
    try {
      const res = await fetch('/api/auth/login', {
        method: 'POST',
        credentials: 'same-origin',      // cho phép nhận cookie refresh_token từ chính máy chủ này
        headers: { 'Content-Type': 'application/json', Accept: 'application/json' },
        body: JSON.stringify({
          phone: elPhone.value.trim(),
          password: elPass.value,
          rememberMe: document.getElementById('remember').checked,
        }),
      });
      const data = await res.json().catch(() => null);
      if (!res.ok || !data?.access_token) {
        // Lỗi theo khuôn ProblemDetail: câu tiếng Việt nằm ở "detail".
        showMessage('danger', 'bi-x-circle-fill', data?.detail || `Đăng nhập không thành công (lỗi ${res.status}).`);
        btnLogin.disabled = false;
        elPass.select();
        return;
      }
      // Lưu access token vào sessionStorage, cùng tên khoá "access_token" mà js/api.js dùng, rồi vào trang bán hàng.
      try { sessionStorage.setItem('access_token', data.access_token); } catch (ignored) { /* trình duyệt chặn lưu */ }
      location.href = '/';
    } catch (networkError) {
      showMessage('danger', 'bi-wifi-off', 'Không kết nối được tới máy chủ. Kiểm tra mạng rồi thử lại.');
      btnLogin.disabled = false;
    }
  });

  // ==================== BƯỚC 2: THÔNG BÁO KHI VỪA BỊ KHOÁ / VỪA ĐĂNG XUẤT ====================
  // location.search là phần sau dấu ? của địa chỉ, ví dụ login.html?logout
  const params = new URLSearchParams(location.search);
  if (params.has('disabled')) {
    showMessage('warning', 'bi-lock-fill', 'Tài khoản của bạn vừa bị khoá. Liên hệ quản trị viên.');
  } else if (params.has('logout')) {
    showMessage('info', 'bi-check-circle-fill', 'Bạn đã đăng xuất.');
  }

  // ==================== BƯỚC 3: NÚT HIỆN / ẨN MẬT KHẨU ====================
  const toggleBtn = document.getElementById('btn-toggle-pass');
  toggleBtn.addEventListener('click', () => {
    const showing = elPass.type === 'text';
    elPass.type = showing ? 'password' : 'text';
    toggleBtn.innerHTML = showing ? '<i class="bi bi-eye"></i>' : '<i class="bi bi-eye-slash"></i>';
  });

  // ==================== BƯỚC 4: TÀI KHOẢN DÙNG THỬ (chỉ có ở chế độ demo) ====================
  const demoBox = document.getElementById('demo-accounts');
  const demoList = document.getElementById('demo-accounts-list');

  async function loadDemoAccounts() {
    const res = await fetch('/api/auth/demo-accounts', { headers: { Accept: 'application/json' } });
    const accounts = res.ok ? await res.json() : [];
    if (accounts.length === 0) return;   // không phải chế độ demo -> khung vẫn ẩn
    // Tạo từng nút bằng createElement + textContent (không ghép chuỗi HTML) nên không cần lo ký tự lạ trong tên.
    for (const a of accounts) {
      const btn = document.createElement('button');
      btn.type = 'button';
      btn.className = 'btn btn-sm btn-white border text-start';
      btn.textContent = `${a.displayName} – ${a.phone}${a.pin ? ` – PIN ${a.pin}` : ''}`;
      btn.addEventListener('click', () => {
        elPhone.value = a.phone;
        elPass.value = a.password;
      });
      demoList.appendChild(btn);
    }
    demoBox.classList.remove('d-none');
  }
  loadDemoAccounts().catch(() => { /* không tải được danh sách demo thì thôi, vẫn đăng nhập bình thường */ });
})();
