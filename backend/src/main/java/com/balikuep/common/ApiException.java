package com.balikuep.common;

import org.springframework.http.HttpStatus;

/** An error whose message is safe to show to the person using the site. */
public class ApiException extends RuntimeException {

    private final HttpStatus status;

    public ApiException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }

    public HttpStatus getStatus() {
        return status;
    }
}
