package com.distasilucas.cryptobalancetracker.repository

import com.distasilucas.cryptobalancetracker.entity.PlatformEntity
import jakarta.persistence.LockModeType
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Lock
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.util.UUID

interface PlatformRepository : JpaRepository<PlatformEntity, UUID> {
    fun findByNameIgnoreCase(name: String): PlatformEntity?

    fun findByNameIgnoreCaseAndIdNot(name: String, id: UUID): PlatformEntity?

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query(
        """
        SELECT platform
        FROM PlatformEntity platform
        WHERE platform.id = :platformId
        """
    )
    fun findByIdForUpdate(@Param("platformId") platformId: UUID): PlatformEntity?

    /**
     * Checks whether a platform has any holdings. Call after [findByIdForUpdate]
     * inside the same transaction so the platform lock serializes this check
     * with concurrent holding inserts.
     */
    @Query(
        """
        SELECT CASE
                 WHEN EXISTS (
                     SELECT holding.id
                     FROM CryptoHoldingEntity holding
                     WHERE holding.platform.id = :platformId
                 ) THEN true
                 ELSE false
               END
        FROM PlatformEntity platform
        WHERE platform.id = :platformId
        """
    )
    fun hasAssociatedHoldings(@Param("platformId") platformId: UUID): Boolean

    @Query(
        """
        SELECT DISTINCT holding.platform.id
        FROM CryptoHoldingEntity holding
        WHERE holding.platform.id IN :platformIds
        """
    )
    fun findPlatformIdsWithAssociatedHoldings(
        @Param("platformIds") platformIds: Collection<UUID>
    ): Set<UUID>
}
