package com.distasilucas.cryptobalancetracker.model

data class CryptoTransactionHoldings(
    val sellableHoldings: List<CryptoTransactionHolding>,
    val stablecoinHoldings: List<CryptoTransactionHolding>,
)
