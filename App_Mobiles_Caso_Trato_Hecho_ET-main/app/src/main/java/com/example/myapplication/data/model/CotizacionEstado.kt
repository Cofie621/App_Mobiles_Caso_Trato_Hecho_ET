package com.example.myapplication.data.model

data class CotizacionItem(
    val id: Int? = null,
    val descripcion: String,
    val precio: Double,
    val cantidad: Int = 1,
    val NombreCliente: String
)

data class CotizacionEstado(
    val moneda: String = "CLP",
    val items: List<CotizacionItem> = emptyList(),
    // Valores de la API externa mindicador.cl (en pesos chilenos)
    val valorUf: Double? = null,
    val valorDolar: Double? = null,
    val cargandoIndicadores: Boolean = false,
    val errorIndicadores: String? = null
)