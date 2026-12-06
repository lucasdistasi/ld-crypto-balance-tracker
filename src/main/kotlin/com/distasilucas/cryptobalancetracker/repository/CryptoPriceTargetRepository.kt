package com.distasilucas.cryptobalancetracker.repository

import com.distasilucas.cryptobalancetracker.entity.CryptoPriceTargetEntity
import org.springframework.data.jpa.repository.JpaRepository
import java.math.BigDecimal
import java.util.UUID

interface CryptoPriceTargetRepository : JpaRepository<CryptoPriceTargetEntity, UUID> {

    fun countByCoinGeckoId(coinGeckoId: String): Long

    fun existsByCoinGeckoIdAndTargetPrice(coinGeckoId: String, targetPrice: BigDecimal): Boolean

    fun existsByCoinGeckoIdAndTargetPriceAndIdNot(
        coinGeckoId: String,
        targetPrice: BigDecimal,
        id: UUID,
    ): Boolean
}
