package com.distasilucas.cryptobalancetracker.config

import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.http.client.SimpleClientHttpRequestFactory
import org.springframework.web.client.RestClient

@Configuration
class RestClientConfig(
    private val externalServicesProperties: ExternalServicesProperties
) {

    @Bean
    fun cryptoServiceRestClient(): RestClient = RestClient.builder()
        .baseUrl(externalServicesProperties.ldCryptoService.url)
        .requestFactory(requestFactory())
        .build()

    @Bean
    fun transactionServiceRestClient(): RestClient = RestClient.builder()
        .baseUrl(externalServicesProperties.ldTransactionService.url)
        .requestFactory(requestFactory())
        .build()

    private fun requestFactory() = SimpleClientHttpRequestFactory().apply {
        setConnectTimeout(3_000)
        setReadTimeout(3_000)
    }
}
