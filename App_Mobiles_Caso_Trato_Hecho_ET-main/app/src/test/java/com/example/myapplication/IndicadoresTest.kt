package com.example.myapplication

import com.example.myapplication.data.model.ConversorMoneda
import com.example.myapplication.data.remote.Indicadores
import com.google.gson.Gson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Pruebas de la integración con la API externa mindicador.cl:
 * lectura del JSON y conversión de montos CLP a UF y USD.
 */
class IndicadoresTest {

    // 1. El JSON real de mindicador.cl (recortado) se convierte bien al modelo Indicadores
    @Test
    fun respuestaMindicador_seLeeConGson_obtieneUfYDolar() {
        val json = """
            {
              "version": "1.7.0",
              "autor": "mindicador.cl",
              "uf": { "codigo": "uf", "nombre": "Unidad de fomento (UF)", "unidad_medida": "Pesos",
                      "fecha": "2026-11-29T03:00:00.000Z", "valor": 39500.25 },
              "dolar": { "codigo": "dolar", "nombre": "Dólar observado", "unidad_medida": "Pesos",
                         "fecha": "2026-11-28T03:00:00.000Z", "valor": 950.5 },
              "euro": { "codigo": "euro", "valor": 1010.0 }
            }
        """.trimIndent()

        val indicadores = Gson().fromJson(json, Indicadores::class.java)

        assertEquals(39500.25, indicadores.uf?.valor ?: 0.0, 0.001)
        assertEquals(950.5, indicadores.dolar?.valor ?: 0.0, 0.001)
        assertEquals("uf", indicadores.uf?.codigo)
    }

    // 2. En CLP el monto no cambia
    @Test
    fun convertir_aClp_devuelveElMismoMonto() {
        val resultado = ConversorMoneda.convertir(42828.1, "CLP", 39500.0, 950.0)
        assertEquals(42828.1, resultado ?: 0.0, 0.001)
    }

    // 3. CLP a UF: se divide por el valor de la UF
    @Test
    fun convertir_aUf_dividePorValorUf() {
        val resultado = ConversorMoneda.convertir(79000.0, "UF", 39500.0, 950.0)
        assertEquals(2.0, resultado ?: 0.0, 0.0001)
    }

    // 4. CLP a USD: se divide por el valor del dólar
    @Test
    fun convertir_aUsd_dividePorValorDolar() {
        val resultado = ConversorMoneda.convertir(95000.0, "USD", 39500.0, 950.0)
        assertEquals(100.0, resultado ?: 0.0, 0.0001)
    }

    // 5. Si la API aún no responde (valor null), no se inventa un monto
    @Test
    fun convertir_sinValorDeIndicador_devuelveNull() {
        assertNull(ConversorMoneda.convertir(10000.0, "UF", null, 950.0))
        assertNull(ConversorMoneda.convertir(10000.0, "USD", 39500.0, null))
    }

    // 6. Un valor 0 o negativo se trata como inválido (evita dividir por cero)
    @Test
    fun convertir_conValorCero_devuelveNull() {
        assertNull(ConversorMoneda.convertir(10000.0, "USD", 39500.0, 0.0))
    }
}
