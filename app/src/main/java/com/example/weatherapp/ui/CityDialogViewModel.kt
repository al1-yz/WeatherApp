package com.example.weatherapp.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.weatherapp.api.APILocation
import com.example.weatherapp.api.WeatherService
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds

@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
class CityDialogViewModel( private val service: WeatherService ) : ViewModel() {
    val query = MutableStateFlow("")
    val loading = MutableStateFlow(false)

    // O PDF usa List<City>; mantemos APILocation (como desde a Prática 7) para a
    // lista de sugestões continuar mostrando o estado e o país de cada cidade.
    val suggestions = MutableStateFlow<List<APILocation>>(emptyList())

    init {
        viewModelScope.launch {
            query
                .debounce(400.milliseconds) // filtra mudanças dentro de 400ms
                .map { it.trim() } // retira espacos no inicio e final
                .distinctUntilChanged() // filtra valores repetidos (dentro do tempo)
                .mapLatest { text -> // transforma o flow de query em cidades
                    if (text.length < 3) {
                        loading.value = false
                        suggestions.value // retorna o valor atual
                    } else {
                        loading.value = true
                        searchCities(text)
                    }
                }.collect { cities ->
                    loading.value = false
                    suggestions.value = cities
                }
        }
    }

    private suspend fun searchCities(query: String) : List<APILocation> {
        try {
            val res = service.search(query)
            val cities = res?.filter { it.name != null }
            return cities?:emptyList()
        } catch (e: Exception) {
            return emptyList()
        }
    }

    fun changeQuery(value: String) {
        query.update { value }
    }

    fun reset() {
        query.update { "" }
        suggestions.update { emptyList() }
    }
}

class CityDialogViewModelFactory(private val service : WeatherService) :
    ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(CityDialogViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return CityDialogViewModel(service) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
