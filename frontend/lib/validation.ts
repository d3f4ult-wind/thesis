/**
 * Kiểm tra ô nhập ngay trên màn hình để báo lỗi nhanh. Trả về câu lỗi, hợp lệ thì trả undefined.
 * Máy chủ vẫn kiểm tra lại từ đầu, vì người dùng rành kỹ thuật gửi thẳng tới máy chủ được mà không qua trang này.
 */

export function validatePhone(phone: string): string | undefined {
  if (!phone.trim()) return "Vui lòng nhập số điện thoại.";
  if (!/^0\d{8,10}$/.test(phone.trim())) return "Số điện thoại phải bắt đầu bằng 0 và có 9–11 chữ số.";
}

export function validatePassword(password: string): string | undefined {
  if (!password.trim()) return "Vui lòng nhập mật khẩu.";
  if (password.length < 8) return "Mật khẩu phải có ít nhất 8 ký tự.";
}

export function validatePin(pin: string): string | undefined {
  if (!pin) return "Vui lòng nhập mã PIN.";
  if (!/^\d{4,6}$/.test(pin)) return "Mã PIN gồm 4 đến 6 chữ số.";
}

export function validateName(value: string, label: string, maxLength = 255): string | undefined {
  if (!value.trim()) return `${label} không được để trống.`;
  if (value.trim().length > maxLength) return `${label} không được vượt quá ${maxLength} ký tự.`;
}

/** Số điện thoại khách, nhà phân phối: được để trống, được viết có khoảng trắng hoặc dấu chấm. */
export function validateContactPhone(phone: string): string | undefined {
  if (phone.trim() && !/^[0-9+\-. ()]{3,20}$/.test(phone.trim())) {
    return "Số điện thoại chỉ gồm chữ số, khoảng trắng và các dấu + - . ( ).";
  }
}

/** Mã số thuế: 10 đến 14 ký tự gồm chữ số và dấu gạch, được để trống. */
export function validateTaxCode(taxCode: string): string | undefined {
  if (taxCode.trim() && !/^[0-9][0-9-]{9,13}$/.test(taxCode.trim())) {
    return "Mã số thuế gồm 10 đến 14 ký tự, chỉ có chữ số và dấu gạch.";
  }
}
