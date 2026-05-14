package com.parkease.notification.service;

public interface SmsService {
    void sendSms(String toPhoneNumber, String message);
    void sendBookingConfirmationSms(String phone, Long bookingId,
                                        String spotNumber);
    void sendCheckInSms(String phone, Long bookingId,
                            String spotNumber);
    void sendCheckOutSms(String phone, Long bookingId,
                             Double totalFare);
    void sendPaymentSuccessSms(String phone, Double amount,
                                   String transactionId);
    void sendCancellationSms(String phone, Long bookingId);
    void sendRefundSms(String phone, Long bookingId,
                           Double refundAmount);
}