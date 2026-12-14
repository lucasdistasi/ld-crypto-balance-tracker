package com.distasilucas.cryptobalancetracker.validation.crypto

import com.distasilucas.cryptobalancetracker.model.request.AssetRequest
import com.distasilucas.cryptobalancetracker.model.request.CreateCryptoGoalRequest
import com.distasilucas.cryptobalancetracker.model.request.CreateCryptoPriceTargetRequest
import com.distasilucas.cryptobalancetracker.model.request.CryptoTransactionRequest
import com.distasilucas.cryptobalancetracker.model.request.CryptoTransferRequest
import com.distasilucas.cryptobalancetracker.model.request.FeeRequest
import com.distasilucas.cryptobalancetracker.model.request.StablecoinHoldingRequest
import com.distasilucas.cryptobalancetracker.model.request.TransferFeeRequest
import com.distasilucas.cryptobalancetracker.model.request.UpdateCryptoGoalRequest
import com.distasilucas.cryptobalancetracker.model.request.UpdateCryptoPriceTargetRequest
import com.distasilucas.cryptobalancetracker.validation.addViolations
import jakarta.validation.Constraint
import jakarta.validation.ConstraintValidator
import jakarta.validation.ConstraintValidatorContext
import jakarta.validation.Payload
import kotlin.reflect.KClass

@Target(AnnotationTarget.CLASS, AnnotationTarget.ANNOTATION_CLASS)
@Retention(AnnotationRetention.RUNTIME)
@MustBeDocumented
@Constraint(validatedBy = [CreateCryptoGoalRequestValidator::class])
annotation class ValidCreateCryptoGoalRequest(
    val message: String = "Invalid crypto goal request",
    val groups: Array<KClass<*>> = [],
    val payload: Array<KClass<out Payload>> = [],
)

class CreateCryptoGoalRequestValidator :
    ConstraintValidator<ValidCreateCryptoGoalRequest, CreateCryptoGoalRequest> {

    override fun isValid(value: CreateCryptoGoalRequest?, context: ConstraintValidatorContext): Boolean =
        context.addViolations(
            CryptoInputRules.cryptoGoalViolations(
                coinGeckoId = value?.coinGeckoId,
                coinMarketCapId = value?.coinMarketCapId,
                targetQuantity = value?.targetQuantity,
            )
        )
}

@Target(AnnotationTarget.CLASS, AnnotationTarget.ANNOTATION_CLASS)
@Retention(AnnotationRetention.RUNTIME)
@MustBeDocumented
@Constraint(validatedBy = [CreateCryptoPriceTargetRequestValidator::class])
annotation class ValidCreateCryptoPriceTargetRequest(
    val message: String = "Invalid crypto price target request",
    val groups: Array<KClass<*>> = [],
    val payload: Array<KClass<out Payload>> = [],
)

class CreateCryptoPriceTargetRequestValidator :
    ConstraintValidator<ValidCreateCryptoPriceTargetRequest, CreateCryptoPriceTargetRequest> {

    override fun isValid(value: CreateCryptoPriceTargetRequest?, context: ConstraintValidatorContext): Boolean =
        context.addViolations(
            CryptoInputRules.cryptoPriceTargetViolations(
                coinGeckoId = value?.coinGeckoId,
                coinMarketCapId = value?.coinMarketCapId,
                targetPrice = value?.targetPrice,
            )
        )
}

@Target(AnnotationTarget.CLASS, AnnotationTarget.ANNOTATION_CLASS)
@Retention(AnnotationRetention.RUNTIME)
@MustBeDocumented
@Constraint(validatedBy = [UpdateCryptoGoalRequestValidator::class])
annotation class ValidUpdateCryptoGoalRequest(
    val message: String = "Invalid crypto goal update request",
    val groups: Array<KClass<*>> = [],
    val payload: Array<KClass<out Payload>> = [],
)

class UpdateCryptoGoalRequestValidator :
    ConstraintValidator<ValidUpdateCryptoGoalRequest, UpdateCryptoGoalRequest> {

    override fun isValid(value: UpdateCryptoGoalRequest?, context: ConstraintValidatorContext): Boolean =
        context.addViolations(CryptoInputRules.cryptoGoalTargetQuantityViolations(value?.targetQuantity))
}

@Target(AnnotationTarget.CLASS, AnnotationTarget.ANNOTATION_CLASS)
@Retention(AnnotationRetention.RUNTIME)
@MustBeDocumented
@Constraint(validatedBy = [UpdateCryptoPriceTargetRequestValidator::class])
annotation class ValidUpdateCryptoPriceTargetRequest(
    val message: String = "Invalid crypto price target update request",
    val groups: Array<KClass<*>> = [],
    val payload: Array<KClass<out Payload>> = [],
)

class UpdateCryptoPriceTargetRequestValidator :
    ConstraintValidator<ValidUpdateCryptoPriceTargetRequest, UpdateCryptoPriceTargetRequest> {

    override fun isValid(value: UpdateCryptoPriceTargetRequest?, context: ConstraintValidatorContext): Boolean =
        context.addViolations(CryptoInputRules.cryptoPriceTargetPriceViolations(value?.targetPrice))
}

@Target(AnnotationTarget.CLASS, AnnotationTarget.ANNOTATION_CLASS)
@Retention(AnnotationRetention.RUNTIME)
@MustBeDocumented
@Constraint(validatedBy = [StablecoinHoldingRequestValidator::class])
annotation class ValidStablecoinHoldingRequest(
    val message: String = "Invalid stablecoin holding request",
    val groups: Array<KClass<*>> = [],
    val payload: Array<KClass<out Payload>> = [],
)

class StablecoinHoldingRequestValidator : ConstraintValidator<ValidStablecoinHoldingRequest, StablecoinHoldingRequest> {

    override fun isValid(value: StablecoinHoldingRequest?, context: ConstraintValidatorContext): Boolean =
        context.addViolations(
            CryptoInputRules.stablecoinHoldingViolations(
                coinGeckoId = value?.coinGeckoId,
                coinMarketCapId = value?.coinMarketCapId,
                quantity = value?.quantity,
                platformId = value?.platformId,
            )
        )
}

@Target(AnnotationTarget.CLASS, AnnotationTarget.ANNOTATION_CLASS)
@Retention(AnnotationRetention.RUNTIME)
@MustBeDocumented
@Constraint(validatedBy = [CryptoTransactionRequestValidator::class])
annotation class ValidCryptoTransactionRequest(
    val message: String = "Invalid crypto transaction request",
    val groups: Array<KClass<*>> = [],
    val payload: Array<KClass<out Payload>> = [],
)

class CryptoTransactionRequestValidator : ConstraintValidator<ValidCryptoTransactionRequest, CryptoTransactionRequest> {

    override fun isValid(value: CryptoTransactionRequest?, context: ConstraintValidatorContext): Boolean =
        context.addViolations(
            CryptoInputRules.transactionRequestViolations(
                platformId = value?.platformId,
                side = value?.side,
                occurredAt = value?.occurredAt,
                baseAssetPresent = value?.baseAsset != null,
                quoteAssetPresent = value?.quoteAsset != null,
                baseQuantity = value?.baseQuantity,
                quoteAmount = value?.quoteAmount,
                unitPrice = value?.unitPrice,
            )
        )
}

@Target(AnnotationTarget.CLASS, AnnotationTarget.ANNOTATION_CLASS)
@Retention(AnnotationRetention.RUNTIME)
@MustBeDocumented
@Constraint(validatedBy = [CryptoReferenceRequestValidator::class])
annotation class ValidCryptoReferenceRequest(
    val message: String = "Invalid crypto reference",
    val groups: Array<KClass<*>> = [],
    val payload: Array<KClass<out Payload>> = [],
)

class CryptoReferenceRequestValidator : ConstraintValidator<ValidCryptoReferenceRequest, AssetRequest> {

    override fun isValid(value: AssetRequest?, context: ConstraintValidatorContext): Boolean =
        context.addViolations(
            CryptoInputRules.cryptoReferenceViolations(
                coinGeckoId = value?.coingeckoId,
                coinMarketCapId = value?.coinMarketCapId,
            )
        )
}

@Target(AnnotationTarget.CLASS, AnnotationTarget.ANNOTATION_CLASS)
@Retention(AnnotationRetention.RUNTIME)
@MustBeDocumented
@Constraint(validatedBy = [FeeRequestValidator::class])
annotation class ValidFeeRequest(
    val message: String = "Invalid fee",
    val groups: Array<KClass<*>> = [],
    val payload: Array<KClass<out Payload>> = [],
)

class FeeRequestValidator : ConstraintValidator<ValidFeeRequest, FeeRequest> {

    override fun isValid(value: FeeRequest?, context: ConstraintValidatorContext): Boolean =
        context.addViolations(
            CryptoInputRules.feeViolations(
                amount = value?.amount,
                assetPresent = value?.asset != null,
                deductedFromReceivedAmount = value?.deductedFromReceivedAmount,
            )
        )
}

@Target(AnnotationTarget.CLASS, AnnotationTarget.ANNOTATION_CLASS)
@Retention(AnnotationRetention.RUNTIME)
@MustBeDocumented
@Constraint(validatedBy = [CryptoTransferRequestValidator::class])
annotation class ValidCryptoTransferRequest(
    val message: String = "Invalid crypto transfer request",
    val groups: Array<KClass<*>> = [],
    val payload: Array<KClass<out Payload>> = [],
)

class CryptoTransferRequestValidator : ConstraintValidator<ValidCryptoTransferRequest, CryptoTransferRequest> {

    override fun isValid(value: CryptoTransferRequest?, context: ConstraintValidatorContext): Boolean =
        context.addViolations(
            CryptoInputRules.transferRequestViolations(
                holdingId = value?.holdingId,
                targetPlatformId = value?.targetPlatformId,
                quantityToTransfer = value?.quantityToTransfer,
                sendFullQuantity = value?.sendFullQuantity,
            )
        )
}

@Target(AnnotationTarget.CLASS, AnnotationTarget.ANNOTATION_CLASS)
@Retention(AnnotationRetention.RUNTIME)
@MustBeDocumented
@Constraint(validatedBy = [TransferFeeRequestValidator::class])
annotation class ValidTransferFeeRequest(
    val message: String = "Invalid transfer fee",
    val groups: Array<KClass<*>> = [],
    val payload: Array<KClass<out Payload>> = [],
)

class TransferFeeRequestValidator : ConstraintValidator<ValidTransferFeeRequest, TransferFeeRequest> {

    override fun isValid(value: TransferFeeRequest?, context: ConstraintValidatorContext): Boolean =
        context.addViolations(
            CryptoInputRules.transferFeeViolations(
                amount = value?.amount,
                assetPresent = value?.asset != null,
            )
        )
}
