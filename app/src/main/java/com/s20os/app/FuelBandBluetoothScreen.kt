package com.s20os.app

import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothSocket
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Handler
import android.os.Looper
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import java.io.IOException
import java.util.UUID
import java.util.concurrent.Executors

private data class ClassicFuelBandDevice(
    val device: BluetoothDevice,
    val name: String,
    val bonded: Boolean,
    val uuids: List<UUID> = emptyList()
)

private val FuelBandSppUuid = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")

@Composable
fun FuelBandScreen(onRequestPermission: (() -> Unit) -> Unit) {
    var selectedTab by remember { mutableIntStateOf(0) }
    Column(Modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = selectedTab) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Bluetooth") })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("USB") })
        }
        if (selectedTab == 0) FuelBandBluetoothScreen(onRequestPermission)
        else FuelBandUsbScreen()
    }
}

@Composable
fun FuelBandBluetoothScreen(onRequestPermission: (() -> Unit) -> Unit) {
    val context = LocalContext.current
    val adapter = remember {
        (context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager).adapter
    }
    val executor = remember { Executors.newSingleThreadExecutor() }
    var devices by remember { mutableStateOf(emptyList<ClassicFuelBandDevice>()) }
    var status by remember { mutableStateOf("Ative o Bluetooth e procure a FuelBand em modo de pareamento.") }
    var connected by remember { mutableStateOf(false) }
    var socket by remember { mutableStateOf<BluetoothSocket?>(null) }
    val currentSocket by rememberUpdatedState(socket)

    fun refreshBonded() {
        val a = adapter ?: return
        try {
            val bonded = a.bondedDevices.map { device ->
                val name = try { device.name ?: "Dispositivo Bluetooth" } catch (_: SecurityException) { "Dispositivo Bluetooth" }
                ClassicFuelBandDevice(device, name, true, device.uuids?.map { it.uuid } ?: emptyList())
            }
            devices = (devices.filterNot { it.bonded } + bonded).distinctBy { it.device.address }
        } catch (_: SecurityException) {
            status = "Permissão Bluetooth necessária para listar dispositivos pareados."
        }
    }

    DisposableEffect(context, adapter) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(receiverContext: Context?, intent: Intent?) {
                when (intent?.action) {
                    BluetoothDevice.ACTION_FOUND -> {
                        @Suppress("DEPRECATION")
                        val device = intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE) as? BluetoothDevice
                        if (device != null) {
                            val name = try { device.name ?: "Dispositivo Bluetooth" } catch (_: SecurityException) { "Dispositivo Bluetooth" }
                            devices = (devices.filterNot { it.device.address == device.address } + ClassicFuelBandDevice(device, name, false))
                            try { device.fetchUuidsWithSdp() } catch (_: SecurityException) { }
                        }
                    }
                    BluetoothDevice.ACTION_UUID -> {
                        @Suppress("DEPRECATION")
                        val device = intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE) as? BluetoothDevice
                        @Suppress("DEPRECATION")
                        val uuids = intent.getParcelableArrayExtra(BluetoothDevice.EXTRA_UUID)
                            ?.mapNotNull { (it as? android.os.ParcelUuid)?.uuid }.orEmpty()
                        if (device != null) devices = devices.map {
                            if (it.device.address == device.address) it.copy(uuids = uuids) else it
                        }
                    }
                    BluetoothDevice.ACTION_BOND_STATE_CHANGED -> {
                        @Suppress("DEPRECATION")
                        val device = intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE) as? BluetoothDevice
                        if (device != null) {
                            val isBonded = intent.getIntExtra(BluetoothDevice.EXTRA_BOND_STATE, BluetoothDevice.BOND_NONE) == BluetoothDevice.BOND_BONDED
                            val name = try { device.name ?: "Dispositivo Bluetooth" } catch (_: SecurityException) { "Dispositivo Bluetooth" }
                            devices = (devices.filterNot { it.device.address == device.address } + ClassicFuelBandDevice(device, name, isBonded, device.uuids?.map { it.uuid }.orEmpty()))
                            if (isBonded) try { device.fetchUuidsWithSdp() } catch (_: SecurityException) { }
                        }
                    }
                    BluetoothAdapter.ACTION_DISCOVERY_FINISHED -> status = "Busca Bluetooth concluída."
                }
            }
        }
        val filter = IntentFilter().apply {
            addAction(BluetoothDevice.ACTION_FOUND)
            addAction(BluetoothDevice.ACTION_UUID)
            addAction(BluetoothDevice.ACTION_BOND_STATE_CHANGED)
            addAction(BluetoothAdapter.ACTION_DISCOVERY_FINISHED)
        }
        ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_EXPORTED)
        refreshBonded()
        onDispose {
            try { adapter?.cancelDiscovery() } catch (_: SecurityException) { }
            context.unregisterReceiver(receiver)
            currentSocket?.closeQuietly()
            executor.shutdownNow()
        }
    }

    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Text("FUELBAND ORIGINAL · BLUETOOTH", color = Color(0xFFA78BFA), fontSize = 17.sp)
        Spacer(Modifier.height(8.dp))
        Text("A original usa Bluetooth clássico. Segure o botão da pulseira até aparecer o símbolo Bluetooth e pressione novamente para iniciar o pareamento.", color = Color(0xFF9A9BAC), fontSize = 12.sp)
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = {
                onRequestPermission {
                    val a = adapter
                    if (a == null) status = "Bluetooth indisponível neste telefone."
                    else try {
                        if (!a.isEnabled) status = "Ative o Bluetooth do telefone nas Configurações."
                        else {
                            devices = devices.filter { it.bonded }
                            status = "Procurando FuelBand e outros dispositivos Bluetooth clássicos…"
                            a.startDiscovery()
                        }
                    } catch (_: SecurityException) { status = "Permissão de busca Bluetooth negada." }
                }
            }) { Text("Procurar") }
            OutlinedButton(onClick = {
                onRequestPermission {
                    try {
                        socket?.closeQuietly()
                        socket = null
                        connected = false
                        status = "Conexão Bluetooth encerrada."
                    } catch (_: Exception) { status = "Não foi possível encerrar a conexão." }
                }
            }, enabled = connected) { Text("Desconectar") }
        }
        Spacer(Modifier.height(8.dp))
        Text(status, color = Color.White, fontSize = 12.sp)
        Spacer(Modifier.height(8.dp))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(devices, key = { it.device.address }) { item ->
                Column(Modifier.fillMaxWidth().background(Color(0xFF171922), RoundedCornerShape(12.dp)).padding(12.dp)) {
                    Text(item.name + if (item.bonded) " · pareado" else " · encontrado", color = Color.White)
                    Text(item.device.address, color = Color(0xFF9A9BAC), fontSize = 10.sp)
                    if (item.uuids.isNotEmpty()) Text("Serviços: ${item.uuids.joinToString()}", color = Color(0xFF9A9BAC), fontSize = 10.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (!item.bonded) TextButton(onClick = {
                            onRequestPermission {
                                try {
                                    if (item.device.createBond()) status = "Pedido de pareamento enviado; confirme no telefone e na pulseira."
                                    else status = "Android não iniciou o pareamento."
                                } catch (_: SecurityException) { status = "Permissão Bluetooth negada." }
                            }
                        }) { Text("Parear") }
                        if (item.bonded) TextButton(onClick = {
                            onRequestPermission {
                                val serviceUuid = item.uuids.firstOrNull { it == FuelBandSppUuid }
                                    ?: item.uuids.firstOrNull()
                                    ?: if (item.name.contains("FuelBand", ignoreCase = true)) FuelBandSppUuid else null
                                if (serviceUuid == null) {
                                    status = "Nenhum serviço RFCOMM anunciado. Atualize os serviços do dispositivo e tente novamente."
                                } else {
                                    status = "Abrindo conexão Bluetooth sem enviar dados…"
                                    executor.execute {
                                        var candidate: BluetoothSocket? = null
                                        try {
                                            adapter?.cancelDiscovery()
                                            val connectedSocket = item.device.createRfcommSocketToServiceRecord(serviceUuid)
                                            candidate = connectedSocket
                                            connectedSocket.connect()
                                            Handler(Looper.getMainLooper()).post {
                                                socket = connectedSocket
                                                connected = true
                                                status = "Conexão Bluetooth estabelecida. Nenhum comando ou dado foi enviado."
                                            }
                                        } catch (error: IOException) {
                                            candidate?.closeQuietly()
                                            Handler(Looper.getMainLooper()).post {
                                                status = "Conexão não estabelecida (${error.message ?: "serviço indisponível"}). Verifique o pareamento e o modo Bluetooth da pulseira."
                                            }
                                        } catch (error: SecurityException) {
                                            candidate?.closeQuietly()
                                            Handler(Looper.getMainLooper()).post { status = "Permissão Bluetooth negada." }
                                        }
                                    }
                                }
                            }
                        }) { Text("Conectar sem enviar dados") }
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text("A conexão apenas abre o canal Bluetooth. Não lemos características, não enviamos comandos e não alteramos firmware. Se a pulseira não anunciar um serviço RFCOMM compatível, o S20 OS informará que a conexão não foi possível.", color = Color(0xFF9A9BAC), fontSize = 10.sp)
    }
}

private fun BluetoothSocket.closeQuietly() {
    try { close() } catch (_: IOException) { }
}
