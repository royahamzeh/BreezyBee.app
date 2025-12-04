package com.roya.royawetter

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.Air
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.text.font.FontWeight
import kotlinx.coroutines.launch
import android.Manifest
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import androidx.annotation.RequiresPermission
import androidx.compose.foundation.lazy.LazyListState
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import androidx.core.content.ContextCompat
import androidx.core.content.getSystemService
import androidx.compose.ui.platform.LocalContext
import com.roya.royawetter.ui.theme.RoyaWetterTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            RoyaWetterTheme {
                WeatherApp()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WeatherApp() {
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = Color.Transparent,
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(imageVector = Icons.Filled.WbSunny, contentDescription = "App Icon", tint = Color(0xFFFFC107))
                        Text(text = "BreezyBee", fontWeight = FontWeight.SemiBold)
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = Color.Transparent,
                    titleContentColor = MaterialTheme.colorScheme.onBackground
                )
            )
        }
    ) { innerPadding ->
        WeatherScreen(modifier = Modifier.padding(innerPadding))
    }
}

@Composable
private fun WeatherScreen(modifier: Modifier = Modifier) {
    var query by remember { mutableStateOf("") }
    var selectedCity by remember { mutableStateOf(Cities.default) }
    var currentWeather by remember { mutableStateOf<CurrentWeather?>(null) }
    var forecastDays by remember { mutableStateOf<List<ForecastDay>>(emptyList()) }
    var isLoading by remember { mutableStateOf(false) }
    var searchResults by remember { mutableStateOf<List<City>>(Cities.all) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var favoriteCities by remember { mutableStateOf(FavoritesManager.getFavoriteCities(context)) }

    LaunchedEffect(selectedCity) {
        isLoading = true
        currentWeather = WeatherRepository.fetchCurrentWeather(selectedCity.latitude, selectedCity.longitude)
        forecastDays = WeatherRepository.fetchDailyForecast(selectedCity.latitude, selectedCity.longitude) ?: emptyList()
        isLoading = false
    }

    LaunchedEffect(Unit) {
        favoriteCities = FavoritesManager.getFavoriteCities(context)
    }

    LaunchedEffect(query) {
        if (query.isBlank()) {
            searchResults = Cities.all
        } else {
            val results = CityRepository.searchCities(query)
            searchResults = if (results.isNotEmpty()) {
                results
            } else {
                Cities.all.filter { it.name.contains(query, ignoreCase = true) }
            }
        }
    }

    val favoritesList = remember(favoriteCities) {
        FavoritesManager.getFavoriteCityObjects(context)
    }

    val gradient = Brush.verticalGradient(
        colors = listOf(Color(0xFFB2DFDB), Color(0xFFC8E6C9))
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(gradient)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.Top
        ) {
            val activity = LocalContext.current as? ComponentActivity
            val permissionLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.RequestMultiplePermissions()
            ) { result ->
                val granted = (result[Manifest.permission.ACCESS_FINE_LOCATION] == true) ||
                    (result[Manifest.permission.ACCESS_COARSE_LOCATION] == true)
                if (granted && activity != null) {
                    getBestLastKnownLocation(activity)?.let { loc ->
                        selectedCity = City("My Location", loc.latitude, loc.longitude)
                    }
                }
            }
            SearchBar(
                value = query,
                onValueChange = { query = it },
                onClear = { query = "" },
                onUseGps = {
                    scope.launch {
                        if (activity != null) {
                            val hasFine = ContextCompat.checkSelfPermission(
                                activity, Manifest.permission.ACCESS_FINE_LOCATION
                            ) == PackageManager.PERMISSION_GRANTED
                            val hasCoarse = ContextCompat.checkSelfPermission(
                                activity, Manifest.permission.ACCESS_COARSE_LOCATION
                            ) == PackageManager.PERMISSION_GRANTED
                            if (hasFine || hasCoarse) {
                                getBestLastKnownLocation(activity)?.let { loc ->
                                    selectedCity = City("My Location", loc.latitude, loc.longitude)
                                }
                            } else {
                                permissionLauncher.launch(arrayOf(
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                ))
                            }
                        }
                    }
                }
            )
            if (favoritesList.isNotEmpty() && query.isBlank()) {
                Spacer(modifier = Modifier.padding(8.dp))
                Text(
                    text = "Favorite Cities",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.padding(4.dp))
                LazyColumn(modifier = Modifier.fillMaxWidth()) {
                    items(favoritesList) { city ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selectedCity = city
                                }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = city.name,
                                modifier = Modifier.weight(1f),
                                style = MaterialTheme.typography.bodyLarge
                            )
                            IconButton(onClick = {
                                FavoritesManager.toggleFavorite(context, city.name)
                                favoriteCities = FavoritesManager.getFavoriteCities(context)
                            }) {
                                Icon(
                                    imageVector = if (FavoritesManager.isFavorite(context, city.name)) 
                                        Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                    contentDescription = "Favorite",
                                    tint = if (FavoritesManager.isFavorite(context, city.name)) 
                                        Color(0xFFE91E63) else Color.Gray
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.padding(8.dp))
            }
            if (query.isNotBlank()) {
                Spacer(modifier = Modifier.padding(8.dp))
                LazyColumn(modifier = Modifier.fillMaxWidth()) {
                    items(searchResults) { city ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selectedCity = city
                                    query = ""
                                }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = city.name,
                                modifier = Modifier.weight(1f),
                                style = MaterialTheme.typography.bodyLarge
                            )
                            IconButton(onClick = {
                                FavoritesManager.toggleFavorite(context, city.name)
                                favoriteCities = FavoritesManager.getFavoriteCities(context)
                            }) {
                                Icon(
                                    imageVector = if (FavoritesManager.isFavorite(context, city.name)) 
                                        Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                    contentDescription = "Favorite",
                                    tint = if (FavoritesManager.isFavorite(context, city.name)) 
                                        Color(0xFFE91E63) else Color.Gray
                                )
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.padding(8.dp))
            CityWeatherCard(
                city = selectedCity, 
                weather = currentWeather, 
                isLoading = isLoading,
                isFavorite = FavoritesManager.isFavorite(context, selectedCity.name),
                onToggleFavorite = {
                    FavoritesManager.toggleFavorite(context, selectedCity.name)
                    favoriteCities = FavoritesManager.getFavoriteCities(context)
                }
            )
            if (forecastDays.isNotEmpty()) {
                Spacer(modifier = Modifier.padding(8.dp))
                Text(
                    text = "6-Day Forecast",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.padding(4.dp))
                ForecastCard(forecastDays = forecastDays)
            }
        }
    }
}

@Composable
private fun SearchBar(
    value: String,
    onValueChange: (String) -> Unit,
    onClear: () -> Unit,
    onUseGps: () -> Unit
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier.fillMaxWidth(),
        label = { Text("Search city") },
        singleLine = true,
        leadingIcon = { Icon(imageVector = Icons.Filled.Search, contentDescription = "Search") },
        trailingIcon = {
            Row {
                IconButton(onClick = onUseGps) {
                    Icon(imageVector = Icons.Filled.GpsFixed, contentDescription = "Use GPS", tint = Color(0xFF2E7D32))
                }
                if (value.isNotEmpty()) {
                    IconButton(onClick = onClear) {
                        Icon(imageVector = Icons.Filled.Search, contentDescription = "Clear")
                    }
                }
            }
        },
        shape = CircleShape
    )
}

@Composable
private fun CityWeatherCard(
    city: City, 
    weather: CurrentWeather?, 
    isLoading: Boolean,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFFFFFFFF), Color(0xFFE8F5E9))
                )
            )
            .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = city.name, 
                    style = MaterialTheme.typography.titleLarge, 
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onToggleFavorite) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                        contentDescription = "Toggle Favorite",
                        tint = if (isFavorite) Color(0xFFE91E63) else Color.Gray
                    )
                }
            }
            Spacer(modifier = Modifier.padding(4.dp))
            when {
                isLoading -> Text(text = "Loading...")
                weather == null -> Text(text = "No data")
                else -> {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.WbSunny,
                            contentDescription = "Weather",
                            tint = Color(0xFFFFC107)
                        )
                        Spacer(modifier = Modifier.padding(horizontal = 6.dp))
                        Text(
                            text = "${weather.temperatureCelsius}°C",
                            style = MaterialTheme.typography.displaySmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.padding(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(imageVector = Icons.Filled.Thermostat, contentDescription = "Temp", tint = Color(0xFFF44336))
                        Spacer(modifier = Modifier.padding(horizontal = 6.dp))
                        Text(text = "Temperature: ${weather.temperatureCelsius} °C", style = MaterialTheme.typography.bodyLarge)
                    }
                    Spacer(modifier = Modifier.padding(2.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(imageVector = Icons.Filled.Air, contentDescription = "Wind", tint = Color(0xFF29B6F6))
                        Spacer(modifier = Modifier.padding(horizontal = 6.dp))
                        Text(text = "Wind: ${weather.windspeedKmh} km/h", style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        }
    }
}

@Composable
private fun ForecastCard(forecastDays: List<ForecastDay>) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        val listState = rememberLazyListState()
        Column(
            modifier = Modifier
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color(0xFFFFFFFF), Color(0xFFE8F5E9))
                    )
                )
                .padding(16.dp)
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 220.dp)
            ) {
                items(forecastDays) { day ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = formatDate(day.date),
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "Weather Code: ${day.weatherCode}",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.Gray
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.Thermostat,
                                contentDescription = "Temperature",
                                tint = Color(0xFFF44336),
                                modifier = Modifier.padding(end = 4.dp)
                            )
                            Text(
                                text = "${day.maxTemperature.toInt()}° / ${day.minTemperature.toInt()}°",
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                    if (day != forecastDays.last()) {
                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 4.dp),
                            color = Color.LightGray
                        )
                    }
                }
            }
        }
    }
}

private fun formatDate(dateString: String): String {
    return try {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val date = sdf.parse(dateString)
        if (date != null) {
            val calendar = Calendar.getInstance().apply { time = date }
            val dayOfWeek = calendar.get(Calendar.DAY_OF_WEEK)
            val dayName = when (dayOfWeek) {
                Calendar.MONDAY -> "Mon"
                Calendar.TUESDAY -> "Tue"
                Calendar.WEDNESDAY -> "Wed"
                Calendar.THURSDAY -> "Thu"
                Calendar.FRIDAY -> "Fri"
                Calendar.SATURDAY -> "Sat"
                Calendar.SUNDAY -> "Sun"
                else -> ""
            }
            val monthNames = listOf(
                "Jan", "Feb", "Mar", "Apr", "May", "Jun",
                "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
            )
            val dayOfMonth = calendar.get(Calendar.DAY_OF_MONTH)
            val month = calendar.get(Calendar.MONTH)
            "$dayName, $dayOfMonth ${monthNames[month]}"
        } else {
            dateString
        }
    } catch (e: Exception) {
        dateString
    }
}

@RequiresPermission(allOf = [Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION])
private fun getBestLastKnownLocation(activity: ComponentActivity): Location? {
    val locationManager = activity.getSystemService<LocationManager>()
    val best: Location? = listOf(
        locationManager?.getLastKnownLocation(LocationManager.GPS_PROVIDER),
        locationManager?.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
    ).filterNotNull().maxByOrNull { it.time }
    return best
}

@Preview(showBackground = true)
@Composable
fun WeatherPreview() {
    RoyaWetterTheme {
        WeatherApp()
    }
}