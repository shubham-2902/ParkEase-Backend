package com.parkease.notification.config;

import com.twilio.Twilio;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;

import jakarta.annotation.PostConstruct;

/**
 * TwilioConfig — initializes Twilio SDK on application startup.
 *
 * HOW TO GET TWILIO CREDENTIALS:
 * 1. Go to: https://console.twilio.com
 * 2. Sign up for free trial ($15 credit)
 * 3. Get Account SID and Auth Token from dashboard
 * 4. Get a Twilio phone number (free trial gives one)
 * 5. Paste into application.yml
 *
 * FREE TRIAL LIMITATIONS:
 * - Can only SMS to verified numbers
 * - Message prefixed with "Sent from your Twilio trial account"
 * - Upgrade to paid for production use
 */
@Configuration
public class TwilioConfig {

    private static final Logger logger =
        LoggerFactory.getLogger(TwilioConfig.class);

    @Value("${twilio.account-sid}")
    private String accountSid;

    @Value("${twilio.auth-token}")
    private String authToken;

    @Value("${twilio.enabled:true}")
    private boolean twilioEnabled;

    @PostConstruct
    public void initTwilio() {
        if (twilioEnabled) {
            Twilio.init(accountSid, authToken);
            logger.info("Twilio SMS initialized successfully");
        } else {
            logger.info("Twilio SMS is DISABLED in configuration");
        }
    }
}