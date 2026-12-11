package com.thesis.backend.dto.auth.response;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Kết quả đổi người bằng PIN: POST /api/auth/switch (thêm khi refactor – REFACTOR.md R11).
 * Ví dụ JSON: {"access_token":"eyJ...","me":{"userId":"...","displayName":"Mẹ","role":"OWNER",...}}
 *
 * Bản gốc chỉ trả MeResponse vì "người đang đăng nhập" nằm trong phiên (session) phía server.
 * Nay đăng nhập bằng JWT nên đổi người = nhận ACCESS TOKEN MỚI của người kia; frontend lưu token mới
 * rồi dùng "me" để hiện "Đã đổi sang <tên>".
 *
 * @param accessToken JWT mới (tên JSON "access_token" giống LoginResponse của bộ khung)
 * @param me          thông tin người vừa đổi sang
 */
// @JsonProperty("access_token"): đặt tên trường trong JSON khác tên biến Java.
public record SwitchResponse(@JsonProperty("access_token") String accessToken, MeResponse me) {
}
