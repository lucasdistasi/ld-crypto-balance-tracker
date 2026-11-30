package com.distasilucas.cryptobalancetracker.model.response

data class TransactionHoldingsResponse(
    val sellableHoldings: List<TransactionHoldingResponse>,
    val stablecoinHoldings: List<TransactionHoldingResponse>,
)
