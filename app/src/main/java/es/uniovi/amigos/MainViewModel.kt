package es.uniovi.amigos

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val _amigosList = MutableLiveData<List<Amigo>>()
    val amigosList: LiveData<List<Amigo>> = _amigosList

    private val locationFlow = application.createLocationFlow()

    private var userName: String? = null
    var userId: Int? = null

    init {
        Log.d("MainViewModel", "MainViewModel created")
        startPolling()
    }

    fun setUserName(name: String) {
        userName = name
        Log.d("MainViewModel", "Nombre de usuario establecido: $userName")

        viewModelScope.launch {
            try {
                val response = RetrofitClient.api.getAmigoByName(name)

                if (!response.isSuccessful) {
                    Log.e("MainViewModel", "Error HTTP getAmigoByName: ${response.code()}")
                    return@launch
                }

                val amigo = response.body()
                if (amigo == null) {
                    Log.e("MainViewModel", "Respuesta nula getAmigoByName")
                    return@launch
                }

                userId = amigo.id
                Log.d("MainViewModel", "Id de usuario obtenido: $userId")
            } catch (e: Exception) {
                Log.e("MainViewModel", "Excepción getAmigoByName: ${e.message}")
            }
        }
    }

    fun getAmigosList() {
        viewModelScope.launch {
            val response = RetrofitClient.api.getAmigos()

            if (!response.isSuccessful) {
                Log.e("MainViewModel", "Error HTTP: ${response.code()}")
                return@launch
            }

            val lista: List<Amigo> = response.body() ?: run {
                Log.e("MainViewModel", "Lista de amigos nula")
                return@launch
            }

            _amigosList.value = lista
            Log.d("MainViewModel", "Amigos: ${_amigosList.value}")
        }
    }

    private fun startPolling() {
        viewModelScope.launch {
            while (true) {
                Log.d("Polling", "Timer disparado, pidiendo amigos...")
                getAmigosList()
                delay(5000)
            }
        }
    }

    fun startLocationUpdates() {
        viewModelScope.launch {
            locationFlow.collect { result ->
                if (result is LocationResult.NewLocation) {
                    val location = result.location
                    Log.d("GPS", "Nueva ubicación: ${location.latitude}, ${location.longitude}")

                    userId?.let { idNoNulo ->
                        try {
                            val payload = LocationPayload(
                                latitud = location.latitude,
                                longitud = location.longitude
                            )

                            val response = RetrofitClient.api.updateAmigoPosition(idNoNulo, payload)

                            if (!response.isSuccessful) {
                                Log.e("GPS", "Error HTTP update: ${response.code()}")
                            } else {
                                Log.d("GPS", "Posición actualizada: ${response.body()}")
                            }
                        } catch (e: Exception) {
                            Log.e("GPS", "Excepción al actualizar posición: ${e.message}")
                        }
                    }
                } else if (result is LocationResult.ProviderDisabled) {
                    Log.w("GPS", "El proveedor de GPS está desactivado.")
                } else if (result is LocationResult.PermissionDenied) {
                    Log.e("GPS", "Permiso de ubicación denegado.")
                }
            }
        }
    }
}

