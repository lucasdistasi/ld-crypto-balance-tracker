package com.distasilucas.cryptobalancetracker.entity

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table
import jakarta.persistence.UniqueConstraint
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Positive
import java.math.BigDecimal
import java.util.UUID

@Entity
@Table(
    name = "crypto_price_targets",
    uniqueConstraints = [
        UniqueConstraint(
            name = "uq_crypto_price_targets_coingecko_target_price",
            columnNames = ["coingecko_id", "target_price"],
        ),
    ],
)
class CryptoPriceTargetEntity(
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    var id: UUID? = null,

    @field:NotBlank
    @Column(name = "coingecko_id", nullable = false, length = 255)
    var coinGeckoId: String,

    @field:Positive
    @Column(name = "coinmarketcap_id", nullable = false)
    var coinMarketCapId: Long,

    @field:Positive
    @Column(name = "target_price", nullable = false, precision = 38, scale = 18)
    var targetPrice: BigDecimal,
)
