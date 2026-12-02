package com.distasilucas.cryptobalancetracker.repository

import com.distasilucas.cryptobalancetracker.entity.DateBalanceEntity
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.time.LocalDate
import java.util.UUID

interface DateBalanceRepository : JpaRepository<DateBalanceEntity, UUID> {

    fun findByDate(date: LocalDate): DateBalanceEntity?

    /**
     * Writes the balance for a date atomically, so concurrent writers update the same row.
     */
    @Modifying
    @Transactional
    @Query(
        value = """
            INSERT INTO dates_balance (id, date, usd_balance)
            VALUES (:id, :date, :usdBalance)
            ON CONFLICT (date)
            DO UPDATE SET usd_balance = EXCLUDED.usd_balance
        """,
        nativeQuery = true,
    )
    fun upsert(
        @Param("id") id: UUID,
        @Param("date") date: LocalDate,
        @Param("usdBalance") usdBalance: BigDecimal,
    )
}
