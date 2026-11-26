package com.distasilucas.cryptobalancetracker.repository

import com.distasilucas.cryptobalancetracker.entity.CryptoHoldingEntity
import com.distasilucas.cryptobalancetracker.entity.PlatformEntity
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.util.UUID

interface CryptoHoldingRepository : JpaRepository<CryptoHoldingEntity, UUID> {

    fun findAllByPlatform(platform: PlatformEntity): List<CryptoHoldingEntity>

    fun findByCoinGeckoIdAndCoinMarketCapIdAndPlatform(
        coinGeckoId: String,
        coinMarketCapId: Long,
        platform: PlatformEntity
    ): CryptoHoldingEntity?

    /**
     * Atomically adds quantity to a holding, creating the row on first call.
     * The unique (coingecko_id, coinmarketcap_id, platform_id) constraint is
     * the conflict target, so concurrent first-time and incremental writes
     * are serialized by PostgreSQL instead of racing. On the DO UPDATE branch
     * PostgreSQL acquires a row-level lock (FOR UPDATE semantics) on the
     * conflicting row, giving us pessimistic locking without an extra round-trip.
     */
    @Modifying
    @Transactional
    @Query(
        value = """
            INSERT INTO holdings (id, coingecko_id, coinmarketcap_id, holding, platform_id)
            VALUES (:id, :coingeckoId, :coinMarketCapId, :quantity, :platformId)
            ON CONFLICT (coingecko_id, coinmarketcap_id, platform_id)
            DO UPDATE SET holding = holdings.holding + EXCLUDED.holding
        """,
        nativeQuery = true,
    )
    fun upsertHolding(
        @Param("id") id: UUID,
        @Param("coingeckoId") coinGeckoId: String,
        @Param("coinMarketCapId") coinMarketCapId: Long,
        @Param("quantity") quantity: BigDecimal,
        @Param("platformId") platformId: UUID,
    )

    /**
     * Atomically replaces a holding balance, creating the row if absent.
     * Use for absolute balance edits; transaction quantity changes use [upsertHolding].
     */
    @Modifying
    @Transactional
    @Query(
        value = """
            INSERT INTO holdings (id, coingecko_id, coinmarketcap_id, holding, platform_id)
            VALUES (:id, :coinGeckoId, :coinMarketCapId, :quantity, :platformId)
            ON CONFLICT (coingecko_id, coinmarketcap_id, platform_id)
            DO UPDATE SET holding = EXCLUDED.holding
        """,
        nativeQuery = true,
    )
    fun setHolding(
        @Param("id") id: UUID,
        @Param("coinGeckoId") coinGeckoId: String,
        @Param("coinMarketCapId") coinMarketCapId: Long,
        @Param("quantity") quantity: BigDecimal,
        @Param("platformId") platformId: UUID,
    )
}
