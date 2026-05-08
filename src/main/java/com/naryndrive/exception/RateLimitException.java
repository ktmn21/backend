package com.naryndrive.exception;

public class RateLimitException extends RuntimeException {
    public RateLimitException() {
        super("Too many requests. Please slow down.");
    }
}
