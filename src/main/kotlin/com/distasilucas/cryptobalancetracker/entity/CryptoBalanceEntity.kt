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
import java.math.BigDecimal
import java.util.*

@Entity
@Table(
    name = "crypto_balances",
    uniqueConstraints = [UniqueConstraint(
        name = "uq_crypto_balance_platform",
        columnNames = ["coingecko_id", "coinmarketcap_id", "platform_id"]
    )]
)
class CryptoBalanceEntity(
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    var id: UUID? = null,

    @Column(name = "coingecko_id", nullable = false, length = 255)
    var coinGeckoId: String,

    @Column(name = "coinmarketcap_id", nullable = false)
    var coinMarketCapId: Long,

    @Column(name = "quantity", nullable = false, precision = 38, scale = 18)
    var quantity: BigDecimal,

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "platform_id", nullable = false)
    var platform: PlatformEntity
) {
    override fun toString() =
        "CryptoBalanceEntity(id=$id, coinGeckoId='$coinGeckoId', coinMarketCapId=$coinMarketCapId, quantity=$quantity, platformId=${platform.id})"
}
