package com.distasilucas.cryptobalancetracker.repository

import com.distasilucas.cryptobalancetracker.entity.CryptoHoldingEntity
import com.distasilucas.cryptobalancetracker.entity.PlatformEntity
import jakarta.persistence.LockModeType
import org.springframework.data.jpa.repository.EntityGraph
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Lock
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.util.UUID

data class CoinGeckoIdQuantity(
    val coinGeckoId: String,
    val quantity: BigDecimal,
)

interface CryptoHoldingRepository : JpaRepository<CryptoHoldingEntity, UUID> {

    @EntityGraph(attributePaths = ["platform"])
    @Query(
        """
            SELECT holding
            FROM CryptoHoldingEntity holding
            WHERE holding.id = :holdingId
        """,
    )
    fun findByIdWithPlatform(@Param("holdingId") holdingId: UUID): CryptoHoldingEntity?

    @EntityGraph(attributePaths = ["platform"])
    @Query("SELECT holding FROM CryptoHoldingEntity holding")
    fun findAllWithPlatform(): List<CryptoHoldingEntity>

    @EntityGraph(attributePaths = ["platform"])
    fun findAllByCoinGeckoId(coinGeckoId: String): List<CryptoHoldingEntity>

    // TODO: This sum runs in the database, while the other insights calculate in memory. Analyze and decide
    // decide whether we should use one approach consistently. I don't like delegating calculations to a database,
    // but I could be wrong.
    @Query(
        """
            SELECT COALESCE(SUM(holding.holding), 0)
            FROM CryptoHoldingEntity holding
            WHERE holding.coinGeckoId = :coinGeckoId
              AND holding.holding > 0
        """,
    )
    fun sumPositiveHoldingsByCoinGeckoId(@Param("coinGeckoId") coinGeckoId: String): BigDecimal

    @Query(
        """
            SELECT new com.distasilucas.cryptobalancetracker.repository.CoinGeckoIdQuantity(
                holding.coinGeckoId,
                SUM(holding.holding)
            )
            FROM CryptoHoldingEntity holding
            WHERE holding.coinGeckoId IN :coinGeckoIds
              AND holding.holding > 0
            GROUP BY holding.coinGeckoId
        """,
    )
    fun sumPositiveHoldingsByCoinGeckoIds(
        @Param("coinGeckoIds") coinGeckoIds: Set<String>,
    ): List<CoinGeckoIdQuantity>

    fun findAllByPlatform(platform: PlatformEntity): List<CryptoHoldingEntity>

    @Query(
        """
            SELECT holding.coinGeckoId AS coinGeckoId,
                   holding.coinMarketCapId AS coinMarketCapId,
                   holding.platform.id AS platformId
            FROM CryptoHoldingEntity holding
            WHERE holding.id = :holdingId
        """,
    )
    fun findTransferSourceReferenceById(
        @Param("holdingId") holdingId: UUID,
    ): TransferSourceReference?

    fun findByCoinGeckoIdAndCoinMarketCapIdAndPlatform(
        coinGeckoId: String,
        coinMarketCapId: Long,
        platform: PlatformEntity
    ): CryptoHoldingEntity?

    /**
     * Finds a holding by both asset IDs and the platform, and locks the matching row for writing.
     *
     * Use inside a transaction when you need to validate and then change the balance. The lock
     * prevents another operation from modifying the same row before the transaction completes.
     *
     * @param coinGeckoId CoinGecko ID of the asset.
     * @param coinMarketCapId CoinMarketCap ID of the asset.
     * @param platformId ID of the platform that owns the holding.
     * @return The matching holding, or `null` if no exact match exists. No row is locked when the
     *         result is `null`.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query(
        """
            SELECT holding
            FROM CryptoHoldingEntity holding
            WHERE holding.coinGeckoId = :coinGeckoId
              AND holding.coinMarketCapId = :coinMarketCapId
              AND holding.platform.id = :platformId
        """,
    )
    fun findHoldingForUpdate(
        @Param("coinGeckoId") coinGeckoId: String,
        @Param("coinMarketCapId") coinMarketCapId: Long,
        @Param("platformId") platformId: UUID,
    ): CryptoHoldingEntity?

    /**
     * Atomically adds quantity to a holding, creating the row on first call.
     * The unique (coingecko_id, coinmarketcap_id, platform_id) constraint is
     * the conflict target, so concurrent first-time and incremental writes
     * are serialized by PostgreSQL instead of racing. On the DO UPDATE branch
     * PostgreSQL acquires a row-level lock (FOR UPDATE semantics) on the
     * conflicting row, giving us pessimistic locking without an extra round-trip.
     *
     * @param id ID to use if a new holding row is created; ignored when updating an existing row.
     * @param coinGeckoId CoinGecko ID of the asset.
     * @param coinMarketCapId CoinMarketCap ID of the asset.
     * @param quantity Amount to add to the holding.
     * @param platformId ID of the platform that owns the holding.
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
     *
     * @param id ID to use if a new holding row is created; ignored when updating an existing row.
     * @param coinGeckoId CoinGecko ID of the asset.
     * @param coinMarketCapId CoinMarketCap ID of the asset.
     * @param quantity Absolute balance to store.
     * @param platformId ID of the platform that owns the holding.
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

interface TransferSourceReference {
    val coinGeckoId: String
    val coinMarketCapId: Long
    val platformId: UUID
}
