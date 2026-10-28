package com.distasilucas.cryptobalancetracker.model.response

import io.swagger.v3.oas.annotations.media.Schema

// This data class is used only for Swagger (OpenAPI) documentation purposes.
// In runtime, the application returns a ProblemDetail object with custom properties (e.g., "errors").
// Since "errors" is added dynamically via setProperty and is not an actual field of ProblemDetail,
// it won't appear in Swagger-generated schemas unless we define it here explicitly.

@Schema(description = "Standardized error response based on RFC 9457 (Problem Details for HTTP APIs)")
data class ErrorResponse(
    @field:Schema(
        description = "A URI reference that identifies the problem type. If omitted, it defaults to about:blank.",
        example = "about:blank",
        format = "uri-reference",
        requiredMode = Schema.RequiredMode.NOT_REQUIRED
    )
    val type: String? = null,

    @field:Schema(
        description = "A short, human-readable summary of the HTTP status code.",
        example = "Not Found"
    )
    val title: String,

    @field:Schema(
        description = "The HTTP status code for this occurrence of the problem.",
        example = "400"
    )
    val status: Int,

    @field:Schema(
        description = "A detailed explanation specific to this occurrence of the problem.",
        example = "Invalid fields."
    )
    val detail: String,

    @field:Schema(
        description = "A URI reference that identifies the specific occurrence of the problem.",
        example = "/v1/platforms"
    )
    val instance: String,

    @field:Schema(
        description = "List of specific validation or domain errors related to the request.",
        example = """["Platform name cannot be null or blank", "Platform name contains invalid characters"]"""
    )
    val errors: List<String>
)
