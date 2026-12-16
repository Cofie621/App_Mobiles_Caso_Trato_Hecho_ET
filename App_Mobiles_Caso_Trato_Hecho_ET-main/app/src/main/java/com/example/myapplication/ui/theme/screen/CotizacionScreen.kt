package com.example.myapplication.ui.theme.screen

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.example.myapplication.data.model.ConversorMoneda
import com.example.myapplication.viewModel.CotizacionViewModel
import com.example.myapplication.viewModel.LoginViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun CotizacionScreen(
    navController: NavController,
    cotizacionViewModel: CotizacionViewModel,
    loginViewModel: LoginViewModel
) {
    val estadoCotizacion by cotizacionViewModel.uiState.collectAsState()
    val estadoLogin by loginViewModel.estado.collectAsState()

    LaunchedEffect(Unit) {
        cotizacionViewModel.cargarCotizacionesDesdeApi()
    }

    var productoInput by remember { mutableStateOf("") }
    var precioInput by remember { mutableStateOf("") }
    var cantidadInput by remember { mutableStateOf("1") }
    var nombreCliente by remember { mutableStateOf("") }

    var errorFormulario by remember { mutableStateOf<String?>(null) }
    var errorProducto by remember { mutableStateOf(false) }
    var errorPrecio by remember { mutableStateOf(false) }
    var errorCantidad by remember { mutableStateOf(false) }
    var errorCliente by remember { mutableStateOf(false) }

    val scope = rememberCoroutineScope()
    var finalizando by remember { mutableStateOf(false) }

    val subtotal = estadoCotizacion.items.sumOf { it.precio * it.cantidad }
    val impuesto = subtotal * 0.19
    val totalFinal = subtotal + impuesto

    fun validarCamposCompletos(): Boolean {
        val productoLimpio = productoInput.trim()
        val precioNumero = precioInput.trim().replace(",", ".").toDoubleOrNull()
        val cantidadNumero = cantidadInput.trim().toIntOrNull()
        val clienteLimpio = nombreCliente.trim()

        val prodInvalido = productoLimpio.isBlank()
        val precioInvalido = precioNumero == null || precioNumero <= 0.0
        val cantidadInvalida = cantidadNumero == null || cantidadNumero < 1 || cantidadNumero > 10
        val clienteInvalido = clienteLimpio.isBlank()

        errorProducto = prodInvalido
        errorPrecio = precioInvalido
        errorCantidad = cantidadInvalida
        errorCliente = clienteInvalido

        errorFormulario = when {
            prodInvalido && precioInvalido && cantidadInvalida && clienteInvalido ->
                "Completa Producto, Precio, Cantidad (1 a 10) y Nombre del Cliente."
            prodInvalido ->
                "Ingresa el nombre del producto."
            precioInvalido ->
                "Ingresa un precio válido mayor a 0."
            cantidadInvalida ->
                "Ingresa una cantidad entre 1 y 10 (máximo 10)."
            clienteInvalido ->
                "Ingresa el nombre del cliente."
            else -> null
        }

        return !prodInvalido && !precioInvalido && !cantidadInvalida && !clienteInvalido
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            Text(
                text = "Nueva Cotizacion",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )

            OutlinedButton(
                onClick = { navController.popBackStack() },
                modifier = Modifier
                    .width(90.dp)
                    .height(36.dp)
            ) {
                Text(text = "Volver", fontSize = 12.sp)
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = estadoLogin.tenantId.ifBlank { "Nombre usuario" },
                fontSize = 13.sp,
                color = Color.Gray
            )

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "CONFIGURACIÓN DE MONEDA",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = "Moneda:", fontSize = 14.sp)
                Spacer(modifier = Modifier.width(16.dp))
                listOf("CLP", "UF", "USD").forEach { moneda ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(end = 12.dp)
                    ) {
                        RadioButton(
                            selected = estadoCotizacion.moneda == moneda,
                            onClick = { cotizacionViewModel.cambiarMoneda(moneda) }
                        )
                        Text(text = moneda, fontSize = 14.sp)
                    }
                }
            }

            when {
                estadoCotizacion.cargandoIndicadores -> Text(
                    text = "Cargando UF y dólar desde mindicador.cl...",
                    fontSize = 11.sp,
                    color = Color.Gray
                )
                estadoCotizacion.errorIndicadores != null -> Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = estadoCotizacion.errorIndicadores ?: "",
                        fontSize = 11.sp,
                        color = Color.Red
                    )
                    TextButton(onClick = { cotizacionViewModel.cargarIndicadores() }) {
                        Text(text = "Reintentar", fontSize = 11.sp)
                    }
                }
                else -> Text(
                    text = "UF hoy: " +
                            (estadoCotizacion.valorUf?.let { ConversorMoneda.formatear(it, "CLP") } ?: "-") +
                            "  |  Dólar hoy: " +
                            (estadoCotizacion.valorDolar?.let { ConversorMoneda.formatear(it, "CLP") } ?: "-") +
                            "  (mindicador.cl)",
                    fontSize = 11.sp,
                    color = Color.Gray
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "ÍTEMS / PRODUCTOS",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = productoInput,
                    onValueChange = {
                        productoInput = it
                        errorProducto = false
                        errorFormulario = null
                    },
                    placeholder = { Text("Producto") },
                    isError = errorProducto,
                    singleLine = true,
                    modifier = Modifier.weight(2f)
                )
                OutlinedTextField(
                    value = precioInput,
                    onValueChange = {
                        precioInput = it
                        errorPrecio = false
                        errorFormulario = null
                    },
                    placeholder = { Text("Precio") },
                    isError = errorPrecio,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1.1f)
                )
                OutlinedTextField(
                    value = cantidadInput,
                    onValueChange = { nuevoValor ->
                        val soloDigitos = nuevoValor.filter { it.isDigit() }
                        val numero = soloDigitos.toIntOrNull()
                        if (soloDigitos.isEmpty()) {
                            cantidadInput = ""
                        } else if (numero != null && numero <= 10) {
                            cantidadInput = soloDigitos
                        } else {
                            cantidadInput = "10"
                        }
                        errorCantidad = false
                        errorFormulario = null
                    },
                    placeholder = { Text("Cant.") },
                    isError = errorCantidad,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(0.9f)
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(text = "Nombre", fontSize = 14.sp, fontWeight = FontWeight.Bold)
            OutlinedTextField(
                value = nombreCliente,
                onValueChange = {
                    nombreCliente = it
                    errorCliente = false
                    errorFormulario = null
                },
                label = { Text("Nombre del Cliente") },
                isError = errorCliente,
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            if (errorFormulario != null) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = errorFormulario ?: "",
                    fontSize = 11.sp,
                    color = Color.Red,
                    fontWeight = FontWeight.Medium
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Button(
                onClick = {
                    if (validarCamposCompletos()) {
                        val precio = precioInput.trim().replace(",", ".").toDouble()
                        val cantidad = cantidadInput.trim().toInt()
                        cotizacionViewModel.agregarProducto(
                            descripcion = productoInput.trim(),
                            precio = precio,
                            cantidad = cantidad,
                            NombreCliente = nombreCliente.trim()
                        )
                        productoInput = ""
                        precioInput = ""
                        cantidadInput = "1"
                        errorFormulario = null
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Agregar Producto", fontSize = 12.sp)
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Tabla de cotizaciones recientes",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp)
                    .border(1.dp, Color.Gray, RoundedCornerShape(8.dp))
                    .padding(8.dp)
            ) {
                LazyColumn {
                    items(
                        items = estadoCotizacion.items,
                        key = { item -> item.id ?: "${item.descripcion}_${item.hashCode()}" }
                    ) { item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${item.cantidad} ----- ${item.descripcion} ----- ($${item.precio}), Cliente: ${item.NombreCliente}",
                                fontSize = 11.sp,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(
                                onClick = { cotizacionViewModel.eliminarProducto(item) },
                                contentPadding = PaddingValues(0.dp),
                                modifier = Modifier.height(24.dp)
                            ) {
                                Text(
                                    text = "X",
                                    fontSize = 12.sp,
                                    color = Color.Red,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "RESUMEN Y TOTALES",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, Color.Gray, RoundedCornerShape(8.dp))
                    .padding(10.dp)
            ) {
                Column {
                    Text(
                        text = "Subtotal: $$subtotal",
                        fontSize = 12.sp
                    )
                    Text(
                        text = "Descuento Aplicado (%): 0%",
                        fontSize = 12.sp
                    )
                    Text(
                        text = "Impuesto: $$impuesto",
                        fontSize = 12.sp
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                    Text(
                        text = "TOTAL FINAL: ${ConversorMoneda.formatear(totalFinal, "CLP")}",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                    if (estadoCotizacion.moneda != "CLP") {
                        val totalConvertido = ConversorMoneda.convertir(
                            totalFinal,
                            estadoCotizacion.moneda,
                            estadoCotizacion.valorUf,
                            estadoCotizacion.valorDolar
                        )
                        Text(
                            text = if (totalConvertido != null) {
                                "TOTAL EN ${estadoCotizacion.moneda}: " +
                                        ConversorMoneda.formatear(totalConvertido, estadoCotizacion.moneda)
                            } else {
                                "TOTAL EN ${estadoCotizacion.moneda}: sin valor de mindicador.cl"
                            },
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Button(
            onClick = {
                if (finalizando) return@Button
                if (!validarCamposCompletos()) {
                    return@Button
                }
                if (estadoCotizacion.items.isEmpty()) {
                    errorFormulario = "Agrega al menos un producto antes de finalizar."
                    return@Button
                }

                finalizando = true
                val precio = precioInput.trim().replace(",", ".").toDouble()
                val cantidad = cantidadInput.trim().toInt()
                val desc = productoInput.trim()
                val cli = nombreCliente.trim()

                cotizacionViewModel.agregarProducto(
                    descripcion = desc,
                    precio = precio,
                    cantidad = cantidad,
                    NombreCliente = cli
                )
                productoInput = ""
                precioInput = ""
                cantidadInput = "1"
                errorFormulario = null

                scope.launch {
                    delay(450L)
                    cotizacionViewModel.cargarCotizacionesDesdeApi()
                    delay(250L)
                    finalizando = false
                    navController.navigate(route = "resumen")
                }
            },
            enabled = !finalizando,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
        ) {
            Text(
                text = if (finalizando) "GUARDANDO..." else "FINALIZAR Y ENVIAR AL CLIENTE",
                fontSize = 13.sp
            )
        }
    }
}