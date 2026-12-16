package com.example.myapplication.data.remote

import com.example.myapplication.data.model.CotizacionItem
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path

data class LoginRequest(
    val tenantId: String,
    val correo: String,
    val clave: String
)

data class LoginResponse(
    val success: Boolean,
    val mensaje: String? = null,
    val nombreUsuario: String? = null,
    val token: String? = null
)

data class CotizacionRequest(
    val tenantId: String,
    val moneda: String,
    val items: List<CotizacionItem>,
    val subtotal: Double,
    val impuesto: Double,
    val total: Double
)

interface ApiService {

    @POST("api/login")
    suspend fun login(@Body request: LoginRequest): Response<LoginResponse>

    @POST("api/cotizaciones")
    suspend fun guardarCotizacion(@Body request: CotizacionRequest): Response<Unit>

    @GET("api/cotizaciones")
    suspend fun obtenerCotizaciones(): Response<List<CotizacionItem>>

    @DELETE("api/cotizaciones/{id}")
    suspend fun eliminarCotizacion(@Path("id") id: Int): Response<Unit>
}