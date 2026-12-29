package com.distasilucas.cryptobalancetracker.controller.swagger

import com.distasilucas.cryptobalancetracker.model.request.PlatformRequest
import com.distasilucas.cryptobalancetracker.model.response.ErrorResponse
import com.distasilucas.cryptobalancetracker.model.response.PlatformResponse
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.Parameter
import io.swagger.v3.oas.annotations.media.ArraySchema
import io.swagger.v3.oas.annotations.media.Content
import io.swagger.v3.oas.annotations.media.ExampleObject
import io.swagger.v3.oas.annotations.media.Schema
import io.swagger.v3.oas.annotations.parameters.RequestBody as ApiRequestBody
import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.validation.Valid
import org.springframework.http.ResponseEntity
import java.util.UUID

@Tag(name = "Platforms", description = "Platform account management")
interface PlatformControllerAPI {

    @Operation(operationId = "getPlatform", summary = "Get platform by ID")
    @ApiResponse(
        responseCode = "200",
        description = "Platform returned successfully",
        content = [Content(
            mediaType = "application/json",
            schema = Schema(implementation = PlatformResponse::class),
            examples = [ExampleObject(
                name = "Success",
                value = """
                {
                  "id": "3f1d4e8a-4b2c-4d9e-9f3a-1c2b3d4e5f60",
                  "name": "BINANCE",
                  "type": "CEX",
                  "canEdit": true,
                  "canDelete": true
                }
                """
            )]
        )]
    )
    @ApiResponse(
        responseCode = "404",
        description = "Platform not found",
        content = [Content(
            mediaType = "application/problem+json",
            schema = Schema(implementation = ErrorResponse::class),
            examples = [ExampleObject(
                name = "Platform not found",
                value = """
                {
                  "type": "about:blank",
                  "title": "Not Found",
                  "status": 404,
                  "detail": "Platform with id 3f1d4e8a-4b2c-4d9e-9f3a-1c2b3d4e5f60 not found",
                  "errors": ["Platform with id 3f1d4e8a-4b2c-4d9e-9f3a-1c2b3d4e5f60 not found"]
                }
                """
            )]
        )]
    )
    @ApiResponse(
        responseCode = "400",
        description = "The platform ID is not a valid UUID",
        content = [Content(
            mediaType = "application/problem+json",
            schema = Schema(implementation = ErrorResponse::class),
            examples = [ExampleObject(
                name = "Invalid platform ID",
                value = """
                {
                  "type": "about:blank",
                  "title": "Bad Request",
                  "status": 400,
                  "detail": "Invalid value not-a-uuid for id",
                  "errors": ["Invalid value not-a-uuid for id"]
                }
                """
            )]
        )]
    )
    @ApiResponse(
        responseCode = "500",
        description = "Unknown error",
        content = [Content(
            mediaType = "application/problem+json",
            schema = Schema(implementation = ErrorResponse::class),
            examples = [ExampleObject(
                name = "Unknown error",
                value = """
                {
                  "type": "about:blank",
                  "title": "Internal Server Error",
                  "status": 500,
                  "detail": "An unknown error occurred",
                  "errors": ["An unknown error occurred"]
                }
                """
            )]
        )]
    )
    fun getPlatformById(
        @Parameter(description = "Platform UUID.", example = "3f1d4e8a-4b2c-4d9e-9f3a-1c2b3d4e5f60", required = true)
        id: UUID,
    ): ResponseEntity<PlatformResponse>

    @Operation(operationId = "getPlatforms", summary = "Get all platforms")
    @ApiResponse(
        responseCode = "200",
        description = "All platforms returned successfully",
        content = [Content(
            mediaType = "application/json",
            array = ArraySchema(schema = Schema(implementation = PlatformResponse::class)),
            examples = [ExampleObject(
                name = "Success",
                value = """
                [
                  {
                    "id": "3f1d4e8a-4b2c-4d9e-9f3a-1c2b3d4e5f60",
                    "name": "BINANCE",
                    "type": "CEX",
                    "canEdit": true,
                    "canDelete": true
                  }
                ]
                """
            )]
        )]
    )
    @ApiResponse(responseCode = "204", description = "No platforms exist")
    @ApiResponse(
        responseCode = "500",
        description = "Unknown error",
        content = [Content(
            mediaType = "application/problem+json",
            schema = Schema(implementation = ErrorResponse::class),
            examples = [ExampleObject(
                name = "Unknown error",
                value = """
                {
                  "type": "about:blank",
                  "title": "Internal Server Error",
                  "status": 500,
                  "detail": "An unknown error occurred",
                  "errors": ["An unknown error occurred"]
                }
                """
            )]
        )]
    )
    fun getAllPlatforms(): ResponseEntity<List<PlatformResponse>>

    @Operation(operationId = "createPlatform", summary = "Create a platform")
    @ApiResponse(
        responseCode = "201",
        description = "Platform created successfully",
        content = [Content(
            mediaType = "application/json",
            schema = Schema(implementation = PlatformResponse::class),
            examples = [ExampleObject(
                name = "Success",
                value = """
                {
                  "id": "3f1d4e8a-4b2c-4d9e-9f3a-1c2b3d4e5f60",
                  "name": "BINANCE",
                  "type": "CEX",
                  "canEdit": true,
                  "canDelete": true
                }
                """
            )]
        )]
    )
    @ApiResponse(
        responseCode = "400",
        description = "Invalid platform request",
        content = [Content(
            mediaType = "application/problem+json",
            schema = Schema(implementation = ErrorResponse::class),
            examples = [ExampleObject(
                name = "Invalid platform request",
                value = """
                {
                  "type": "about:blank",
                  "title": "Bad Request",
                  "status": 400,
                  "detail": "Validation failed for request body",
                  "errors": ["Platform name cannot be null or blank"]
                }
                """
            )]
        )]
    )
    @ApiResponse(
        responseCode = "409",
        description = "Platform already exists",
        content = [Content(
            mediaType = "application/problem+json",
            schema = Schema(implementation = ErrorResponse::class),
            examples = [ExampleObject(
                name = "Duplicate platform name",
                value = """
                {
                  "type": "about:blank",
                  "title": "Conflict",
                  "status": 409,
                  "detail": "Platform with name 'BINANCE' already exists",
                  "errors": ["Platform with name 'BINANCE' already exists"]
                }
                """
            )]
        )]
    )
    @ApiResponse(
        responseCode = "500",
        description = "Unknown error",
        content = [Content(
            mediaType = "application/problem+json",
            schema = Schema(implementation = ErrorResponse::class),
            examples = [ExampleObject(
                name = "Unknown error",
                value = """
                {
                  "type": "about:blank",
                  "title": "Internal Server Error",
                  "status": 500,
                  "detail": "An unknown error occurred",
                  "errors": ["An unknown error occurred"]
                }
                """
            )]
        )]
    )
    fun savePlatform(
        @ApiRequestBody(
            required = true,
            content = [Content(
                mediaType = "application/json",
                schema = Schema(implementation = PlatformRequest::class),
                examples = [ExampleObject(
                    name = "cex",
                    value = """
                        {
                          "name": "Binance",
                          "type": "CEX"
                        }
                    """
                )],
            )],
        )
        @Valid platformRequest: PlatformRequest,
    ): ResponseEntity<PlatformResponse>

    @Operation(operationId = "updatePlatform", summary = "Update platform")
    @ApiResponse(
        responseCode = "200",
        description = "Platform updated successfully",
        content = [Content(
            mediaType = "application/json",
            schema = Schema(implementation = PlatformResponse::class),
            examples = [ExampleObject(
                name = "Success",
                value = """
                    {
                      "id": "3f1d4e8a-4b2c-4d9e-9f3a-1c2b3d4e5f60",
                      "name": "COINBASE",
                      "type": "DEX",
                      "canEdit": true,
                      "canDelete": true
                    }
                """
            )]
        )]
    )
    @ApiResponse(
        responseCode = "400",
        description = "Invalid platform ID or request",
        content = [Content(
            mediaType = "application/problem+json",
            schema = Schema(implementation = ErrorResponse::class),
            examples = [
                ExampleObject(
                    name = "Invalid platform ID",
                    value = """
                        {
                          "type": "about:blank",
                          "title": "Bad Request",
                          "status": 400,
                          "detail": "Invalid value not-a-uuid for id",
                          "errors": ["Invalid value not-a-uuid for id"]
                        }
                    """
                ),
                ExampleObject(
                    name = "Invalid platform request",
                    value = """
                        {
                          "type": "about:blank",
                          "title": "Bad Request",
                          "status": 400,
                          "detail": "Validation failed for request body",
                          "errors": ["Platform name cannot be null or blank"]
                        }
                    """
                ),
            ],
        )]
    )
    @ApiResponse(
        responseCode = "404",
        description = "Platform not found",
        content = [Content(
            mediaType = "application/problem+json",
            schema = Schema(implementation = ErrorResponse::class),
            examples = [ExampleObject(
                name = "Platform not found",
                value = """
                    {
                      "type": "about:blank",
                      "title": "Not Found",
                      "status": 404,
                      "detail": "Platform with id 3f1d4e8a-4b2c-4d9e-9f3a-1c2b3d4e5f60 not found",
                      "errors": ["Platform with id 3f1d4e8a-4b2c-4d9e-9f3a-1c2b3d4e5f60 not found"]
                    }
                """
            )]
        )]
    )
    @ApiResponse(
        responseCode = "409",
        description = "Platform has holdings or the requested name already exists",
        content = [Content(
            mediaType = "application/problem+json",
            schema = Schema(implementation = ErrorResponse::class),
            examples = [
                ExampleObject(
                    name = "Platform has holdings",
                    value = """
                        {
                          "type": "about:blank",
                          "title": "Conflict",
                          "status": 409,
                          "detail": "Platform with id 3f1d4e8a-4b2c-4d9e-9f3a-1c2b3d4e5f60 has associated crypto holdings and cannot be updated",
                          "errors": ["Platform with id 3f1d4e8a-4b2c-4d9e-9f3a-1c2b3d4e5f60 has associated crypto holdings and cannot be updated"]
                        }
                    """
                ),
                ExampleObject(
                    name = "Duplicate platform name",
                    value = """
                        {
                          "type": "about:blank",
                          "title": "Conflict",
                          "status": 409,
                          "detail": "Platform with name 'COINBASE' already exists",
                          "errors": ["Platform with name 'COINBASE' already exists"]
                        }
                    """
                )
            ]
        )]
    )
    @ApiResponse(
        responseCode = "500",
        description = "Unknown error",
        content = [Content(
            mediaType = "application/problem+json",
            schema = Schema(implementation = ErrorResponse::class),
            examples = [ExampleObject(
                name = "Unknown error",
                value = """
                    {
                      "type": "about:blank",
                      "title": "Internal Server Error",
                      "status": 500,
                      "detail": "An unknown error occurred",
                      "errors": ["An unknown error occurred"]
                    }
                """
            )]
        )]
    )
    fun updatePlatform(
        @Parameter(description = "Platform UUID.", example = "3f1d4e8a-4b2c-4d9e-9f3a-1c2b3d4e5f60", required = true)
        id: UUID,
        @ApiRequestBody(
            required = true,
            content = [Content(
                mediaType = "application/json",
                schema = Schema(implementation = PlatformRequest::class),
                examples = [ExampleObject(
                    name = "platform",
                    value = """
                        {
                          "name": "Cold Wallet",
                          "type": "COLD_WALLET"
                        }
                    """
                )],
            )],
        )
        @Valid platformRequest: PlatformRequest,
    ): ResponseEntity<PlatformResponse>

    @Operation(operationId = "deletePlatform", summary = "Delete platform")
    @ApiResponse(responseCode = "204", description = "Platform deleted or already absent")
    @ApiResponse(
        responseCode = "400",
        description = "Invalid platform ID",
        content = [Content(
            mediaType = "application/problem+json",
            schema = Schema(implementation = ErrorResponse::class),
            examples = [ExampleObject(
                name = "Invalid platform ID",
                value = """
                    {
                      "type": "about:blank",
                      "title": "Bad Request",
                      "status": 400,
                      "detail": "Invalid value not-a-uuid for id",
                      "errors": ["Invalid value not-a-uuid for id"]
                    }
                """
            )],
        )]
    )
    @ApiResponse(
        responseCode = "409",
        description = "Platform has crypto holdings and cannot be deleted",
        content = [Content(
            mediaType = "application/problem+json",
            schema = Schema(implementation = ErrorResponse::class),
            examples = [ExampleObject(
                name = "Platform has holdings",
                value = """
                    {
                      "type": "about:blank",
                      "title": "Conflict",
                      "status": 409,
                      "detail": "Platform with id 3f1d4e8a-4b2c-4d9e-9f3a-1c2b3d4e5f60 has associated crypto holdings and cannot be deleted",
                      "errors": ["Platform with id 3f1d4e8a-4b2c-4d9e-9f3a-1c2b3d4e5f60 has associated crypto holdings and cannot be deleted"]
                    }
                """
            )]
        )]
    )
    @ApiResponse(
        responseCode = "500",
        description = "Unknown error",
        content = [Content(
            mediaType = "application/problem+json",
            schema = Schema(implementation = ErrorResponse::class),
            examples = [ExampleObject(
                name = "Unknown error",
                value = """
                    {
                      "type": "about:blank",
                      "title": "Internal Server Error",
                      "status": 500,
                      "detail": "An unknown error occurred",
                      "errors": ["An unknown error occurred"]
                    }
                """
            )]
        )]
    )
    fun deletePlatform(
        @Parameter(description = "Platform UUID.", example = "3f1d4e8a-4b2c-4d9e-9f3a-1c2b3d4e5f60", required = true)
        id: UUID,
    ): ResponseEntity<Unit>
}
