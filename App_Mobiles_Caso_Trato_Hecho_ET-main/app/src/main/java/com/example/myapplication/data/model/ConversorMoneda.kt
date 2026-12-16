package com.example.myapplication.data.model

import java.util.Locale

/**
 * Convierte montos en pesos chilenos (CLP) a la moneda elegida
 * usando los valores de la UF y del dólar que entrega mindicador.cl.
 */
object ConversorMoneda {

    /**
     * @param montoClp monto en pesos chilenos
     * @param moneda "CLP", "UF" o "USD"
     * @param valorUf valor de 1 UF en pesos (null si aún no se carga)
     * @param valorDolar valor de 1 dólar en pesos (null si aún no se carga)
     * @return el monto convertido, o null si falta el valor del indicador
     */
    fun convertir(montoClp: Double, moneda: String, valorUf: Double?, valorDolar: Double?): Double? {
        return when (moneda) {
            "CLP" -> montoClp
            "UF" -> if (valorUf != null && valorUf > 0) montoClp / valorUf else null
            "USD" -> if (valorDolar != null && valorDolar > 0) montoClp / valorDolar else null
            else -> null
        }
    }

    /** Formato para mostrar: CLP sin decimales, UF y USD con 2 decimales. */
    fun formatear(monto: Double, moneda: String): String {
        val chile = Locale("es", "CL")
        return when (moneda) {
            "CLP" -> "$" + String.format(chile, "%,.0f", monto) + " CLP"
            "UF" -> String.format(chile, "%,.2f", monto) + " UF"
            "USD" -> "US$" + String.format(chile, "%,.2f", monto)
            else -> String.format(chile, "%,.2f", monto)
        }
    }
}
