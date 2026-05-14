package com.parkease.notification.service;

public interface EmailService {
    void sendEmail(String to, String subject, String htmlBody);
    void sendRichEmail(String to, String subject, String title, String message, Long relatedId, String relatedType);
    void sendBookingConfirmation(String to, Long bookingId,
                                    String spotNumber, String lotName,
                                    String startTime, String endTime,
                                    Double estimatedFare);
    void sendCheckInAlert(String to, Long bookingId,
                              String spotNumber, String lotName);
    void sendCheckOutSummary(String to, Long bookingId,
                                 Double totalFare, String duration);
    void sendPaymentReceipt(String to, Long paymentId,
                                String transactionId, Double amount,
                                String paidAt);
    void sendRefundConfirmation(String to, Long bookingId,
                                    Double refundAmount);
    void sendCancellationAlert(String to, Long bookingId);
}