package com.distasilucas.cryptobalancetracker.controller.swagger

import com.distasilucas.cryptobalancetracker.model.request.PlatformRequest
import com.distasilucas.cryptobalancetracker.model.response.ErrorResponse
import com.distasilucas.cryptobalancetracker.model.response.PlatformResponse
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.media.Content
import io.swagger.v3.oas.annotations.media.Schema
import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.validation.Valid
import org.springframework.http.ResponseEntity

@Tag(name = "Platform Controller", description = "API endpoints for platform management")
interface PlatformControllerAPI {

    @Operation(summary = "Save platform")
    @ApiResponse(
        responseCode = "201",
        description = "Platform created successfully",
        content = [Content(
            mediaType = "application/json",
            schema = Schema(implementation = PlatformResponse::class)
        )]
    )
    @ApiResponse(
        responseCode = "400",
        description = "Invalid platform request",
        content = [Content(
            mediaType = "application/json",
            schema = Schema(implementation = ErrorResponse::class)
        )]
    )
    @ApiResponse(
        responseCode = "409",
        description = "Platform already exists",
        content = [Content(
            mediaType = "application/json",
            schema = Schema(implementation = ErrorResponse::class)
        )]
    )
    @ApiResponse(
        responseCode = "500",
        description = "Unknown error",
        content = [Content(
            mediaType = "application/json",
            schema = Schema(implementation = ErrorResponse::class)
        )]
    )
    fun savePlatform(@Valid platformRequest: PlatformRequest): ResponseEntity<PlatformResponse>
}