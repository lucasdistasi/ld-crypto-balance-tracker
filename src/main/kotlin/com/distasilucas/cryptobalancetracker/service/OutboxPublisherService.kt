package com.distasilucas.cryptobalancetracker.service

import com.distasilucas.cryptobalancetracker.entity.OutboxEntity
import com.distasilucas.cryptobalancetracker.model.external.kafka.CryptoTransaction
import com.distasilucas.cryptobalancetracker.repository.OutboxRepository
import io.github.oshai.kotlinlogging.KotlinLogging
import org.springframework.stereotype.Service
import tools.jackson.databind.ObjectMapper

@Service
class OutboxPublisherService(
    private val outboxRepository: OutboxRepository,
    private val objectMapper: ObjectMapper
) {

    private val log = KotlinLogging.logger("OutboxPublisherService")

    fun publishOutboxEvent(aggregateId: String, topic: String, type: String, payload: CryptoTransaction) {
        log.debug { "Storing outbox event in topic $topic" }

        val outboxEntity = OutboxEntity(
            aggregateId = aggregateId,
            topic = topic,
            type = type,
            payload = objectMapper.writeValueAsString(payload)
        )

        outboxRepository.save(outboxEntity)
    }
}
