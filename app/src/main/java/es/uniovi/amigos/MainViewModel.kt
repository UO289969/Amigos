package es.uniovi.amigos

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val _amigosList = MutableLiveData<List<Amigo>>()
    val amigosList: LiveData<List<Amigo>> = _amigosList

    private val locationFlow = application.createLocationFlow()

    private var userName: String? = null
    var userId: Int? = null

    init {
        Log.d("MainViewModel", "MainViewModel created")
    }

    fun setUserName(name: String) {
        val cleaned = name.trim()
        userName = cleaned
        Log.d("MainViewModel", "Nombre de usuario establecido: $userName")

        viewModelScope.launch {
            try {
                val amigosResponse = RetrofitClient.api.getAmigos()

                if (!amigosResponse.isSuccessful) {
                    Log.e("MainViewModel", "Error HTTP getAmigos: ${amigosResponse.code()}")
                    return@launch
                }

                val amigos = amigosResponse.body()
                if (amigos == null) {
                    Log.e("MainViewModel", "Respuesta nula getAmigos")
                    return@launch
                }

                val amigo = amigos.firstOrNull { it.nombre?.trim() == cleaned }
                if (amigo == null) {
                    Log.e("MainViewModel", "No existe amigo con nombre: $cleaned")
                    return@launch
                }

                userId = amigo.id

                val token = FirebaseMessaging.getInstance().token.await()

                Log.d("MainViewModel", "Usuario: $userName, Id: $userId, Token: $token")

                val idNoNulo = userId ?: return@launch
                val tokenResponse = RetrofitClient.api.updateAmigoDeviceToken(
                    idNoNulo,
                    DeviceTokenPayload(token)
                )

                if (!tokenResponse.isSuccessful) {
                    Log.e("MainViewModel", "Error HTTP update token: ${tokenResponse.code()}")
                } else {
                    Log.d("MainViewModel", "Token actualizado: ${tokenResponse.body()}")
                }
            } catch (e: Exception) {
                Log.e("MainViewModel", "Excepción setUserName: ${e.message}")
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





