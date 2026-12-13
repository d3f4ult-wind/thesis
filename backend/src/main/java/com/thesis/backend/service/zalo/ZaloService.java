package com.thesis.backend.service.zalo;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class ZaloService {

    public void sendOtp(String phone, String otp) {
        /// TODO: Tích hợp gọi API Zalo ZNS / OA để gửi OTP tới SĐT
        log.info("[ZALO MOCK] Gửi OTP [{}] tới số điện thoại [{}]", otp, phone);
    }
}