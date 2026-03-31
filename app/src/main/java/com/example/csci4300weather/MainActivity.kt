
package com.example.csci4300weather


import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import coil.compose.rememberAsyncImagePainter
import com.example.csci4300weather.ui.theme.CSCI4300WeatherTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query



// OpenWeather API Base URL
private const val BASE_URL = "https://api.openweathermap.org/data/2.5/"
private const val API_KEY = "69c80627b05839b4fe3e33bbe182a797" // Replace with your API key

// Weather Data Model
data class WeatherResponse(
    val main: Main,
    val weather: List<Weather>
)

data class Main(val temp: Float)

data class Weather(val description: String, val icon: String)

// Retrofit API Interface
interface WeatherService {
    @GET("weather")
    suspend fun getWeather(
        @Query("q") city: String,
        @Query("appid") apiKey: String,
        @Query("units") units: String = "metric"
    ): WeatherResponse
}

// Retrofit Instance
fun createWeatherService(): WeatherService {
    return Retrofit.Builder()
        .baseUrl(BASE_URL)
        .addConverterFactory(GsonConverterFactory.create())
        .build()
        .create(WeatherService::class.java)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CSCI4300WeatherTheme {
                WeatherApp()
            }
        }
    }
}

@Composable
fun WeatherApp() {
    var city by remember { mutableStateOf("") }
    var weather by remember { mutableStateOf<WeatherResponse?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var fetchWeatherTrigger by remember { mutableStateOf(false) } // New state to trigger API call
    val focusManager = LocalFocusManager.current
    val coroutineScope = rememberCoroutineScope()

    // **LaunchedEffect now runs API call safely**
    LaunchedEffect(fetchWeatherTrigger) {
        if (fetchWeatherTrigger) {
            try {
                Log.d("WeatherApp", "Fetching weather for city: $city")
                val service = createWeatherService()
                val response = service.getWeather(city, API_KEY)

                withContext(Dispatchers.Main) { // UI update
                    weather = response
                    errorMessage = null
                    Log.d("WeatherApp", "Weather received: $response")
                }
            } catch (e: Exception) {
                Log.e("WeatherApp", "Error fetching weather: ${e.message}", e)
                errorMessage = "Failed to fetch weather. Try again."
            } finally {
                fetchWeatherTrigger = false // Reset trigger
            }
        }
    }

    Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            OutlinedTextField(
                value = city,
                onValueChange = { city = it },
                label = { Text("Enter City") },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            )
            Button(onClick = {
                Log.d("WeatherApp", "Get Weather button clicked!")
                if (city.isNotEmpty()) {
                    fetchWeatherTrigger = true // **Trigger API call**
                } else {
                    Log.d("WeatherApp", "City input is empty!")
                }
            }) {
                Text("Get Weather")
            }

            errorMessage?.let { message ->
                Text(text = message, color = Color.Red)
            }

            weather?.let { data ->
                Text("Temperature: ${data.main.temp}°C", style = MaterialTheme.typography.headlineMedium)
                Text("Condition: ${data.weather[0].description}", style = MaterialTheme.typography.bodyLarge)

                val iconUrl = "https://openweathermap.org/img/wn/${data.weather[0].icon}.png"
                Image(
                    painter = rememberAsyncImagePainter(iconUrl),
                    contentDescription = "Weather Icon",
                    modifier = Modifier.size(100.dp)
                )
            }
        }
    }
}


@Preview(showBackground = true)
@Composable
fun WeatherAppPreview() {
    CSCI4300WeatherTheme {
        WeatherApp()
    }
}
