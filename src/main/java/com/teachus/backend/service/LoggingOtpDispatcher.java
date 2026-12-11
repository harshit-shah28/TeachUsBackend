package com.teachus.backend.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class LoggingOtpDispatcher implements OtpDispatcher {

    @Override
    public void dispatchPasswordResetOtp(String destinationEmail, String maskedDestination, String otp) {
        log.info("Password reset OTP dispatched to {}", maskedDestination);
    }
}