package com.distasilucas.cryptobalancetracker.repository

import com.distasilucas.cryptobalancetracker.entity.CryptoGoalEntity
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface CryptoGoalRepository : JpaRepository<CryptoGoalEntity, UUID> {

    fun existsByCoinGeckoIdOrCoinMarketCapId(coinGeckoId: String, coinMarketCapId: Long): Boolean
}
