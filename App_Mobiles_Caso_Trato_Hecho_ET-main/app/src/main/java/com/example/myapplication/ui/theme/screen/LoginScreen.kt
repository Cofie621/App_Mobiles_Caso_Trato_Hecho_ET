package com.example.myapplication.ui.theme.screen

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.example.myapplication.repository.LoginRepository
import com.example.myapplication.viewModel.LoginViewModel
import kotlinx.coroutines.launch

@Composable
fun LoginScreen(
    navController: NavController,
    viewModel: LoginViewModel
) {
    val estado by viewModel.estado.collectAsState()
    var recordar by remember { mutableStateOf(false) }

    // Instancias para llamar a la API de forma asíncrona
    val scope = rememberCoroutineScope()
    val loginRepository = remember { LoginRepository() }
    var cargando by remember { mutableStateOf(false) }
    var mensajeErrorApi by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.Start
    ) {
        // Título exacto del boceto
        Text(
            text = "Trato Echo APP",
            fontSize = 24.sp,
            fontFamily = FontFamily.Monospace,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Campo Correo
        Text(text = "Correo", fontSize = 14.sp)
        OutlinedTextField(
            value = estado.correo,
            onValueChange = viewModel::onCorreoChange,
            modifier = Modifier.fillMaxWidth(),
            isError = estado.errores.correo != null
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Campo nombre
        Text(text = "Nombre", fontSize = 14.sp)
        OutlinedTextField(
            value = estado.tenantId,
            onValueChange = viewModel::onTenantIdChange,
            modifier = Modifier.fillMaxWidth(),
            isError = estado.errores.tenantId != null
        )
        Spacer(modifier = Modifier.height(16.dp))

        // Campo Contraseña
        Text(text = "Contraseña", fontSize = 14.sp)
        OutlinedTextField(
            value = estado.clave,
            onValueChange = viewModel::onClaveChange,
            visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth(),
            isError = estado.errores.clave != null
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Fila con Recordar y ¿Olvidaste tu contraseña?
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = recordar, onCheckedChange = { recordar = it })
                Text(text = "Recordar", fontSize = 14.sp)
            }
            TextButton(
                onClick = {
                    // Redirige a la pantalla de recuperación
                    navController.navigate("recuperar")
                }
            ) {
                Text(text = "¿Olvidaste tu contraseña?")
            }
        }

        // Muestra un aviso si falla la conexión con ngrok o la API rechaza el login
        if (mensajeErrorApi != null) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = mensajeErrorApi!!,
                color = Color.Red,
                fontSize = 13.sp
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Botón Iniciar Sesión conectado a la API
        Button(
            onClick = {
                if (viewModel.validarLogin()) {
                    cargando = true
                    mensajeErrorApi = null

                    scope.launch {
                        val resultado = loginRepository.login(
                            tenantid = estado.tenantId,
                            correo = estado.correo,
                            clave = estado.clave
                        )
                        cargando = false

                        resultado.onSuccess { respuesta ->
                            if (respuesta.success) {
                                navController.navigate("main")
                            } else {
                                mensajeErrorApi = respuesta.mensaje
                            }
                        }.onFailure { error ->
                            mensajeErrorApi = "Error de conexión: ${error.message}"
                        }
                    }
                }
            },
            enabled = !cargando,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
        ) {
            Text(
                text = if (cargando) "Conectando..." else "Iniciar Sesion",
                fontSize = 16.sp
            )
        }
    }
}
