package com.parkease.payment.exception;
public class SignatureVerificationException extends RuntimeException {
    public SignatureVerificationException(String message) { super(message); }
}