package com.distasilucas.cryptobalancetracker.repository

import com.distasilucas.cryptobalancetracker.entity.OutboxEntity
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.util.UUID

interface OutboxRepository : JpaRepository<OutboxEntity, UUID> {

    @Modifying
    @Transactional
    @Query("DELETE FROM OutboxEntity entity WHERE entity.createdAt <= :cutoff")
    fun deleteCreatedAtOrBefore(@Param("cutoff") cutoff: Instant): Int
}
