package com.balikuep.common;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.Map;

/** The JSON body of every error. "fields" maps a form field to its problem. */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ApiError(String message, Map<String, String> fields) {

    public static final String CHECK_FIELDS = "Check the highlighted fields.";

    public ApiError(String message) {
        this(message, null);
    }
}
