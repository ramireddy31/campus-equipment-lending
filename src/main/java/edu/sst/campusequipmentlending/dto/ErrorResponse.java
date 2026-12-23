package edu.sst.campusequipmentlending.dto;

import java.util.Map;

/** Body of every error. "errors" maps a field or parameter name to its message, and is {} otherwise. */
public record ErrorResponse(
        int status,
        String message,
        String path,
        Map<String, String> errors
) {
}
