package com.example.myapplication.data.remote

import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import java.util.concurrent.TimeUnit

/**
 * API EXTERNA: mindicador.cl (indicadores económicos de Chile).
 * GET https://mindicador.cl/api devuelve muchos indicadores; solo leemos la UF y el dólar.
 */

// Un indicador de la respuesta (solo usamos su valor en pesos)
data class Indicador(
    val codigo: String? = null,
    val fecha: String? = null,
    val valor: Double? = null
)

// Respuesta de GET /api con los dos indicadores que usa la app
data class Indicadores(
    val uf: Indicador? = null,
    val dolar: Indicador? = null
)

/** Endpoint de la API externa. */
interface IndicadoresApi {
    @GET("api")
    suspend fun obtenerIndicadores(): Indicadores
}

/**
 * Instancia de Retrofit para la API externa.
 * Está separada de RetrofitInstance (nuestro microservicio) porque tiene otra URL base.
 */
object IndicadoresInstance {

    private const val BASE_URL = "https://mindicador.cl/"

    // mindicador.cl a veces tarda en responder, por eso los tiempos son más largos
    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build()

    val api: IndicadoresApi by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(IndicadoresApi::class.java)
    }
}
