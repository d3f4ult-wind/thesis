export function validatePhone(phone: string): string | undefined {
  if (!phone.trim()) return "Vui lòng nhập số điện thoại.";
  if (!/^0\d{9,10}$/.test(phone.trim())) return "Số điện thoại phải bắt đầu bằng 0 và có 10–11 chữ số.";
}

export function validatePassword(password: string): string | undefined {
  if (!password.trim()) return "Vui lòng nhập mật khẩu.";
  if (password.length < 6) return "Mật khẩu phải có ít nhất 6 ký tự.";
}
