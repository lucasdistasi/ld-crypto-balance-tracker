package com.distasilucas.cryptobalancetracker.repository

import com.distasilucas.cryptobalancetracker.entity.CryptoTransactionIdempotencyEntity
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import org.springframework.transaction.annotation.Transactional
import java.time.Instant

interface CryptoTransactionIdempotencyRepository : JpaRepository<CryptoTransactionIdempotencyEntity, String> {

    @Modifying
    @Transactional
    @Query("DELETE FROM CryptoTransactionIdempotencyEntity entity WHERE entity.createdAt <= :cutoff")
    fun deleteCreatedAtOrBefore(@Param("cutoff") cutoff: Instant): Int

    /**
     * Attempts to register the idempotency key with this request's fingerprint.
     *
     * `ON CONFLICT DO NOTHING` lets only one request insert the key, even when requests arrive
     * concurrently. Returns `1` if inserted or `0` if the key already existed. On conflict, it does
     * not compare or replace the fingerprint; the caller must read the existing record to determine
     * whether this is an identical retry or a key reused for a different request.
     *
     * @param idempotencyKey Key that identifies this transaction request.
     * @param requestFingerprint Hash of the request contents, used by the caller to detect key reuse.
     * @return `1` if the key was inserted, or `0` if it already existed.
     */
    @Modifying
    @Query(
        value = """
            INSERT INTO crypto_transaction_idempotency (idempotency_key, request_fingerprint, created_at)
            VALUES (:idempotencyKey, :requestFingerprint, CURRENT_TIMESTAMP)
            ON CONFLICT (idempotency_key) DO NOTHING
        """,
        nativeQuery = true,
    )
    fun insertIfAbsent(
        @Param("idempotencyKey") idempotencyKey: String,
        @Param("requestFingerprint") requestFingerprint: String,
    ): Int
}
