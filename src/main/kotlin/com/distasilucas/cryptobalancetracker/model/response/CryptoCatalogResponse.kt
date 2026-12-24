package com.distasilucas.cryptobalancetracker.model.response

import io.swagger.v3.oas.annotations.media.Schema

@Schema(description = "Catalog of distinct cryptos with positive holdings")
data class CryptoCatalogResponse(
    @field:Schema(description = "Cryptos in the catalog")
    val cryptos: List<CryptoCatalogCryptoResponse>,
)

@Schema(description = "Crypto identity and display metadata")
data class CryptoCatalogCryptoResponse(
    @field:Schema(description = "CoinGecko crypto ID", example = "bitcoin")
    val coinGeckoId: String,

    @field:Schema(description = "CoinMarketCap crypto ID", example = "1")
    val coinMarketCapId: Long,

    @field:Schema(description = "Full crypto name; null when metadata is unavailable", example = "Bitcoin", nullable = true)
    val name: String?,

    @field:Schema(description = "Crypto ticker; null when metadata is unavailable", example = "BTC", nullable = true)
    val ticker: String?,

    @field:Schema(description = "Crypto image URL; null when unavailable", example = "https://example.com/bitcoin.png", nullable = true)
    val image: String?,
)
