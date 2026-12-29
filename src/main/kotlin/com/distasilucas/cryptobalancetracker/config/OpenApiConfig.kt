package com.distasilucas.cryptobalancetracker.config

import io.swagger.v3.oas.annotations.OpenAPIDefinition
import io.swagger.v3.oas.annotations.info.Info
import org.springframework.context.annotation.Configuration

@Configuration
@OpenAPIDefinition(
    info = Info(
        title = "Crypto Balance Tracker API",
        version = "1.0.0",
        description = "Tracks crypto holdings and transactions across platforms and provides portfolio balances, history, goals, price targets, and analytics. Decimal response values use normalized base-10 strings where documented.",
    ),
)
class OpenApiConfig
