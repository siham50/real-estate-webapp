package com.realestate.backend.service;

public class MessageRateLimitException extends RuntimeException {
    public MessageRateLimitException(String message) { super(message); }
}
