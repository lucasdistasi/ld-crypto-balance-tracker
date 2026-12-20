package com.distasilucas.cryptobalancetracker.model.external.transaction

import java.math.BigDecimal

data class CryptoSnapshotRequest(
    val currentPrice: BigDecimal,
    val quantity: BigDecimal,
)
