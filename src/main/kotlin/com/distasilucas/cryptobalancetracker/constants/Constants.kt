package com.distasilucas.cryptobalancetracker.constants

const val BTC_BALANCE_SCALE = 8

// Cache names used by Spring's cache annotations and Redis configuration.
const val PLATFORM_BY_ID_CACHE = "PLATFORM_BY_ID_CACHE"
const val CEX_PLATFORM_BY_ID_CACHE = "CEX_PLATFORM_BY_ID_CACHE"
const val PLATFORMS_CACHE = "PLATFORMS_CACHE"
const val CRYPTO_BY_ID_CACHE = "CRYPTO_BY_ID_CACHE"
const val CRYPTO_BY_IDS_CACHE = "CRYPTO_BY_IDS_CACHE"
const val CRYPTOS_BY_IDS_CACHE = "CRYPTOS_BY_IDS_CACHE"
const val TOP_24H_GAINER_CACHE = "TOP_24H_GAINER_CACHE"
const val TOP_24H_PERFORMERS_CACHE = "TOP_24H_PERFORMERS_CACHE"
const val CRYPTO_TRANSACTION_HOLDINGS_CACHE = "CRYPTO_TRANSACTION_HOLDINGS_CACHE"
const val CRYPTO_INSIGHTS_CACHE = "CRYPTO_INSIGHTS_CACHE"
const val ALL_CRYPTO_INSIGHTS_CACHE = "ALL_CRYPTO_INSIGHTS_CACHE"
const val PLATFORM_INSIGHTS_CACHE = "PLATFORM_INSIGHTS_CACHE"
const val TOP_CRYPTOS_CACHE = "TOP_CRYPTOS_CACHE"
const val CRYPTO_DISTRIBUTION_CACHE = "CRYPTO_DISTRIBUTION_CACHE"
const val ASSET_ALLOCATION_CACHE = "ASSET_ALLOCATION_CACHE"
const val PLATFORM_DISTRIBUTION_CACHE = "PLATFORM_DISTRIBUTION_CACHE"
const val PLATFORMS_BALANCE_INSIGHTS_CACHE = "PLATFORMS_BALANCE_INSIGHTS_CACHE"
const val CRYPTO_CHANGES_CACHE = "CRYPTO_CHANGES_CACHE"
const val BALANCE_SUMMARY_CACHE = "BALANCE_SUMMARY_CACHE"
const val INSIGHTS_SUMMARY_CACHE = "INSIGHTS_SUMMARY_CACHE"
const val DATE_BALANCE_RANGE_CACHE = "DATE_BALANCE_RANGE_CACHE"
const val BTC_DATE_BALANCE_RANGE_CACHE = "BTC_DATE_BALANCE_RANGE_CACHE"

// General error messages.
const val UNKNOWN_ERROR = "An unknown error occurred"

// Platform name validation constraints and messages.
const val PLATFORM_NAME_NOT_BLANK = "Platform name cannot be null or blank"
const val PLATFORM_NAME_MIN_LENGTH = 1
const val PLATFORM_NAME_MAX_LENGTH = 64
const val PLATFORM_NAME_SIZE = "Platform name must be between {min} and {max} characters"
const val PLATFORM_NAME_PATTERN = "^[A-Za-z0-9 ]+$"
const val PLATFORM_NAME_INVALID_CHARACTERS = "Platform name contains invalid characters"

// Stablecoin holding validation constraints and messages.
const val COINGECKO_ID_NOT_BLANK = "CoinGecko ID cannot be null or blank"
const val COINGECKO_ID_SIZE = "CoinGecko ID must be at most {max} characters"
const val COIN_MARKET_CAP_ID_NOT_NULL = "CoinMarketCap ID cannot be null"
const val COIN_MARKET_CAP_ID_POSITIVE = "CoinMarketCap ID must be a positive number"
const val QUANTITY_NOT_NULL = "Quantity cannot be null"
const val QUANTITY_POSITIVE = "Quantity must be greater than zero"
const val QUANTITY_DIGITS = "Quantity must have at most {integer} integer digits and {fraction} fraction digits"
const val GOAL_TARGET_QUANTITY_NOT_NULL = "Target quantity cannot be null"
const val GOAL_TARGET_QUANTITY_INVALID = "Target quantity must be a valid decimal string"
const val GOAL_TARGET_QUANTITY_POSITIVE = "Target quantity must be greater than zero"
const val GOAL_TARGET_QUANTITY_DIGITS =
    "Target quantity must have at most {integer} integer digits and {fraction} fraction digits"
const val PRICE_TARGET_NOT_NULL = "Target price cannot be null"
const val PRICE_TARGET_INVALID = "Target price must be a valid decimal string"
const val PRICE_TARGET_POSITIVE = "Target price must be greater than zero"
const val PRICE_TARGET_DIGITS = "Target price must have at most {integer} integer digits and {fraction} fraction digits"
const val PAGE_MIN = 0L
const val PAGE_MIN_MESSAGE = "Page must be greater than or equal to zero"
const val PAGE_SIZE_MIN = 5L
const val PAGE_SIZE_MAX = 100L
const val PAGE_SIZE_MIN_MESSAGE = "Page size must be at least $PAGE_SIZE_MIN"
const val PAGE_SIZE_MAX_MESSAGE = "Page size must not exceed $PAGE_SIZE_MAX"
const val PLATFORM_ID_NOT_NULL = "Platform ID cannot be null"

// Idempotency request header and validation messages.
const val IDEMPOTENCY_KEY_HEADER = "Idempotency-Key"
const val IDEMPOTENCY_KEY_NOT_BLANK = "Header $IDEMPOTENCY_KEY_HEADER cannot be null or blank"
const val IDEMPOTENCY_KEY_MAX_LENGTH = 255
const val IDEMPOTENCY_KEY_SIZE = "Header $IDEMPOTENCY_KEY_HEADER must be at most {max} characters"

// Event type used when publishing a crypto transaction.
const val CRYPTO_TRANSACTION_CREATED_TYPE = "CryptoTransactionCreated"

// Crypto transaction validation constraints and messages.
const val SIDE_NOT_NULL = "Side cannot be null"
const val OCCURRED_AT_NOT_NULL = "Occurred at cannot be null"
const val OCCURRED_AT_PAST_OR_PRESENT = "Occurred at must be in the past or present"
const val BASE_ASSET_NOT_NULL = "Base asset cannot be null"
const val QUOTE_ASSET_NOT_NULL = "Quote asset cannot be null"
const val BASE_QUANTITY_NOT_NULL = "Base quantity cannot be null"
const val BASE_QUANTITY_POSITIVE = "Base quantity must be greater than zero"
const val BASE_QUANTITY_DIGITS = "Base quantity must have at most {integer} integer digits and {fraction} fraction digits"
const val QUOTE_AMOUNT_NOT_NULL = "Quote amount cannot be null"
const val QUOTE_AMOUNT_POSITIVE = "Quote amount must be greater than zero"
const val QUOTE_AMOUNT_DIGITS = "Quote amount must have at most {integer} integer digits and {fraction} fraction digits"
const val UNIT_PRICE_NOT_NULL = "Unit price cannot be null"
const val UNIT_PRICE_POSITIVE = "Unit price must be greater than zero"
const val UNIT_PRICE_DIGITS = "Unit price must have at most {integer} integer digits and {fraction} fraction digits"
const val FEE_AMOUNT_NOT_NULL = "Fee amount cannot be null"
const val FEE_AMOUNT_POSITIVE = "Fee amount must be greater than zero"
const val FEE_AMOUNT_DIGITS = "Fee amount must have at most {integer} integer digits and {fraction} fraction digits"
const val FEE_ASSET_NOT_NULL = "Fee asset cannot be null"
const val FEE_DEDUCTED_FROM_RECEIVED_AMOUNT_NOT_NULL = "Fee deductedFromReceivedAmount cannot be null"
const val HOLDING_ID_NOT_NULL = "Holding ID cannot be null"
const val TARGET_PLATFORM_ID_NOT_NULL = "Target platform ID cannot be null"
const val SEND_FULL_QUANTITY_NOT_NULL = "sendFullQuantity cannot be null"
const val QUANTITY_TO_TRANSFER_NOT_NULL = "Quantity to transfer cannot be null"
const val QUANTITY_TO_TRANSFER_POSITIVE = "Quantity to transfer must be greater than zero"
const val QUANTITY_TO_TRANSFER_DIGITS = "Quantity to transfer must have at most {integer} integer digits and {fraction} fraction digits"
