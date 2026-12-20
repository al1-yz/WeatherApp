package com.example.weatherapp.ui

import android.content.pm.PackageManager
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import com.example.weatherapp.model.Weather
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.core.content.ContextCompat.getDrawable
import androidx.core.graphics.drawable.toBitmap
import androidx.core.graphics.scale
import com.example.weatherapp.R
import com.example.weatherapp.MainViewModel
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.rememberCameraPositionState

@Composable
fun MapPage(
    modifier: Modifier = Modifier,
    viewModel: MainViewModel
) {
    val camPosState = rememberCameraPositionState ()
    val context = LocalContext.current
    val hasLocationPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context,
                android.Manifest.permission.ACCESS_FINE_LOCATION) ==
                    PackageManager.PERMISSION_GRANTED
        )
    }
    GoogleMap(
        modifier = modifier.fillMaxSize(),
        onMapClick = {
            viewModel.addCity(location = it)
        },
        cameraPositionState = camPosState,
        properties = MapProperties(isMyLocationEnabled = hasLocationPermission),
        uiSettings = MapUiSettings(myLocationButtonEnabled = true)
    ) {
        // Prática 12: cidades e clima vêm dos flows do ViewModel
        val cities = viewModel.cities.collectAsStateWithLifecycle(emptyMap()).value
        val weatherMap = viewModel.weather
            .collectAsStateWithLifecycle(emptyMap()).value
        cities.values.forEach {
            key(it.name) {
                if (it.location != null) {
                    val weather = weatherMap[it.name]?:Weather.LOADING
                    LaunchedEffect(it.name) {
                        viewModel.loadWeather(it.name)
                    }
                    LaunchedEffect(weather) {
                        viewModel.loadBitmap(it.name)
                    }
                    val image = weather.bitmap ?:
                        getDrawable(context, R.drawable.loading)!!.toBitmap()
                    val icon = BitmapDescriptorFactory
                        .fromBitmap(image.scale(120,120))
                    val desc = if (weather == Weather.LOADING)
                        "Carregando clima..." else weather.desc
                    // O PDF cria o MarkerState sem remember; o lint acusa erro
                    // (UnrememberedMutableState). Dentro do key(it.name) é seguro lembrar.
                    val marker = remember { MarkerState(position = it.location!!) }
                    Marker( state = marker,
                        icon = icon, title = it.name, snippet = desc)
                }
            }
        }
    }
}
