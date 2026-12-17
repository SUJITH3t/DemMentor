package com.denmentor.exception;

import org.springframework.http.HttpStatus;

public class SubscriptionRequiredException extends ApiException {
    public SubscriptionRequiredException(String message) {
        super(HttpStatus.PAYMENT_REQUIRED, message);
    }
}

