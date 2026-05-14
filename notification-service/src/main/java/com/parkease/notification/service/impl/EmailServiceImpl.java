package com.parkease.notification.service.impl;

import com.parkease.notification.service.EmailService;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;

/**
 * EmailServiceImpl — sends HTML emails via JavaMailSender (Gmail SMTP).
 *
 * All email methods are @Async to avoid blocking the RabbitMQ consumer.
 * If email fails, it logs the error but doesn't fail the notification save.
 */
@Service
public class EmailServiceImpl implements EmailService {

    private static final Logger logger =
        LoggerFactory.getLogger(EmailServiceImpl.class);

    @Autowired
    private JavaMailSender mailSender;

    @Autowired
    private TemplateEngine templateEngine;

    @Value("${app.notification.from-email}")
    private String fromEmail;

    @Value("${app.notification.from-name}")
    private String fromName;

    // ── GENERIC EMAIL ─────────────────────────────────────────────
    @Override
    @Async
    public void sendEmail(String to, String subject, String htmlBody) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(
                message, true, "UTF-8");

            helper.setFrom(fromEmail, fromName);
            helper.setTo(to);
            helper.setSubject(subject);
            helper.setText(htmlBody, true); // true = HTML

            mailSender.send(message);
            logger.info("Email sent to: {} | Subject: {}", to, subject);

        } catch (MessagingException | java.io.UnsupportedEncodingException e) {
            logger.error("Failed to send email to {}: {}", to, e.getMessage());
        }
    }

    @Override
    @Async
    public void sendRichEmail(String to, String subject, String title, String message, Long relatedId, String relatedType) {
        Context context = new Context();
        context.setVariable("title", title);
        context.setVariable("message", message);
        context.setVariable("relatedId", relatedId);
        context.setVariable("relatedType", relatedType);
        context.setVariable("templateName", "emails/generic-info");

        String htmlBody = templateEngine.process("emails/base", context);
        sendEmail(to, subject, htmlBody);
    }

    // ── BOOKING CONFIRMATION ──────────────────────────────────────
    @Override
    public void sendBookingConfirmation(String to,
                                            Long bookingId,
                                            String spotNumber,
                                            String lotName,
                                            String startTime,
                                            String endTime,
                                            Double estimatedFare) {
        String subject = "🅿️ Booking Confirmed — ParkEase #" + bookingId;
        String body = buildBookingConfirmationHtml(
            bookingId, spotNumber, lotName,
            startTime, endTime, estimatedFare
        );
        sendEmail(to, subject, body);
    }

    // ── CHECK-IN ALERT ────────────────────────────────────────────
    @Override
    public void sendCheckInAlert(String to, Long bookingId,
                                     String spotNumber, String lotName) {
        String subject = "✅ Checked In — Booking #" + bookingId;
        String body = buildCheckInHtml(bookingId, spotNumber, lotName);
        sendEmail(to, subject, body);
    }

    // ── CHECKOUT SUMMARY ──────────────────────────────────────────
    @Override
    public void sendCheckOutSummary(String to, Long bookingId,
                                        Double totalFare,
                                        String duration) {
        String subject = "🚗 Checkout Complete — Booking #" + bookingId;
        String body = buildCheckOutHtml(bookingId, totalFare, duration);
        sendEmail(to, subject, body);
    }

    // ── PAYMENT RECEIPT ───────────────────────────────────────────
    @Override
    public void sendPaymentReceipt(String to, Long paymentId,
                                       String transactionId,
                                       Double amount, String paidAt) {
        String subject = "💳 Payment Receipt — ParkEase #" + paymentId;
        String body = buildPaymentReceiptHtml(
            paymentId, transactionId, amount, paidAt);
        sendEmail(to, subject, body);
    }

    // ── REFUND CONFIRMATION ───────────────────────────────────────
    @Override
    public void sendRefundConfirmation(String to, Long bookingId,
                                           Double refundAmount) {
        String subject = "💰 Refund Processed — Booking #" + bookingId;
        String body = buildRefundHtml(bookingId, refundAmount);
        sendEmail(to, subject, body);
    }

    // ── CANCELLATION ALERT ────────────────────────────────────────
    @Override
    public void sendCancellationAlert(String to, Long bookingId) {
        String subject = "❌ Booking Cancelled — #" + bookingId;
        String body = buildCancellationHtml(bookingId);
        sendEmail(to, subject, body);
    }

    // ── HTML TEMPLATE BUILDERS ────────────────────────────────────

    private String buildBookingConfirmationHtml(Long bookingId,
                                                 String spotNumber,
                                                 String lotName,
                                                 String startTime,
                                                 String endTime,
                                                 Double estimatedFare) {
        Context context = new Context();
        context.setVariable("bookingId", bookingId);
        context.setVariable("lotName", lotName);
        context.setVariable("spotNumber", spotNumber);
        context.setVariable("startTime", startTime);
        context.setVariable("endTime", endTime);
        context.setVariable("estimatedFare", String.format("%.2f", estimatedFare));
        context.setVariable("userName", "Driver"); // Default
        
        // Use the base layout and inject the booking-confirmation content
        context.setVariable("templateName", "emails/booking-confirmation");
        
        return templateEngine.process("emails/base", context);
    }

    private String buildCheckInHtml(Long bookingId,
                                     String spotNumber,
                                     String lotName) {
        return """
                <!DOCTYPE html><html><body
                  style="font-family:Arial,sans-serif;padding:20px;">
                  <div style="max-width:600px;margin:auto;
                               background:#fff;border-radius:8px;
                               padding:30px;">
                    <h2 style="color:#34a853;">✅ Checked In!</h2>
                    <p>You have successfully checked into your parking spot.</p>
                    <p><strong>Booking ID:</strong> #%d</p>
                    <p><strong>Lot:</strong> %s</p>
                    <p><strong>Spot:</strong> %s</p>
                    <p style="color:#666;">
                      Enjoy your parking! — ParkEase Team
                    </p>
                  </div>
                </body></html>
                """.formatted(bookingId, lotName, spotNumber);
    }

    private String buildCheckOutHtml(Long bookingId,
                                      Double totalFare,
                                      String duration) {
        return """
                <!DOCTYPE html><html><body
                  style="font-family:Arial,sans-serif;padding:20px;">
                  <div style="max-width:600px;margin:auto;
                               background:#fff;border-radius:8px;
                               padding:30px;">
                    <h2 style="color:#1a73e8;">🚗 Checkout Complete!</h2>
                    <p>Thank you for using ParkEase.</p>
                    <p><strong>Booking ID:</strong> #%d</p>
                    <p><strong>Duration:</strong> %s</p>
                    <p><strong>Total Fare:</strong>
                      <span style="color:#1a73e8;font-weight:bold;">
                        ₹%.2f
                      </span>
                    </p>
                    <p style="color:#666;">See you next time!</p>
                  </div>
                </body></html>
                """.formatted(bookingId, duration, totalFare);
    }

    private String buildPaymentReceiptHtml(Long paymentId,
                                            String transactionId,
                                            Double amount,
                                            String paidAt) {
        return """
                <!DOCTYPE html><html><body
                  style="font-family:Arial,sans-serif;padding:20px;">
                  <div style="max-width:600px;margin:auto;
                               background:#fff;border-radius:8px;
                               padding:30px;">
                    <h2 style="color:#34a853;">
                      💳 Payment Successful!
                    </h2>
                    <p><strong>Payment ID:</strong> #%d</p>
                    <p><strong>Transaction ID:</strong> %s</p>
                    <p><strong>Amount Paid:</strong>
                      <span style="color:#34a853;font-weight:bold;">
                        ₹%.2f
                      </span>
                    </p>
                    <p><strong>Date & Time:</strong> %s</p>
                    <p style="color:#666;">
                      Payment processed securely via Razorpay.
                    </p>
                  </div>
                </body></html>
                """.formatted(paymentId, transactionId, amount, paidAt);
    }

    private String buildRefundHtml(Long bookingId, Double refundAmount) {
        return """
                <!DOCTYPE html><html><body
                  style="font-family:Arial,sans-serif;padding:20px;">
                  <div style="max-width:600px;margin:auto;
                               background:#fff;border-radius:8px;
                               padding:30px;">
                    <h2 style="color:#fbbc04;">💰 Refund Processed</h2>
                    <p>Your refund has been initiated.</p>
                    <p><strong>Booking ID:</strong> #%d</p>
                    <p><strong>Refund Amount:</strong>
                      <span style="color:#fbbc04;font-weight:bold;">
                        ₹%.2f
                      </span>
                    </p>
                    <p style="color:#666;">
                      Refund will credit in 5-7 business days.
                    </p>
                  </div>
                </body></html>
                """.formatted(bookingId, refundAmount);
    }

    private String buildCancellationHtml(Long bookingId) {
        return """
                <!DOCTYPE html><html><body
                  style="font-family:Arial,sans-serif;padding:20px;">
                  <div style="max-width:600px;margin:auto;
                               background:#fff;border-radius:8px;
                               padding:30px;">
                    <h2 style="color:#ea4335;">❌ Booking Cancelled</h2>
                    <p>Booking #%d has been cancelled.</p>
                    <p>If you paid a deposit, a refund will be processed.</p>
                    <p style="color:#666;">— ParkEase Team</p>
                  </div>
                </body></html>
                """.formatted(bookingId);
    }
}