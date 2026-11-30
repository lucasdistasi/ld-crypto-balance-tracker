package com.distasilucas.cryptobalancetracker.entity

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.Index
import jakarta.persistence.Table
import java.time.Instant

@Entity
@Table(
    name = "crypto_transaction_idempotency",
    indexes = [Index(name = "idx_crypto_transaction_idempotency_created_at", columnList = "created_at")],
)
class CryptoTransactionIdempotencyEntity(
    @Id
    @Column(name = "idempotency_key", nullable = false, length = 255)
    var idempotencyKey: String,

    @Column(name = "request_fingerprint", nullable = false, length = 64)
    var requestFingerprint: String,

    @Column(name = "created_at", nullable = false, updatable = false)
    var createdAt: Instant = Instant.now(),
)
