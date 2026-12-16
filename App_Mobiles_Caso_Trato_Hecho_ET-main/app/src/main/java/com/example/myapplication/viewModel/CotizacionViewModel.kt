package com.example.myapplication.viewModel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.myapplication.AlmacenamientoLocal
import com.example.myapplication.data.model.ConversorMoneda
import com.example.myapplication.data.model.CotizacionEstado
import com.example.myapplication.data.model.CotizacionItem
import com.example.myapplication.data.remote.CotizacionRequest
import com.example.myapplication.data.remote.IndicadoresInstance
import com.example.myapplication.data.remote.RetrofitInstance
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class CotizacionViewModel(application: Application) : AndroidViewModel(application) {

    private val context = getApplication<Application>().applicationContext
    private val api = RetrofitInstance.api
    private val indicadoresApi = IndicadoresInstance.api

    private val _uiState = MutableStateFlow(
        CotizacionEstado(items = AlmacenamientoLocal.obtenerCotizaciones(context))
    )
    val uiState: StateFlow<CotizacionEstado> = _uiState.asStateFlow()

    private var cargandoApi = false

    init {
        cargarCotizacionesDesdeApi()
        cargarIndicadores()
    }

    fun cargarIndicadores() {
        _uiState.update { it.copy(cargandoIndicadores = true, errorIndicadores = null) }
        viewModelScope.launch {
            try {
                val indicadores = indicadoresApi.obtenerIndicadores()
                _uiState.update {
                    it.copy(
                        valorUf = indicadores.uf?.valor,
                        valorDolar = indicadores.dolar?.valor,
                        cargandoIndicadores = false
                    )
                }
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(
                        cargandoIndicadores = false,
                        errorIndicadores = "No se pudieron cargar la UF y el dólar"
                    )
                }
            }
        }
    }

    fun cargarCotizacionesDesdeApi() {
        if (cargandoApi) return
        viewModelScope.launch {
            cargandoApi = true
            try {
                val response = api.obtenerCotizaciones()
                if (response.isSuccessful) {
                    val itemsRemotos = response.body().orEmpty()
                    AlmacenamientoLocal.guardarCotizaciones(context, itemsRemotos)
                    _uiState.update { it.copy(items = itemsRemotos) }
                }
            } catch (_: Exception) {
                // Mantiene los datos locales si falla la red
            } finally {
                cargandoApi = false
            }
        }
    }

    fun cambiarMoneda(nuevaMoneda: String) {
        _uiState.update { it.copy(moneda = nuevaMoneda) }
    }

    fun agregarProducto(
        descripcion: String,
        precio: Double,
        cantidad: Int = 1,
        NombreCliente: String
    ) {
        val clienteLimpio = NombreCliente.trim().ifBlank { "Cliente General" }
        val nuevoItem = CotizacionItem(
            id = null,
            descripcion = descripcion.trim(),
            precio = precio,
            cantidad = cantidad,
            NombreCliente = clienteLimpio
        )

        val subtotalCalculado = (_uiState.value.items + nuevoItem).sumOf { it.precio * it.cantidad }
        val impuestoCalculado = subtotalCalculado * 0.19
        val totalCalculado = subtotalCalculado + impuestoCalculado

        viewModelScope.launch {
            try {
                val request = CotizacionRequest(
                    tenantId = "empresa",
                    moneda = _uiState.value.moneda,
                    items = listOf(nuevoItem),
                    subtotal = subtotalCalculado,
                    impuesto = impuestoCalculado,
                    total = totalCalculado
                )
                val response = api.guardarCotizacion(request)
                if (response.isSuccessful) {
                    cargandoApi = false
                    cargarCotizacionesDesdeApi()
                    return@launch
                }
            } catch (_: Exception) {
                // Si falla la red, agrega localmente
            }

            val listaLocal = _uiState.value.items + nuevoItem
            AlmacenamientoLocal.guardarCotizaciones(context, listaLocal)
            _uiState.update { it.copy(items = listaLocal) }
        }
    }

    fun calcularSubtotal(): Double {
        return _uiState.value.items.sumOf { it.precio * it.cantidad }
    }

    fun calcularImpuesto(): Double {
        return calcularSubtotal() * 0.19
    }

    fun calcularTotalFinal(): Double {
        return calcularSubtotal() + calcularImpuesto()
    }

    fun calcularTotalEnMonedaSeleccionada(): Double? {
        val estado = _uiState.value
        return ConversorMoneda.convertir(
            calcularTotalFinal(),
            estado.moneda,
            estado.valorUf,
            estado.valorDolar
        )
    }

    fun eliminarProducto(item: CotizacionItem) {
        val itemId = item.id
        if (itemId != null) {
            viewModelScope.launch {
                try {
                    val response = api.eliminarCotizacion(itemId)
                    if (response.isSuccessful) {
                        cargandoApi = false
                        cargarCotizacionesDesdeApi()
                        return@launch
                    }
                } catch (_: Exception) {
                    // Si falla la red, actualiza lista local
                }

                _uiState.update { estadoActual ->
                    val nuevaLista = estadoActual.items.filterNot { it.id == itemId }
                    AlmacenamientoLocal.guardarCotizaciones(context, nuevaLista)
                    estadoActual.copy(items = nuevaLista)
                }
            }
        } else {
            _uiState.update { estadoActual ->
                val index = estadoActual.items.indexOfFirst { it === item }
                val nuevaLista = if (index >= 0) {
                    estadoActual.items.filterIndexed { idx, _ -> idx != index }
                } else {
                    estadoActual.items.filterNot { it.descripcion == item.descripcion }
                }
                AlmacenamientoLocal.guardarCotizaciones(context, nuevaLista)
                estadoActual.copy(items = nuevaLista)
            }
        }
    }
}