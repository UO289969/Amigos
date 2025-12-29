package es.uniovi.amigos

import com.google.gson.annotations.SerializedName
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.PUT
import retrofit2.http.Path

data class Amigo(
    @SerializedName("id") val id: Int,
    @SerializedName("name") val nombre: String?,
    @SerializedName("lati") val latitud: Double,
    @SerializedName("longi") val longitud: Double
)

data class LocationPayload(
    @SerializedName("lati") val latitud: Double,
    @SerializedName("longi") val longitud: Double
)

interface AmigosApiService {
    @GET("/api/amigos")
    suspend fun getAmigos(): Response<List<Amigo>>

    @GET("api/amigo/byName/{name}")
    suspend fun getAmigoByName(
        @Path("name") name: String
    ): Response<Amigo>

    @PUT("api/amigo/{id}")
    suspend fun updateAmigoPosition(
        @Path("id") amigoId: Int,
        @Body payload: LocationPayload
    ): Response<Amigo>
}

object RetrofitClient {

    private const val BASE_URL = "https://ernestine-melanous-coeducationally.ngrok-free.dev/"

    val api: AmigosApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(AmigosApiService::class.java)
    }
}
