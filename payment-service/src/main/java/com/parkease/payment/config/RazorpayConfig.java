package com.parkease.payment.config;

import com.razorpay.RazorpayClient;
import com.razorpay.RazorpayException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * RazorpayConfig — creates singleton RazorpayClient bean.
 *
 * RazorpayClient is thread-safe.
 * It authenticates all API calls to Razorpay using
 * your key_id and key_secret.
 *
 * HOW TO GET KEYS:
 * 1. Go to https://dashboard.razorpay.com
 * 2. Settings → API Keys → Generate Test Key
 * 3. Copy key_id and key_secret to application.yml
 *
 * TEST MODE: Use rzp_test_* keys (no real money charged)
 * LIVE MODE: Use rzp_live_* keys (real transactions)
 */
@Configuration
public class RazorpayConfig {

    private static final Logger logger =
        LoggerFactory.getLogger(RazorpayConfig.class);

    @Value("${razorpay.key-id}")
    private String keyId;

    @Value("${razorpay.key-secret}")
    private String keySecret;

    /**
     * Creates authenticated RazorpayClient bean.
     * This client is injected into PaymentServiceImpl
     * and used for all Razorpay API calls.
     */
    @Bean
    public RazorpayClient razorpayClient() throws RazorpayException {
        logger.info("Initializing Razorpay client with key: {}***",
            keyId.substring(0, Math.min(keyId.length(), 10)));
        return new RazorpayClient(keyId, keySecret);
    }
}