package com.example.myapplication.repository

import android.content.Context
import com.example.myapplication.AlmacenamientoLocal
import com.example.myapplication.data.model.CotizacionItem
import com.example.myapplication.data.remote.CotizacionRequest
import com.example.myapplication.data.remote.RetrofitInstance

class CotizacionRepository(private val context: Context) {
    private val api = RetrofitInstance.api

    suspend fun guardarCotizacion(
        tenantId: String,
        moneda: String,
        items: List<CotizacionItem>,
        subtotal: Double,
        impuesto: Double,
        total: Double
    ): Result<Unit> {
        AlmacenamientoLocal.guardarCotizaciones(context, items)

        return try {
            val request = CotizacionRequest(tenantId, moneda, items, subtotal, impuesto, total)
            val response = api.guardarCotizacion(request)

            if (response.isSuccessful) {
                Result.success(Unit)
            } else {
                Result.failure(Exception("Error servidor: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun obtenerCotizacionesRemotas(): List<CotizacionItem> {
        return try {
            val response = api.obtenerCotizaciones()
            if (response.isSuccessful) {
                val itemsRemotos = response.body().orEmpty()
                AlmacenamientoLocal.guardarCotizaciones(context, itemsRemotos)
                itemsRemotos
            } else {
                AlmacenamientoLocal.obtenerCotizaciones(context)
            }
        } catch (e: Exception) {
            AlmacenamientoLocal.obtenerCotizaciones(context)
        }
    }

    suspend fun eliminarCotizacionRemota(id: Int): Result<Unit> {
        return try {
            val response = api.eliminarCotizacion(id)
            if (response.isSuccessful) {
                Result.success(Unit)
            } else {
                Result.failure(Exception("Error al eliminar en servidor: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun obtenerCotizaciones(): List<CotizacionItem> {
        return AlmacenamientoLocal.obtenerCotizaciones(context)
    }
}