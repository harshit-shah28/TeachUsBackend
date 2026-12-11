package com.teachus.backend.service;

public interface OtpDispatcher {
    void dispatchPasswordResetOtp(String destinationEmail, String maskedDestination, String otp);
}