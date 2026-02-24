package com.example.opexblabla

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/**
 * Récupère l'URL du logo d'une société cotée (service Ticker Logos / AllInvestView, gratuit).
 * Le logo sert de fond d'écran dans l'app.
 */
object LogoApi {

    private const val CDN_BASE = "https://cdn.tickerlogos.com"
    private const val SEARCH_BASE = "https://www.allinvestview.com/api/logo-search"

    // Fallback : domaines connus pour les symboles courants (si l'API search ne répond pas)
    private val tickerToDomain = mapOf(
        "AAPL" to "apple.com",
        "MSFT" to "microsoft.com",
        "GOOGL" to "google.com",
        "AMZN" to "amazon.com",
        "META" to "meta.com",
        "TSLA" to "tesla.com",
        "NVDA" to "nvidia.com",
        "JPM" to "jpmorganchase.com",
        "V" to "visa.com",
        "JNJ" to "jnj.com",
        "WMT" to "walmart.com",
        "PG" to "pg.com",
        "MA" to "mastercard.com",
        "HD" to "homedepot.com",
        "DIS" to "disney.com",
        "NFLX" to "netflix.com",
        "ADBE" to "adobe.com",
        "CRM" to "salesforce.com",
        "PYPL" to "paypal.com",
        "INTC" to "intel.com",
        "AMD" to "amd.com",
        "PEP" to "pepsico.com",
        "KO" to "coca-cola.com",
        "NKE" to "nike.com",
        "MCD" to "mcdonalds.com",
        "LVMH.PA" to "lvmh.com",
        "SAP.DE" to "sap.com",
    )

    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    /**
     * Retourne l'URL du logo (image PNG) pour le symbole donné, ou null si indisponible.
     */
    suspend fun getLogoUrl(ticker: String): String? = withContext(Dispatchers.IO) {
        val domain = tickerToDomain[ticker.uppercase()]
            ?: fetchDomainFromSearch(ticker)
        domain?.let { "$CDN_BASE/$it" }
    }

    private fun fetchDomainFromSearch(ticker: String): String? {
        val url = "$SEARCH_BASE/?q=${java.net.URLEncoder.encode(ticker, "UTF-8")}"
        val request = Request.Builder().url(url).build()
        return try {
            val response = client.newCall(request).execute()
            if (!response.isSuccessful) return null
            val body = response.body?.string() ?: return null
            val json = JSONObject(body)
            val results = json.optJSONArray("results") ?: return null
            if (results.length() == 0) return null
            val first = results.getJSONObject(0)
            first.optString("website").takeIf { it.isNotBlank() }
        } catch (_: Exception) {
            null
        }
    }
}
