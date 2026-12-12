package com.s20os.app

import android.content.Context
import android.content.BroadcastReceiver
import android.content.Intent
import android.content.IntentFilter
import android.app.PendingIntent
import android.os.Build
import android.hardware.usb.UsbConstants
import android.hardware.usb.UsbDevice
import android.hardware.usb.UsbManager
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner

private val UsbPanel = Color(0xFF171922)
private val UsbAccent = Color(0xFFA78BFA)
private val UsbMuted = Color(0xFF9A9BAC)
private const val FuelBandPermissionAction = "com.s20os.app.FUELBAND_USB_PERMISSION"

@Composable
fun FuelBandUsbScreen() {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val manager = remember {
        context.getSystemService(Context.USB_SERVICE) as UsbManager
    }

    var report by remember {
        mutableStateOf("Toque em Atualizar para procurar dispositivos USB.")
    }

    fun inspectDevices() {
        val devices = manager.deviceList.values.toList()

        report = if (devices.isEmpty()) {
            "Nenhum dispositivo USB encontrado.\n\nVerifique a conexão física e toque em Atualizar novamente."
        } else {
            devices.joinToString("\n\n------------------------\n\n") { device ->
                buildString {
                    val isFuelBand =
                        device.vendorId == 0x11AC &&
                        device.productId == 0x6565

                    appendLine(
                        if (isFuelBand) "NIKE FUELBAND IDENTIFICADO"
                        else "DISPOSITIVO USB"
                    )
                    appendLine("Nome: ${device.deviceName}")
                    appendLine("VID: %04X".format(device.vendorId))
                    appendLine("PID: %04X".format(device.productId))
                    appendLine("Classe: ${device.deviceClass}")
                    appendLine("Interfaces: ${device.interfaceCount}")

                    for (i in 0 until device.interfaceCount) {
                        val intf = device.getInterface(i)
                        appendLine("\nInterface $i")
                        appendLine("Classe: ${intf.interfaceClass}")
                        appendLine("Subclasse: ${intf.interfaceSubclass}")
                        appendLine("Protocolo: ${intf.interfaceProtocol}")
                        appendLine("Endpoints: ${intf.endpointCount}")

                        for (j in 0 until intf.endpointCount) {
                            val endpoint = intf.getEndpoint(j)
                            val direction = when (endpoint.direction) {
                                UsbConstants.USB_DIR_IN -> "IN"
                                UsbConstants.USB_DIR_OUT -> "OUT"
                                else -> "BIDIRECIONAL"
                            }

                            appendLine(
                                "  Endpoint $j: $direction | " +
                                "Endereço ${endpoint.address} | " +
                                "Tipo ${endpoint.type} | " +
                                "Pacote ${endpoint.maxPacketSize}"
                            )
                        }
                    }

                    if (isFuelBand) {
                        appendLine("\nCorrespondência VID/PID: Nike FuelBand identificada.")
                        appendLine("Use o botão abaixo para solicitar permissão USB ao Android.")
                    }
                }
            }
        }
    }

    LaunchedEffect(manager) { inspectDevices() }
    DisposableEffect(lifecycleOwner, manager) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) inspectDevices()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    DisposableEffect(context, manager) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(receiverContext: Context?, intent: Intent?) {
                when (intent?.action) {
                    UsbManager.ACTION_USB_DEVICE_ATTACHED, UsbManager.ACTION_USB_DEVICE_DETACHED -> inspectDevices()
                    FuelBandPermissionAction -> {
                        val permitted = intent.getBooleanExtra(UsbManager.EXTRA_PERMISSION_GRANTED, false)
                        val device = permissionDevice(intent)
                        if (permitted && device != null) {
                            report = describeFuelBandHid(device)
                        } else {
                            report = "A permissão USB não foi concedida. Nenhum dado foi acessado."
                        }
                    }
                }
            }
        }
        val filter = IntentFilter().apply {
            addAction(UsbManager.ACTION_USB_DEVICE_ATTACHED)
            addAction(UsbManager.ACTION_USB_DEVICE_DETACHED)
            addAction(FuelBandPermissionAction)
        }
        ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        onDispose { context.unregisterReceiver(receiver) }
    }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Text(
            "NIKE FUELBAND",
            color = UsbAccent,
            fontSize = 19.sp
        )

        Spacer(Modifier.height(8.dp))

        Text(
            "USB Host · identificação e inspeção HID",
            color = UsbMuted,
            fontSize = 12.sp
        )

        Spacer(Modifier.height(16.dp))

        Button(
            onClick = { inspectDevices() },
            colors = ButtonDefaults.buttonColors(
                containerColor = UsbAccent
            )
        ) {
            Text("Atualizar dispositivos USB", color = Color.Black)
        }

        Spacer(Modifier.height(8.dp))

        OutlinedButton(onClick = {
            val device = manager.deviceList.values.firstOrNull {
                it.vendorId == 0x11AC && it.productId == 0x6565
            }
            when {
                device == null -> report = "Nike FuelBand não encontrada. Conecte-a ao telefone com USB OTG e atualize a lista."
                manager.hasPermission(device) -> report = describeFuelBandHid(device)
                else -> {
                    val permissionIntent = PendingIntent.getBroadcast(
                        context, 0, Intent(FuelBandPermissionAction).setPackage(context.packageName),
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                    report = "Aguardando autorização USB…"
                    manager.requestPermission(device, permissionIntent)
                }
            }
        }) {
            Text("Autorizar e inspecionar USB HID")
        }

        Spacer(Modifier.height(14.dp))

        Column(
            Modifier
                .fillMaxWidth()
                .background(UsbPanel, RoundedCornerShape(14.dp))
                .padding(14.dp)
        ) {
            Text(
                report,
                color = Color.White,
                fontSize = 12.sp,
                lineHeight = 19.sp
            )
        }

        Spacer(Modifier.height(14.dp))

        Text(
            "A identificação USB e a permissão do Android não comprovam leitura de dados. " +
            "O protocolo HID da FuelBand ainda não foi confirmado; nenhum comando é enviado.",
            color = UsbMuted,
            fontSize = 11.sp
        )
    }
}

private fun describeFuelBandHid(device: UsbDevice): String {
    val hidInterfaces = (0 until device.interfaceCount)
        .map(device::getInterface)
        .filter { it.interfaceClass == UsbConstants.USB_CLASS_HID }
    if (hidInterfaces.isEmpty()) {
        return "FuelBand identificada e permissão concedida, mas o Android não expôs interface HID. Nenhum dado foi lido."
    }
    val summary = hidInterfaces.joinToString("\n") { intf ->
        "Interface ${intf.id}: subclasse ${intf.interfaceSubclass}, protocolo ${intf.interfaceProtocol}, " +
            "${intf.endpointCount} endpoint(s)"
    }
    return "FuelBand identificada · permissão USB concedida\n$summary\n\n" +
        "Nenhum relatório foi lido. O protocolo de leitura precisa ser confirmado antes de acessar dados."
}

@Suppress("DEPRECATION")
private fun permissionDevice(intent: Intent): UsbDevice? =
    if (Build.VERSION.SDK_INT >= 33) {
        intent.getParcelableExtra(UsbManager.EXTRA_DEVICE, UsbDevice::class.java)
    } else {
        intent.getParcelableExtra(UsbManager.EXTRA_DEVICE) as? UsbDevice
    }
