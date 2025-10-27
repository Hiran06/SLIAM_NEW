package com.r3.ncr.api.controller

import com.fasterxml.jackson.module.kotlin.jacksonObjectMapper
import com.r3.ncr.api.config.AzureADConfig
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.http.MediaType
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.reactive.function.client.WebClient
import reactor.core.publisher.Mono
import java.util.*


data class TokenRequest(val code: String, val codeVerifier: String, val redirectUri: String)
data class TokenResponse(val access_token: String?,
                         val id_token: String?,
                         val refresh_token: String?,
                         val status: Int?,
                         val error: String?)

@RestController
class TokenExchangeController(private val aadConfig: AzureADConfig) {

    private val logger: Logger = LoggerFactory.getLogger(TokenExchangeController::class.java)

    @PostMapping("/token-exchange", consumes = [MediaType.APPLICATION_JSON_VALUE])
    fun exchangeCode(@RequestBody request: TokenRequest): Mono<TokenResponse> {
        val tenant = aadConfig.b2cTenantName
        val policy = aadConfig.b2cPolicy
        val clientId = aadConfig.b2cClientId
        val clientSecret = aadConfig.b2cClientSecret

        val tokenEndpoint =
            "https://$tenant.b2clogin.com/$tenant.onmicrosoft.com/$policy/oauth2/v2.0/token"

        logger.info ("Calling B2C token endpoint: $tokenEndpoint" )

        val formData = mapOf(
            "grant_type" to "authorization_code",
            "client_id" to clientId,
            "client_secret" to clientSecret,
            "code" to request.code,
            "code_verifier" to request.codeVerifier,
            "redirect_uri" to request.redirectUri,
            "scope" to "openid profile $clientId"
        )

        val body = formData.entries.joinToString("&") { "${it.key}=${it.value}" }

        return WebClient.create().post()
            .uri(tokenEndpoint)
            .contentType(MediaType.APPLICATION_FORM_URLENCODED)
            .bodyValue(body)
            .exchangeToMono { resp ->
                val statusCode = resp.statusCode().value()
                if (resp.statusCode().is2xxSuccessful) {
                    // On success: parse body, map into TokenResponse with no error
                    resp.bodyToMono(TokenResponse::class.java).map { tok ->
                        tok.copy(
                            status = statusCode,
                            error = null
                        )
                    }
                } else {
                    // On non-success: read the body (as string), and return a TokenResponse with error info
                    resp.bodyToMono(String::class.java).defaultIfEmpty("<no body>").map { respBody ->
                        logger.error (
                            "Token endpoint returned error status $statusCode, body: $respBody"
                        )
                        TokenResponse(
                            access_token = null,
                            id_token = null,
                            refresh_token = null,
                            status = statusCode,
                            error = respBody
                        )
                    }
                }
            }
            .doOnError { ex ->
                // On network or unexpected error
                logger.error(ex.message) { "Exception while calling token endpoint $tokenEndpoint" }
            }
            .onErrorResume { ex ->
                // Map exceptions to a safe TokenResponse with error
                val errMsg = ex.message ?: "Unknown error"
                Mono.just(
                    TokenResponse(
                        access_token = null,
                        id_token = null,
                        refresh_token = null,
                        status = 500,
                        error = errMsg
                    )
                )
            }
    }
}

    private fun decodeJwt(jwt: String): String {
        val parts = jwt.split(".")
        if (parts.size < 2) return "Invalid JWT"
        val payload = String(Base64.getUrlDecoder().decode(parts[1]))
        val mapper = jacksonObjectMapper()
        val json = mapper.readTree(payload)
        return mapper.writerWithDefaultPrettyPrinter().writeValueAsString(json)
    }
