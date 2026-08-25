# Handoff: rastreo automático de viajes por Bluetooth

Este documento es contexto completo para continuar este trabajo en una sesión **local** de
Claude Code (con `adb` y el SDK de Android reales), después de haberlo desarrollado en una
sesión en la nube que no tiene acceso físico al teléfono del usuario ni acceso de red a
`dl.google.com` (necesario para descargar el Android Gradle Plugin). El código nunca se compiló
ni se probó en un dispositivo real — eso es exactamente lo que falta y lo que esta sesión local
debe hacer.

## Objetivo original del usuario

La app (AutoTrack, Kotlin + Jetpack Compose) debe iniciar el rastreo GPS de un viaje
**automáticamente** en cuanto el teléfono se conecta al Bluetooth del auto del usuario (un
Samsung Galaxy S25 Ultra), sin intervención manual. Antes funcionaba; dejó de funcionar.
El usuario pidió explícitamente que se aprovechara el hardware/SDK de Android en vez de una
solución "amateur", incluyendo detectar automáticamente el **tipo** de dispositivo Bluetooth
(auto/manos-libres vs. audífonos vs. bocina), no solo dejarlo en una lista manual plana.

## Causa raíz encontrada (commit `ee1a1d8`)

`BluetoothReceiver` solo iniciaba el servicio de rastreo si `PreferenceManager.getLinkedBluetoothDevice()`
devolvía un valor no nulo. La función para *guardar* ese valor (`saveLinkedBluetoothDevice`)
existía pero **nunca se llamaba desde ninguna pantalla** — no había UI para vincular el
Bluetooth del auto. Por eso el rastreo automático nunca podía dispararse, sin importar qué tan
bien estuviera el resto de la lógica.

## Estado del código (rama `claude/auto-trip-tracking-bluetooth-lf4x4s`, ya mergeada en esta rama)

### Commit `ee1a1d8` — arregla la causa raíz
- **`AndroidManifest.xml`**: agrega `BLUETOOTH`/`BLUETOOTH_ADMIN` (maxSdk 30), `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`,
  feature `android.hardware.bluetooth`; el receiver ahora también escucha `BluetoothAdapter.ACTION_STATE_CHANGED`.
- **`data/PreferenceManager.kt`**: `saveLinkedBluetoothDevice` ahora guarda dirección MAC + nombre
  (antes solo nombre). Nuevo: `getLinkedBluetoothAddress`, `saveBluetoothConnectionState`/`isBluetoothCurrentlyConnected`.
- **`data/BluetoothReceiver.kt`**: empareja por dirección MAC (no requiere permiso runtime, a
  diferencia de `getName()`) en vez de por nombre. Detiene el tracking si el Bluetooth se apaga
  del todo a mitad de viaje.
- **`data/AutoTrackService.kt`**: no reinicia distancia/tiempo si llega un segundo `ACL_CONNECTED`
  mientras ya está rastreando. **Bug real corregido**: la notificación de "viaje finalizado" nunca
  aparecía porque se publicaba en un canal de notificación (`drivesync_bt_channel`) que nunca se
  creaba — `NotificationManager` la descartaba en silencio, sin crash ni log.
- **`ui/screens/VehicleSelectorScreen.kt`**: nueva tarjeta de vinculación Bluetooth — permiso
  runtime `BLUETOOTH_CONNECT`, lista de dispositivos emparejados, guardado de la selección.
  Tarjeta de optimización de batería con acceso directo a ajustes del sistema.
- **`ui/screens/DashboardScreen.kt`**: el badge "BT" ya no es un placeholder fijo
  ("AUTOCONECTADO"); refleja estado real y navega a vincular si toca.
- **`ui/screens/MainScreen.kt`**: pasa el callback de navegación al Dashboard.

### Commit `0efa1f0` — clasificación por tipo de hardware + diagnóstico en la app
- **`data/BluetoothDeviceClassifier.kt`** (nuevo): lee la Class of Device
  (`BluetoothDevice.getBluetoothClass()`) que cada accesorio Bluetooth reporta al emparejarse —
  es la "credencial" de hardware que distingue un manos-libres de auto (`AUDIO_VIDEO_CAR_AUDIO`,
  `AUDIO_VIDEO_HANDSFREE`) de audífonos, bocina o teléfono. Fallback por heurística de nombre si
  el head unit no reporta bien su clase.
- **`data/PreferenceManager.kt`**: agrega `saveLastBluetoothEvent`/`getLastBluetoothEvent`
  (persiste cada evento ACL que el receiver ve, coincida o no con el vinculado) y
  `saveTrackingServiceActive`/`isTrackingServiceActive`.
- **`data/BluetoothReceiver.kt`**: registra en preferencias *todo* evento ACL_CONNECTED/DISCONNECTED
  que ve (para diagnóstico). Envuelve el arranque del foreground service en try/catch — si Android
  lo bloquea, la excepción se guarda en vez de morir en silencio (un `BroadcastReceiver` no tiene
  UI donde mostrar un error).
- **`data/AutoTrackService.kt`**: persiste bandera de "servicio activo ahora" para el panel de diagnóstico.
- **`ui/screens/VehicleSelectorScreen.kt`**: detección automática por tipo de hardware con
  vinculación en un tap si encuentra un dispositivo clasificado como auto; selector manual con
  badges de tipo, ordenado con los "auto" primero; **tarjeta de diagnóstico** que muestra en vivo:
  permiso Bluetooth concedido, batería sin optimizar, dispositivo vinculado, si el servicio de
  rastreo está activo ahora mismo, y el último evento Bluetooth detectado (acción/nombre/MAC/hora)
  con alerta si no coincide con el dispositivo vinculado.

Verificación manual hecha en la sesión en la nube (sin poder compilar): conteo de llaves/paréntesis
balanceado en cada archivo tocado, y revisión cruzada de que cada símbolo usado (constantes de
`BluetoothClass.Device`, imports entre paquetes) exista realmente en la API de Android. Se
encontraron y corrigieron así dos errores reales antes de este handoff: un import faltante
(`BluetoothDeviceClassifier` no estaba importado en `VehicleSelectorScreen.kt`) y una constante
mal escrita (`PHONE_SMARTPHONE` no existe; es `PHONE_SMART`). Aun así, **nada de esto se compiló
nunca** — la primera compilación real debe hacerse en esta sesión local.

## Qué hacer primero en esta sesión local

```bash
git fetch origin
git checkout local-handoff/bluetooth-auto-tracking   # o claude/auto-trip-tracking-bluetooth-lf4x4s, son iguales en código
./gradlew assembleDebug
```

Si falla la compilación, es la primera vez que este código se compila — trátalo como esperable,
no como regresión, y arréglalo directamente.

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb logcat -s BluetoothReceiver:D AutoTrackService:D
```

## Cómo probar en el auto real

1. Abre AutoTrack → pestaña "Vehículo" (`VehicleSelectorScreen`).
2. Concede el permiso de Bluetooth si lo pide.
3. Si aparece la sugerencia automática (🚗 "Detectado automáticamente por tipo de hardware"),
   vincúlala. Si no, usa "Elegir de la lista manualmente" y selecciona el Bluetooth del auto
   (los candidatos tipo auto aparecen primero, con badge verde).
4. Conecta el teléfono al Bluetooth del auto.
5. Revisa la tarjeta de **diagnóstico** en la misma pantalla (baja el scroll): debe mostrar el
   último evento Bluetooth detectado. Si la dirección no coincide con la vinculada, el usuario
   seleccionó el dispositivo equivocado de la lista (p. ej. eligió un Bluetooth que no es el que
   realmente establece el enlace ACL). Si dice `START_SERVICE_FAILED`, Android bloqueó el
   arranque del foreground service — copia ese mensaje, es información real del sistema.

## Causas más probables si sigue sin funcionar en el auto real

No se pudo descartar ninguna de estas sin un dispositivo físico:

1. **Permiso `BLUETOOTH_CONNECT` no concedido de verdad** — revisar en Ajustes → Apps → AutoTrack → Permisos.
2. **Gestión de batería agresiva de Samsung One UI** — la exención estándar de Doze
   (`PowerManager.isIgnoringBatteryOptimizations`, ya implementada con botón en la app) no cubre
   el "Poner apps inactivas a dormir" específico de Samsung. Revisar manualmente:
   Ajustes → Apps → AutoTrack → Batería → "Sin restricciones" / desactivar "Poner la app en reposo".
3. **App forzada a detenerse ("Stopped apps")** — si el usuario alguna vez forzó el cierre de la
   app desde Ajustes, Android no entrega ningún broadcast (ni siquiera los exentos como
   `ACL_CONNECTED`) hasta que el usuario la abra manualmente una vez.
4. **Dispositivo Bluetooth equivocado vinculado** — el panel de diagnóstico está diseñado
   específicamente para detectar esto (compara la MAC del último evento contra la vinculada).

## Restricciones del entorno donde se escribió este código (para que no se repitan intentos inútiles)

- Sin `adb`, sin SDK de Android, sin bus USB — contenedor cloud efímero, sin ruta física ni de
  red al teléfono del usuario.
- Proxy de red bloquea `dl.google.com` (política del entorno) → no se pudo descargar el Android
  Gradle Plugin → nunca se ejecutó `./gradlew` con éxito.
- Estas dos restricciones son de la sesión en la nube, no del código. Esta sesión local no
  debería tenerlas.
