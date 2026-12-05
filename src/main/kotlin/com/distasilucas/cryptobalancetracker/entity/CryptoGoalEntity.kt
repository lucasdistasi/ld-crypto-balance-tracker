package com.distasilucas.cryptobalancetracker.entity

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table
import jakarta.persistence.UniqueConstraint
import jakarta.validation.constraints.Positive
import java.math.BigDecimal
import java.util.UUID

@Entity
@Table(
    name = "crypto_goals",
    uniqueConstraints = [
        UniqueConstraint(name = "uq_crypto_goals_coingecko_id", columnNames = ["coingecko_id"]),
        UniqueConstraint(name = "uq_crypto_goals_coinmarketcap_id", columnNames = ["coinmarketcap_id"]),
    ],
)
class CryptoGoalEntity(
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    var id: UUID? = null,

    @Column(name = "coingecko_id", nullable = false, length = 255)
    var coinGeckoId: String,

    @Column(name = "coinmarketcap_id", nullable = false)
    var coinMarketCapId: Long,

    @field:Positive
    @Column(name = "target_quantity", nullable = false, precision = 38, scale = 18)
    var targetQuantity: BigDecimal,
)
