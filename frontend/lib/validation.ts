export function validatePhone(phone: string): string | undefined {
  if (!phone.trim()) return "Vui lòng nhập số điện thoại.";
  if (!/^0\d{9,10}$/.test(phone.trim())) return "Số điện thoại phải bắt đầu bằng 0 và có 10–11 chữ số.";
}

export function validatePassword(password: string): string | undefined {
  if (!password.trim()) return "Vui lòng nhập mật khẩu.";
  if (password.length < 6) return "Mật khẩu phải có ít nhất 6 ký tự.";
}

export function validateName(value: string, label: string): string | undefined {
  if (!value.trim()) return `${label} không được để trống.`;
  if (value.trim().length > 255) return `${label} không được vượt quá 255 ký tự.`;
}

export function validateAddress(value: string): string | undefined {
  if (value.trim().length > 500) return "Địa chỉ không được vượt quá 500 ký tự.";
}

export function validateApiKey(value: string): string | undefined {
  if (value.trim() && !/^[\x21-\x7E]{1,255}$/.test(value.trim())) return "API key không hợp lệ.";
}
