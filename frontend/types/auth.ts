/** Dữ liệu gửi và nhận khi đăng nhập, đổi người, đổi mật khẩu. Tên trường giống hệt JSON của máy chủ. */

export interface LoginRequest {
  phone: string;
  password: string;
}

export interface LoginResponse {
  access_token: string;
}

export interface ChangePasswordRequest {
  current_password: string;
  new_password: string;
}

export interface ChangePinRequest {
  current_password: string;
  new_pin: string;
}

/** Một người cùng cửa hàng có thể đổi sang bằng mã PIN. */
export interface SwitchableAccount {
  id: string;
  name: string;
}

/** Người đang đăng nhập, đọc ra từ vé vào cửa (JWT). */
export interface CurrentUser {
  id: string;
  name: string;
  phone: string;
  isAdmin: boolean;
}
