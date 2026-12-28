/** Tài khoản, dùng ở phần quản trị. Mật khẩu và mã PIN chỉ có chiều gửi lên, máy chủ không bao giờ trả về. */

export interface Account {
  id: string;
  name: string;
  phone: string;
  is_admin: boolean;
  is_active: boolean;
  /** Đã đặt mã PIN chưa. Chưa đặt thì người khác không đổi sang tài khoản này trên máy chung được. */
  has_pin: boolean;
  created_at: string;
  updated_at: string;
}

export type AccountField = "name" | "phone" | "is_admin" | "is_active" | "created_at" | "updated_at";

/** Sửa tài khoản. password và pin để null nghĩa là giữ nguyên. */
export interface AccountUpdateRequest {
  name: string;
  phone: string;
  password: string | null;
  pin: string | null;
}

/** Tạo tài khoản. Loại tài khoản (quản trị viên hay người bán) chọn một lần lúc tạo, sau này không đổi được. */
export interface AccountCreateRequest extends AccountUpdateRequest {
  is_admin: boolean;
  is_active: boolean;
}
