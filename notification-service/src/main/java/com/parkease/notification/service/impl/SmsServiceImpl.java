package com.parkease.notification.service.impl;

import com.parkease.notification.service.SmsService;
import com.twilio.rest.api.v2010.account.Message;
import com.twilio.type.PhoneNumber;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

/**
 * SmsServiceImpl — sends SMS via Twilio API.
 *
 * All methods are @Async to avoid blocking RabbitMQ consumer.
 * If Twilio is disabled or SMS fails, logs error gracefully.
 */
@Service
public class SmsServiceImpl implements SmsService {

    private static final Logger logger =
        LoggerFactory.getLogger(SmsServiceImpl.class);

    @Value("${twilio.from-number}")
    private String fromNumber;

    @Value("${twilio.enabled:true}")
    private boolean twilioEnabled;

    // ── GENERIC SMS ───────────────────────────────────────────────
    @Override
    @Async
    public void sendSms(String toPhoneNumber, String message) {
        if (!twilioEnabled) {
            logger.info("SMS disabled. Would send to {}: {}",
                toPhoneNumber, message);
            return;
        }

        if (toPhoneNumber == null || toPhoneNumber.isBlank()) {
            logger.warn("Cannot send SMS: phone number is null/empty");
            return;
        }

        try {
            Message smsMessage = Message.creator(
                new PhoneNumber(toPhoneNumber),
                new PhoneNumber(fromNumber),
                message
            ).create();

            logger.info("SMS sent to {}. SID: {}",
                toPhoneNumber, smsMessage.getSid());

        } catch (Exception e) {
            logger.error("Failed to send SMS to {}: {}",
                toPhoneNumber, e.getMessage());
        }
    }

    // ── BOOKING CONFIRMATION SMS ──────────────────────────────────
    @Override
    public void sendBookingConfirmationSms(String phone,
                                               Long bookingId,
                                               String spotNumber) {
        String message = String.format(
            "ParkEase: Booking #%d confirmed! " +
            "Spot: %s. Have a safe drive!",
            bookingId, spotNumber
        );
        sendSms(phone, message);
    }

    // ── CHECK-IN SMS ──────────────────────────────────────────────
    @Override
    public void sendCheckInSms(String phone, Long bookingId,
                                   String spotNumber) {
        String message = String.format(
            "ParkEase: Checked in to Spot %s " +
            "(Booking #%d). Enjoy your parking!",
            spotNumber, bookingId
        );
        sendSms(phone, message);
    }

    // ── CHECKOUT SMS ──────────────────────────────────────────────
    @Override
    public void sendCheckOutSms(String phone, Long bookingId,
                                    Double totalFare) {
        String message = String.format(
            "ParkEase: Checkout complete (Booking #%d). " +
            "Total: INR %.2f. Thank you!",
            bookingId, totalFare
        );
        sendSms(phone, message);
    }

    // ── PAYMENT SUCCESS SMS ───────────────────────────────────────
    @Override
    public void sendPaymentSuccessSms(String phone, Double amount,
                                          String transactionId) {
        String message = String.format(
            "ParkEase: Payment of INR %.2f received. " +
            "TxnID: %s. Thank you!",
            amount, transactionId
        );
        sendSms(phone, message);
    }

    // ── CANCELLATION SMS ──────────────────────────────────────────
    @Override
    public void sendCancellationSms(String phone, Long bookingId) {
        String message = String.format(
            "ParkEase: Booking #%d has been cancelled. " +
            "Refund will process if applicable.",
            bookingId
        );
        sendSms(phone, message);
    }

    // ── REFUND SMS ────────────────────────────────────────────────
    @Override
    public void sendRefundSms(String phone, Long bookingId,
                                  Double refundAmount) {
        String message = String.format(
            "ParkEase: Refund of INR %.2f initiated " +
            "for Booking #%d. Credits in 5-7 days.",
            refundAmount, bookingId
        );
        sendSms(phone, message);
    }
}