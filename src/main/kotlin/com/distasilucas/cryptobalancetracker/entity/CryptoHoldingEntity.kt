package com.distasilucas.cryptobalancetracker.entity

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.FetchType
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.JoinColumn
import jakarta.persistence.ManyToOne
import jakarta.persistence.Table
import jakarta.persistence.UniqueConstraint
import jakarta.validation.constraints.Positive
import java.math.BigDecimal
import java.util.UUID

@Entity
@Table(
    name = "holdings",
    uniqueConstraints = [
        UniqueConstraint(
            name = "uq_holdings_coingecko_coinmarketcap_platform",
            columnNames = ["coingecko_id", "coinmarketcap_id", "platform_id"]
        ),
        UniqueConstraint(
            name = "uq_holdings_coingecko_platform",
            columnNames = ["coingecko_id", "platform_id"]
        ),
        UniqueConstraint(
            name = "uq_holdings_coinmarketcap_platform",
            columnNames = ["coinmarketcap_id", "platform_id"]
        ),
    ]
)
class CryptoHoldingEntity(
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    var id: UUID? = null,

    @Column(name = "coingecko_id", nullable = false, length = 255)
    var coinGeckoId: String,

    @Column(name = "coinmarketcap_id", nullable = false)
    var coinMarketCapId: Long,

    @field:Positive
    @Column(name = "holding", nullable = false, precision = 38, scale = 18)
    var holding: BigDecimal,

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "platform_id", nullable = false)
    var platform: PlatformEntity
) {

    override fun toString() =
        "CryptoHoldingEntity(id=$id, coinGeckoId='$coinGeckoId', coinMarketCapId=$coinMarketCapId, holding=$holding, platformId=${platform.id})"
}
