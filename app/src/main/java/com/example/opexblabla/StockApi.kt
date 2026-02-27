package com.example.opexblabla

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit
import java.net.URLEncoder

/**
 * Récupère le cours réel d'une action via l'API Finnhub.
 * Inscris-toi gratuitement sur https://finnhub.io/register pour obtenir une clé API.
 */
object StockApi {

    // Remplace par ta clé API Finnhub (gratuite)
    private const val API_KEY = "d6e8j7hr01qh94m37h8gd6e8j7hr01qh94m37h90"

    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    suspend fun fetchPrice(ticker: String): Double = withContext(Dispatchers.IO) {
        val url = "https://finnhub.io/api/v1/quote?symbol=$ticker&token=$API_KEY"
        val request = Request.Builder()
            .url(url)
            .build()

        val response = client.newCall(request).execute()
        if (!response.isSuccessful) {
            throw Exception("Erreur API: ${response.code} - Vérifie ta clé API et le symbole ($ticker)")
        }

        val body = response.body?.string() ?: throw Exception("Réponse vide")
        val json = JSONObject(body)

        // "c" = current price (cours actuel)
        val price = json.optDouble("c", -1.0)
        if (price < 0) {
            throw Exception("Symbole invalide ou pas de données pour $ticker")
        }

        price
    }


    data class SymbolSuggestion(
        val symbol: String,
        val displaySymbol: String,
        val description: String,
        val type: String,
    )

    suspend fun searchSymbols(query: String): List<SymbolSuggestion> = withContext(Dispatchers.IO) {
        val encoded = URLEncoder.encode(query, "UTF-8")
        val url = "https://finnhub.io/api/v1/search?q=$encoded&token=$API_KEY"

        val request = Request.Builder()
            .url(url)
            .build()

        val response = client.newCall(request).execute()
        if (!response.isSuccessful) return@withContext emptyList<SymbolSuggestion>()

        val body = response.body?.string() ?: return@withContext emptyList<SymbolSuggestion>()
        val json = JSONObject(body)
        val results = json.optJSONArray("result") ?: return@withContext emptyList<SymbolSuggestion>()

        val list = mutableListOf<SymbolSuggestion>()
        for (i in 0 until results.length()) {
            val obj = results.getJSONObject(i)
            val symbol = obj.optString("symbol")
            val displaySymbol = obj.optString("displaySymbol", symbol)
            val description = obj.optString("description")
            val type = obj.optString("type")
            if (symbol.isNotBlank()) {
                list.add(
                    SymbolSuggestion(
                        symbol = symbol,
                        displaySymbol = displaySymbol,
                        description = description,
                        type = type,
                    )
                )
            }
        }
        list
    }
}
