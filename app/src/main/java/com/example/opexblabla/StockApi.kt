package com.example.opexblabla

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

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
}
