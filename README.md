# ¡Córtala Po!

Aplicación nativa Android en **Kotlin** y **Jetpack Compose (Material 3)** para el bloqueo local de llamadas no deseadas mediante `CallScreeningService`, **Room**, **Jetpack DataStore Preferences** y arquitectura limpia en capas (**MVVM + Clean Architecture ligera**). Funciona **100% en el dispositivo**, sin servidores externos ni recopilación de datos.

- **Nombre de la app:** `¡Córtala Po!`
- **Paquete / `applicationId`:** `cl.raphology.cortala`
- **Compatibilidad:** Android 10 (API 29) hasta Android 15 (API 35) y superiores
- **Versión:** `1.1.0` (`versionCode = 2`)
- **Autor:** `Raphology (@elRafaMarin)`

## Características principales

- **Filtrado nativo sin interrupciones (`CallScreeningService`):** intercepta llamadas entrantes antes de que suene el teléfono, rechaza el intento y oculta la notificación de llamada perdida manteniendo el registro en el historial.
- **Prioridad inteligente de reglas (`CallScreeningEvaluator`):**
  1. **Lista Blanca (Excepciones):** números permitidos explícitamente (tienen prioridad máxima sobre cualquier regla de bloqueo y también pueden agregarse en 1 toque desde el **Historial** con *"Permitir este número"*).
  2. **Lista Negra:** prefijos comerciales (ej. `809`, `600`, `44`, `+5644`), códigos de área (`2`, `32`) o números completos con importación masiva.
  3. **Filtro internacional:** bloqueo opcional de llamadas con prefijo extranjero distinto al país base configurado (fuera de contactos).
  4. **Números desconocidos y anti-urgencias:** bloqueo opcional de llamadas fuera de contactos y números privados/ocultos, con opción **"Dejar pasar si insiste (2ª llamada en 3 min)"**.
- **Normalización multi-país configurable:** soporta país base configurable en **Configuración** (por defecto Chile `+56` / `56`, junto con presets como `+54`, `+51`, `+57`, `+52`, `+34`, `+1`, etc.).
- **Respaldo local en JSON:** exporta e importa Lista Negra, Lista Blanca y preferencias sin depender de la nube mediante el selector de archivos del sistema (Android SAF).
- **Tablero interactivo y diagnóstico del dispositivo:** tarjetas KPI animadas en **Inicio** (*Bloqueadas hoy*, *Total histórico*, *Lista Negra*, *Lista Blanca*) que navegan directamente a su vista y filtro correspondiente, más ficha del equipo (marca, modelo, capa/SO, versión de Android/API, parche de seguridad y estado de batería).
- **Interfaz Material 3:** 4 pestañas principales (**Inicio**, **Reglas**, **Historial**, **Configuración**) + ventana dedicada para gestionar **Permisos y rol del sistema**.

## Arquitectura y Estructura del Proyecto

El proyecto separa la lógica de negocio pura de las implementaciones de plataforma, persistencia y presentación en `app/src/main/java/cl/raphology/cortala/`:

- **`domain/` (Capa de dominio pura, sin dependencias Android):**
  - `domain/model/`: modelos inmutables `BlockedRule`, `AllowedNumber`, `BlockedCallLog`, `ProtectionPreferences`, `CountryCallingOption`, `BackupPayload`, `RestoreBackupResult`, `DeviceInfo`, `ServiceRequirementsStatus`, `AddRuleResult` y `BulkImportResult`.
  - `domain/repository/`: contratos `CallBlockerRepository`, `DeviceInfoRepository` y `BackupSerializer`.
  - `domain/usecase/`: `ObserveDashboardMetricsUseCase`, `ManageRulesUseCase`, `ManageAllowedNumbersUseCase`, `ManageHistoryUseCase`, `GetDeviceInfoUseCase`, `EvaluateIncomingCallUseCase` y `BackupRestoreUseCase`.
  - `domain/PhoneNumberNormalizer.kt` y `domain/CallScreeningEvaluator.kt`.
- **`data/` (Capa de datos y persistencia local):**
  - `data/local/`: `AppDatabase` (`cortala_po.db`, Room v2 con `MIGRATION_1_2`), entidades `BlockedRuleEntity`, `AllowedNumberEntity` y `BlockedCallLogEntity`, y DAOs.
  - `data/preferences/`: `UserPreferencesRepository` (`cortala_po_preferences`) sobre Jetpack DataStore Preferences.
  - `data/backup/`: `JsonBackupSerializer.kt` (serializador/parser JSON puro en Kotlin).
  - `data/mapper/`: `CallBlockerMappers.kt`.
  - `data/repository/DefaultCallBlockerRepository.kt` y `data/device/AndroidDeviceInfoRepository.kt`.
- **`util/` (Utilidades de plataforma):**
  - `util/DeviceInfoProvider.kt`: recopila información del dispositivo, versión de Android/API, parche de seguridad, estado de batería en vivo y detección de capa del fabricante cuando está disponible.
  - `util/PermissionHelper.kt`: inspecciona `RoleManager.ROLE_CALL_SCREENING` y permisos en tiempo de ejecución, y expone accesos directos a los ajustes del sistema.
- **`service/` y `di/`:**
  - `service/CustomCallScreeningService.kt`: servicio registrado con `android.permission.BIND_SCREENING_SERVICE` e intent-filter `android.telecom.CallScreeningService`.
  - `di/AppContainer.kt`: contenedor de inyección de dependencias manual.
- **`ui/` (Interfaz Jetpack Compose Material 3):**
  - `ui/navigation/CortalaNavGraph.kt`: navegación inferior de 4 pestañas + ruta dedicada `"permissions"`.
  - `ui/screens/`: `home/`, `rules/` (Lista Negra + Lista Blanca), `history/` (filtro `Todos` / `Hoy` + botón permitir), `settings/` (País/Internacional, Respaldo JSON y Acerca de con enlace a GitHub), `permissions/`.
  - `ui/components/`: `DeviceInfoCard.kt` y `CortalaBrandMark.kt`.
  - `ui/theme/`: soporte de tema claro/oscuro y *Dynamic Color* en Android 12+.

## Identidad Visual y Recursos

- **Ícono adaptable y monocromático (*El Manotazo*):**
  - `app/src/main/res/drawable/ic_launcher_background.xml`: fondo sólido `#232931`.
  - `app/src/main/res/drawable-nodpi/ic_launcher_foreground.png`: capa principal de alta resolución (`432×432` px).
  - `app/src/main/res/drawable/ic_launcher_monochrome.xml`: variante monocromática para íconos temáticos (Android 13+).
  - `app/src/main/res/drawable-nodpi/ic_brand_cortala_po.png`: marca oficial usada en la interfaz.
- **Imagen de ficha del dispositivo:** `app/src/main/res/drawable-nodpi/bg_device_card_smartphone.png`.
- **Manifiesto y SDK (`app/build.gradle.kts` y `app/src/main/AndroidManifest.xml`):**
  - `minSdk = 29`, `compileSdk = 35`, `targetSdk = 35`.
  - Permisos declarados: `READ_CONTACTS`, `READ_PHONE_STATE`, `READ_CALL_LOG`.
  - Servicio protegido con `android.permission.BIND_SCREENING_SERVICE`.

## Pruebas Unitarias

Suite local de **33 pruebas unitarias (`@Test`) en 7 archivos** bajo `app/src/test/java/cl/raphology/cortala/`:

1. `domain/PhoneNumberNormalizerTest.kt` (**8** `@Test`)
2. `domain/CallScreeningEvaluatorTest.kt` (**9** `@Test`)
3. `domain/ManageRulesUseCaseTest.kt` (**4** `@Test`)
4. `util/DeviceInfoProviderTest.kt` (**8** `@Test`)
5. `data/backup/JsonBackupSerializerTest.kt` (**2** `@Test`)
6. `ui/screens/history/HistoryViewModelTest.kt` (**1** `@Test`)
7. `ui/screens/rules/RulesViewModelTest.kt` (**1** `@Test`)

## Compilación e Instalación

Requiere **JDK 17** y **Android SDK Platform 35**.

```powershell
# Ejecutar pruebas unitarias y compilar APK debug
.\gradlew.bat clean testDebugUnitTest assembleDebug --no-daemon
```

El APK compilado se genera en `app/build/outputs/apk/debug/app-debug.apk`. Para instalar por USB con `adb`:

```powershell
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

## Configuración recomendada tras instalar

1. **Rol del sistema y permisos:** abre **¡Córtala Po!**, entra a **Configuración → Permisos y rol del sistema** (o pulsa **Configurar permisos** en **Inicio**), asigna la app como **Identificador de llamadas y spam** (`ROLE_CALL_SCREENING`) y concede los permisos solicitados.
2. **Instalación manual por APK (Android 13–15+):** si el sistema bloquea el rol o permisos sensibles al instalar fuera de Play Store, ve a *Información de la app → menú ⋮ (esquina superior derecha) → Permitir ajustes restringidos*.
3. **Ahorro de batería según fabricante:** en equipos con gestión agresiva en segundo plano (Samsung, Xiaomi/HyperOS, OPPO/Realme, HONOR, etc.), configura la batería de la app en **Sin restricciones** y desactiva la opción de pausar actividad si no se usa.
