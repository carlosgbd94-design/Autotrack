package com.example.data

import android.bluetooth.BluetoothClass
import android.bluetooth.BluetoothDevice

/**
 * Classic Bluetooth devices broadcast a Class of Device (CoD) during pairing — a fixed bitmask
 * the accessory itself reports describing what kind of hardware it is (car kit, headphones,
 * speaker, phone...). Android exposes it as [BluetoothDevice.getBluetoothClass]. This is the
 * closest thing Bluetooth has to a device "credential": we use it to tell a car's hands-free/
 * audio unit apart from headphones or a speaker without the user having to know their MAC
 * address or model name.
 */
object BluetoothDeviceClassifier {

    enum class Kind { CAR, HEADSET, SPEAKER, PHONE, OTHER }

    fun classify(device: BluetoothDevice): Kind {
        val deviceClass = try {
            device.bluetoothClass
        } catch (e: SecurityException) {
            null
        } ?: return Kind.OTHER

        return when (deviceClass.deviceClass) {
            BluetoothClass.Device.AUDIO_VIDEO_CAR_AUDIO,
            BluetoothClass.Device.AUDIO_VIDEO_HANDSFREE -> Kind.CAR

            BluetoothClass.Device.AUDIO_VIDEO_HEADPHONES,
            BluetoothClass.Device.AUDIO_VIDEO_WEARABLE_HEADSET -> Kind.HEADSET

            BluetoothClass.Device.AUDIO_VIDEO_LOUDSPEAKER,
            BluetoothClass.Device.AUDIO_VIDEO_PORTABLE_AUDIO,
            BluetoothClass.Device.AUDIO_VIDEO_HIFI_AUDIO -> Kind.SPEAKER

            BluetoothClass.Device.PHONE_SMART,
            BluetoothClass.Device.PHONE_CELLULAR,
            BluetoothClass.Device.PHONE_UNCATEGORIZED -> Kind.PHONE

            else -> {
                // Some head units under-report their minor class; fall back to the major class
                // (AUDIO_VIDEO covers car kits too) plus a name heuristic as a second signal.
                val majorIsAudioVideo = deviceClass.majorDeviceClass == BluetoothClass.Device.Major.AUDIO_VIDEO
                val looksLikeCarByName = try {
                    device.name?.let { name ->
                        CAR_NAME_HINTS.any { hint -> name.contains(hint, ignoreCase = true) }
                    } ?: false
                } catch (e: SecurityException) {
                    false
                }
                if (majorIsAudioVideo && looksLikeCarByName) Kind.CAR else Kind.OTHER
            }
        }
    }

    fun label(kind: Kind): String = when (kind) {
        Kind.CAR -> "🚗 Auto / manos libres"
        Kind.HEADSET -> "🎧 Audífonos"
        Kind.SPEAKER -> "🔊 Bocina"
        Kind.PHONE -> "📱 Teléfono"
        Kind.OTHER -> "🔵 Otro dispositivo"
    }

    private val CAR_NAME_HINTS = listOf(
        "car", "auto", "coche", "carro", "vehicle", "cid", "sync", "carplay", "android auto",
        "uconnect", "mmi", "idrive", "carkit", "hands-free", "handsfree", "audi", "bmw", "honda",
        "toyota", "nissan", "ford", "chevrolet", "mazda", "volkswagen", "kia", "hyundai"
    )
}
