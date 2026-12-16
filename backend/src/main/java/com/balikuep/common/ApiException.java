package com.balikuep.common;

import org.springframework.http.HttpStatus;

import java.util.Map;

/** An error whose message is safe to show to the person using the site. */
public class ApiException extends RuntimeException {

    private final HttpStatus status;
    private final Map<String, String> fields;

    public ApiException(HttpStatus status, String message) {
        this(status, message, null);
    }

    private ApiException(HttpStatus status, String message, Map<String, String> fields) {
        super(message);
        this.status = status;
        this.fields = fields;
    }

    /** A problem with one form field, shown next to that field. */
    public static ApiException field(String name, String problem) {
        return new ApiException(HttpStatus.BAD_REQUEST, ApiError.CHECK_FIELDS, Map.of(name, problem));
    }

    public HttpStatus getStatus() {
        return status;
    }

    public Map<String, String> getFields() {
        return fields;
    }
}
