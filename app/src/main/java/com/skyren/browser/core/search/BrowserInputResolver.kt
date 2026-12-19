package com.skyren.browser.core.search

import java.net.URI
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

enum class SearchEngine(
    val searchEndpoint: String,
) {
    GOOGLE("https://www.google.com/search?q="),
    DUCKDUCKGO("https://duckduckgo.com/?q="),
}

sealed interface BrowserInputResult {
    data class Navigate(
        val url: String,
    ) : BrowserInputResult

    data class Search(
        val url: String,
    ) : BrowserInputResult

    data class Invalid(
        val reason: String,
    ) : BrowserInputResult
}

/**
 * Converts address-bar input into a safe HTTP(S) navigation or a search URL.
 *
 * This resolver deliberately does not launch external intents or accept arbitrary
 * schemes such as javascript:, file:, intent: or content:.
 */
object BrowserInputResolver {
    private val explicitScheme = Regex("^[A-Za-z][A-Za-z0-9+.-]*://")
    private val blockedScheme =
        Regex(
            "^(javascript|data|file|content|intent|mailto|tel):",
            RegexOption.IGNORE_CASE,
        )
    private val domainLike =
        Regex(
            """^(localhost|(?:[A-Za-z0-9-]+\.)+[A-Za-z]{2,}|\d{1,3}(?:\.\d{1,3}){3})(?::\d{1,5})?(?:[/?#].*)?$""",
        )

    fun resolve(
        input: String,
        engine: SearchEngine,
    ): BrowserInputResult {
        val value = input.trim()
        if (value.isEmpty()) {
            return BrowserInputResult.Invalid("Digite um endereço ou termo de pesquisa.")
        }
        if (value.any { it.isISOControl() }) {
            return BrowserInputResult.Invalid("O texto contém caracteres inválidos.")
        }

        val lower = value.lowercase()
        if (lower.startsWith("https://") || lower.startsWith("http://")) {
            return validateHttpUrl(value)
        }

        if (domainLike.matches(value) && !value.any(Char::isWhitespace)) {
            return validateHttpUrl("https://$value")
        }

        if (explicitScheme.containsMatchIn(value) || blockedScheme.containsMatchIn(value)) {
            return BrowserInputResult.Invalid(
                "Por segurança, somente endereços HTTP e HTTPS são aceitos.",
            )
        }

        val encoded = URLEncoder.encode(value, StandardCharsets.UTF_8.name())
        return BrowserInputResult.Search(engine.searchEndpoint + encoded)
    }

    private fun validateHttpUrl(value: String): BrowserInputResult =
        try {
            val uri = URI(value)
            if (!hasValidHttpComponents(uri)) {
                BrowserInputResult.Invalid("Esse endereço não é válido.")
            } else {
                BrowserInputResult.Navigate(uri.toASCIIString())
            }
        } catch (_: Exception) {
            BrowserInputResult.Invalid("Não foi possível interpretar esse endereço.")
        }

    private fun hasValidHttpComponents(uri: URI): Boolean {
        val scheme = uri.scheme?.lowercase()
        if (scheme != "http" && scheme != "https") {
            return false
        }
        if (uri.host.isNullOrBlank()) {
            return false
        }
        if (uri.rawUserInfo != null) {
            return false
        }
        return uri.port == -1 || uri.port in 1..65535
    }
}
