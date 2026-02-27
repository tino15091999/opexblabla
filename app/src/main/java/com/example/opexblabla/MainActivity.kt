package com.example.opexblabla

import android.media.MediaPlayer
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import kotlinx.coroutines.delay
import androidx.compose.foundation.clickable
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope

enum class Status {
    UP, DOWN, SAME
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    // Mets ici l’action que tu veux suivre
                    StockScreen(ticker = "AMZN")
                }
            }
        }
    }
}

@OptIn(ExperimentalAnimationApi::class)
@Composable
fun StockScreen(ticker: String) {
    val context = LocalContext.current

    val coinsPlayer = remember { MediaPlayer.create(context, R.raw.coins) }
    val fartPlayer = remember { MediaPlayer.create(context, R.raw.fart) }

    val scope = rememberCoroutineScope()

    var searchQuery by remember { mutableStateOf("") }
    var searchResults by remember { mutableStateOf<List<StockApi.SymbolSuggestion>>(emptyList()) }
    var isSearching by remember { mutableStateOf(false) }
    var searchError by remember { mutableStateOf<String?>(null) }
    var selectedTicker by remember { mutableStateOf(ticker) }
    var inputTicker by remember { mutableStateOf(ticker) }

    var currentPrice by remember { mutableStateOf<Double?>(null) }
    var previousPrice by remember { mutableStateOf<Double?>(null) }
    var status by remember { mutableStateOf<Status?>(null) }
    var showCoins by remember { mutableStateOf(false) }
    var showPoop by remember { mutableStateOf(false) }

    // URL du logo pour le fond d'écran
    var logoUrl by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(selectedTicker) {
        logoUrl = LogoApi.getLogoUrl(selectedTicker)
    }

    LaunchedEffect(selectedTicker) {
        while (true) {
            val newPrice = try {
                StockApi.fetchPrice(selectedTicker)
            } catch (e: Exception) {
                currentPrice
            } ?: continue
            previousPrice = currentPrice
            currentPrice = newPrice

            if (previousPrice != null) {
                when {
                    newPrice > previousPrice!! -> {
                        status = Status.UP
                        showCoins = true
                        showPoop = false
                        coinsPlayer.start()
                        delay(2000)
                        showCoins = false
                    }
                    newPrice < previousPrice!! -> {
                        status = Status.DOWN
                        showPoop = true
                        showCoins = false
                        fartPlayer.start()
                        delay(2000)
                        showPoop = false
                    }
                    else -> {
                        status = Status.SAME
                        showCoins = false
                        showPoop = false
                    }
                }
            }
            delay(60_000)
        }
    }

    // Fond d'écran = logo de la société (semi-transparent pour garder le texte lisible)
    Box(modifier = Modifier.fillMaxSize()) {
        logoUrl?.let { url ->
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(url)
                    .crossfade(true)
                    .build(),
                contentDescription = "Logo $ticker",
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(0.25f),
                contentScale = ContentScale.Fit,
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Recherche par nom de société
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                label = { Text("Nom de la société (ex: Apple)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))
            Button(
                onClick = {
                    val q = searchQuery.trim()
                    if (q.isNotEmpty()) {
                        scope.launch {
                            isSearching = true
                            searchError = null
                            try {
                                searchResults = StockApi.searchSymbols(q)
                            } catch (e: Exception) {
                                searchError = "Erreur de recherche"
                                searchResults = emptyList()
                            } finally {
                                isSearching = false
                            }
                        }
                    }
                }
            ) {
                Text(if (isSearching) "Recherche..." else "Rechercher")
            }

            if (searchError != null) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(text = searchError!!, color = Color.Red)
            }

            if (searchResults.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text("Résultats :", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(4.dp))

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 200.dp)
                ) {
                    items(searchResults) { item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selectedTicker = item.symbol
                                    inputTicker = item.symbol
                                    searchResults = emptyList()
                                    searchQuery = item.description
                                }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = item.symbol,
                                style = MaterialTheme.typography.bodyLarge
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = item.description,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
            OutlinedTextField(
                value = inputTicker,
                onValueChange = { inputTicker = it.uppercase() },
                label = { Text("Symbole (ex: AAPL)") },
                singleLine = true
            )
            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = {
                    val cleaned = inputTicker.trim()
                    if (cleaned.isNotEmpty()) {
                        selectedTicker = cleaned
                        currentPrice = null
                        previousPrice = null
                    }
                }
            ) {
                Text("Valider")
            }

            Spacer(modifier = Modifier.height(32.dp))

            Text(
                text = "Action : $selectedTicker",
                style = MaterialTheme.typography.titleLarge
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Cours actuel : " + (currentPrice?.let { String.format("%.2f", it) } ?: "—"),
                style = MaterialTheme.typography.headlineMedium
            )
            Spacer(modifier = Modifier.height(32.dp))

            AnimatedVisibility(
                visible = showCoins,
                enter = fadeIn() + slideInVertically(initialOffsetY = { -200 }),
                exit = fadeOut()
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(5) {
                        Text(text = "🪙", fontSize = 40.sp)
                    }
                }
            }

            AnimatedVisibility(
                visible = showPoop,
                enter = fadeIn() + scaleIn(initialScale = 0.3f),
                exit = fadeOut()
            ) {
                Text(
                    text = "💩",
                    fontSize = 80.sp,
                    color = Color(0xFF8B4513)
                )
            }
        }
    }
}
