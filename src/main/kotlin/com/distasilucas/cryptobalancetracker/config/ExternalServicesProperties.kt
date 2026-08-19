package com.distasilucas.cryptobalancetracker.config

import org.springframework.boot.context.properties.ConfigurationProperties

@ConfigurationProperties(prefix = "external")
data class ExternalServicesProperties(
    val cryptoService: ServiceUrl = ServiceUrl()
) {

    data class ServiceUrl(
        val url: String = ""
    )
}
