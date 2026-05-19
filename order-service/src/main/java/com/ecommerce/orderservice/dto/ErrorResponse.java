package com.ecommerce.orderservice.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.*;

import java.time.LocalDateTime;

/**
 * ErrorResponse DTO for standardized error responses across the API.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString
public class ErrorResponse {

    private int status;

    private String message;

    private String error;

    @JsonProperty("error_code")
    private String errorCode;

    private String path;

    @JsonProperty("timestamp")
    private LocalDateTime timestamp;

    private String trace;

}

