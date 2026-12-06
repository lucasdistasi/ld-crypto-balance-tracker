package com.distasilucas.cryptobalancetracker.model.response

import io.swagger.v3.oas.annotations.media.Schema

@Schema(description = "A page of crypto price targets with pagination metadata")
data class PageCryptoPriceTargetResponse(
    @field:Schema(description = "Zero-based current page number", example = "0")
    val page: Int,

    @field:Schema(description = "Total number of pages", example = "2")
    val totalPages: Int,

    @field:Schema(description = "Total number of matching price targets", example = "11")
    val totalElements: Long,

    @field:Schema(description = "Number of price targets in this page", example = "10")
    val currentPageSize: Int,

    @field:Schema(description = "Whether another page follows this one", example = "true")
    val hasNextPage: Boolean,

    @field:Schema(description = "Whether a page precedes this one", example = "false")
    val hasPreviousPage: Boolean,

    @field:Schema(description = "Price targets on the requested page")
    val content: List<CryptoPriceTargetResponse>,
)
