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

    fun findFirstByOrderByDateAsc(): DateBalanceEntity?

    fun findFirstByOrderByDateDesc(): DateBalanceEntity?

    fun findAllByDateInOrderByDateAsc(dates: List<LocalDate>): List<DateBalanceEntity>

    /**
     * Writes both currency balances for a date atomically, so concurrent writers update the same row.
     */
    @Modifying
    @Transactional
    @Query(
        value = """
            INSERT INTO dates_balance (id, date, balance, btc_balance)
            VALUES (:id, :date, :balance, :btcBalance)
            ON CONFLICT (date)
            DO UPDATE SET
                balance = EXCLUDED.balance,
                btc_balance = EXCLUDED.btc_balance
        """,
        nativeQuery = true,
    )
    fun upsert(
        @Param("id") id: UUID,
        @Param("date") date: LocalDate,
        @Param("balance") balance: BigDecimal,
        @Param("btcBalance") btcBalance: BigDecimal?,
    )
}
