package com.distasilucas.cryptobalancetracker.service

import com.distasilucas.cryptobalancetracker.model.command.TransferCryptoCommand
import com.distasilucas.cryptobalancetracker.repository.CryptoHoldingRepository
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Propagation
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.server.ResponseStatusException

@Service
class CryptoTransferService(
    private val platformService: PlatformService,
    private val cryptoService: CryptoService,
    private val cryptoHoldingRepository: CryptoHoldingRepository,
    private val transactionService: CryptoTransferTransactionService,
) {

    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    fun transfer(command: TransferCryptoCommand) {
        if (transactionService.isCompletedRetry(command)) return

        val sourceReference = cryptoHoldingRepository.findTransferSourceReferenceById(command.holdingId)
            ?: throw ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Holding with id ${command.holdingId} not found",
            )
        val sourcePlatformId = sourceReference.platformId
        val sourcePlatform = platformService.getPlatformEntityByIdOrThrow(sourcePlatformId)
        platformService.getPlatformEntityByIdOrThrow(command.targetPlatformId)

        if (sourcePlatformId == command.targetPlatformId) {
            throw ResponseStatusException(HttpStatus.BAD_REQUEST, "Source and target platforms must be different")
        }

        command.fee?.let { fee ->
            cryptoService.retrieveCryptoByIds(fee.asset.coinGeckoId, fee.asset.coinMarketCapId)
        }

        transactionService.transfer(command, sourceReference, sourcePlatform)
    }
}
