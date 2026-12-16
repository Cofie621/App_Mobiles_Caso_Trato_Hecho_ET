package com.example.myapplication
import com.example.myapplication.data.model.CotizacionEstado
import com.example.myapplication.data.model.CotizacionItem
import com.example.myapplication.data.model.LoginUiState
import com.example.myapplication.data.remote.CotizacionRequest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PruebasUnitarias {
    // Helpers que reflejan las reglas de cálculo de tu CotizacionViewModel
    private fun calcularSubtotal(items: List<CotizacionItem>): Double =
        items.sumOf { it.precio * it.cantidad }

    private fun calcularImpuesto(subtotal: Double): Double =
        subtotal * 0.19

    private fun calcularTotalFinal(subtotal: Double, impuesto: Double): Double =
        subtotal + impuesto

    // 1. Verifica que un CotizacionItem tenga cantidad por defecto igual a 1 y conserve sus campos
    @Test
    fun crearCotizacionItem_conCantidadPorDefecto_asignaValoresCorrectos() {
        val item = CotizacionItem(
            descripcion = "Teclado Mecánico RGB",
            precio = 35990.0,
            NombreCliente = "Brandon"
        )

        assertEquals("Teclado Mecánico RGB", item.descripcion)
        assertEquals(35990.0, item.precio, 0.001)
        assertEquals(1, item.cantidad)
        assertEquals("Brandon", item.NombreCliente)
    }

    // 2. Verifica que el estado inicial de CotizacionEstado tenga moneda CLP y lista vacía
    @Test
    fun cotizacionEstadoInicial_tieneMonedaClpYListaVacia() {
        val estado = CotizacionEstado()

        assertEquals("CLP", estado.moneda)
        assertTrue(estado.items.isEmpty())
    }

    // 3. Verifica agregar un producto a la lista del estado
    @Test
    fun agregarProducto_aListaVacia_incrementaTamanoEnUno() {
        val inicial = CotizacionEstado()
        val nuevo = CotizacionItem("Mouse Inalámbrico", 14990.0, 1, "Cliente Inicial")

        val actualizado = inicial.copy(items = inicial.items + nuevo)

        assertEquals(1, actualizado.items.size)
        assertEquals("Mouse Inalámbrico", actualizado.items.first().descripcion)
    }

    // 4. Verifica eliminar un producto por descripción sin afectar los demás
    @Test
    fun eliminarProducto_porDescripcion_quitaSoloElItemCoincidente() {
        val items = listOf(
            CotizacionItem("Teclado Mecánico RGB", 35990.0, 1, "Cliente 1"),
            CotizacionItem("Audífonos Gamer", 24990.0, 1, "Cliente 2")
        )

        val filtrados = items.filterNot { it.descripcion == "Teclado Mecánico RGB" }

        assertEquals(1, filtrados.size)
        assertEquals("Audífonos Gamer", filtrados.first().descripcion)
    }

    // 5. Verifica el cálculo de subtotal considerando precio * cantidad de múltiples ítems
    @Test
    fun calcularSubtotal_conMultiplesCantidades_sumaCorrectamente() {
        val items = listOf(
            CotizacionItem("Mouse Inalámbrico", 15000.0, 2, "Cliente 1"),
            CotizacionItem("Audífonos Gamer", 20000.0, 1, "Cliente 2")
        )

        val subtotal = calcularSubtotal(items)

        assertEquals(50000.0, subtotal, 0.001)
    }

    // 6. Verifica el cálculo del impuesto IVA (19%) sobre el subtotal
    @Test
    fun calcularImpuesto_iva19Porciento_calculaMontoExacto() {
        val subtotal = 100000.0

        val impuesto = calcularImpuesto(subtotal)

        assertEquals(19000.0, impuesto, 0.001)
    }

    // 7. Verifica el cálculo del total final (subtotal + IVA 19%)
    @Test
    fun calcularTotalFinal_sumaSubtotalMasImpuesto_retornaTotalEsperado() {
        val items = listOf(
            CotizacionItem("Producto Prueba", 10000.0, 1, "Brandon")
        )
        val subtotal = calcularSubtotal(items)
        val impuesto = calcularImpuesto(subtotal)

        val total = calcularTotalFinal(subtotal, impuesto)

        assertEquals(11900.0, total, 0.001)
    }

    // 8. Verifica que una lista vacía arroje 0.0 en subtotal, impuesto y total
    @Test
    fun calcularTotales_conListaVacia_retornaCero() {
        val subtotal = calcularSubtotal(emptyList())
        val impuesto = calcularImpuesto(subtotal)
        val total = calcularTotalFinal(subtotal, impuesto)

        assertEquals(0.0, subtotal, 0.001)
        assertEquals(0.0, impuesto, 0.001)
        assertEquals(0.0, total, 0.001)
    }

    // 9. Verifica el cambio de moneda (CLP -> UF / USD) en CotizacionEstado
    @Test
    fun cambiarMoneda_aUsd_actualizaEstadoSinPerderItems() {
        val items = listOf(CotizacionItem("Monitor", 120000.0, 1, "Empresa"))
        val estadoInicial = CotizacionEstado(moneda = "CLP", items = items)

        val estadoActualizado = estadoInicial.copy(moneda = "USD")

        assertEquals("USD", estadoActualizado.moneda)
        assertEquals(1, estadoActualizado.items.size)
        assertNotEquals(estadoInicial.moneda, estadoActualizado.moneda)
    }

    // 10. Verifica que CotizacionRequest arme correctamente el cuerpo enviado a POST /api/cotizaciones
    @Test
    fun cotizacionRequest_conItemsYTotales_construyePayloadCorrectamente() {
        val items = listOf(
            CotizacionItem("Teclado Mecánico RGB", 35990.0, 1, "Brandon")
        )
        val subtotal = calcularSubtotal(items)
        val impuesto = calcularImpuesto(subtotal)
        val total = calcularTotalFinal(subtotal, impuesto)

        val request = CotizacionRequest(
            tenantId = "empresa",
            moneda = "CLP",
            items = items,
            subtotal = subtotal,
            impuesto = impuesto,
            total = total
        )

        assertEquals("empresa", request.tenantId)
        assertEquals("CLP", request.moneda)
        assertEquals(1, request.items.size)
        assertEquals(35990.0, request.subtotal, 0.001)
        assertEquals(6838.1, request.impuesto, 0.001)
        assertEquals(42828.1, request.total, 0.001)
    }
}