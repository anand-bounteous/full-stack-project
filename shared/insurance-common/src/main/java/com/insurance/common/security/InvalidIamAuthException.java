package com.insurance.common.security;

/** The X-Iam-Auth header is missing, malformed, expired, or rejected by STS. Maps to HTTP 401. */
public class InvalidIamAuthException extends RuntimeException {

    public InvalidIamAuthException(String message) {
        super(message);
    }
}
