package com.distasilucas.cryptobalancetracker.entity

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.math.BigDecimal
import java.time.LocalDate
import java.util.UUID

@Entity
@Table(name = "dates_balance")
class DateBalanceEntity(
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    var id: UUID? = null,

    @Column(name = "date", nullable = false, unique = true)
    var date: LocalDate,

    @Column(name = "balance", nullable = false, precision = 19, scale = 4)
    var balance: BigDecimal,

    @Column(name = "btc_balance", nullable = true, precision = 16, scale = 8)
    var btcBalance: BigDecimal? = null,
) {

    override fun toString() = "DateBalanceEntity(id=$id, date=$date, balance=$balance, btcBalance=$btcBalance)"
}
