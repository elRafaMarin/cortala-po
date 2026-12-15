# ¡Córtala Po!

Aplicación nativa Android en **Kotlin** y **Jetpack Compose (Material 3)** para el bloqueo local de llamadas no deseadas mediante `CallScreeningService`, **Room**, **Jetpack DataStore Preferences** y arquitectura limpia en capas (**MVVM + Clean Architecture ligera**). Funciona **100% en el dispositivo**, sin servidores externos ni recopilación de datos.

- **Nombre de la app:** `¡Córtala Po!`
- **Paquete / `applicationId`:** `cl.raphology.cortala`
- **Compatibilidad:** Android 10 (API 29) hasta Android 15 (API 35) y superiores
- **Versión:** `1.0.0` (`versionCode = 1`)
- **Autor:** `Raphology (@elRafaMarin)`

## Características principales

- **Filtrado nativo sin interrupciones (`CallScreeningService`):** intercepta llamadas entrantes antes de que suene el teléfono, rechaza el intento y oculta la notificación de llamada perdida manteniendo el registro en el historial.
- **Normalización para Chile (`+56` / `56`):** compara reglas de prefijos comerciales (ej. `809`, `600`, `44`, `+5644`), códigos de área (`2`, `32`) o números completos contra el número original y su formato local normalizado.
- **Bloqueo opcional de números desconocidos:** rechaza llamadas de números que no estén en la agenda (`ContactsContract.PhoneLookup`) y números privados/ocultos.
- **Importación masiva:** permite migrar listas de prefijos o números pegando texto separado por comas, punto y coma o saltos de línea.
- **Diagnóstico del dispositivo:** identifica automáticamente marca, modelo, capa/sistema operativo, versión de Android/API, parche de seguridad y estado de optimización de batería.
- **Interfaz Material 3:** 4 pestañas principales (**Inicio**, **Reglas**, **Historial**, **Configuración**) + ventana dedicada para gestionar **Permisos y rol del sistema**.

## Arquitectura y Estructura del Proyecto

El proyecto separa la lógica de negocio pura de las implementaciones de plataforma, persistencia y presentación en `app/src/main/java/cl/raphology/cortala/`:

- **`domain/` (Capa de dominio pura, sin dependencias Android):**
  - `domain/model/`: modelos inmutables `BlockedRule`, `BlockedCallLog`, `DeviceInfo`, `ServiceRequirementsStatus`, `AddRuleResult` y `BulkImportResult` (`RuleResults.kt`).
  - `domain/repository/`: contratos `CallBlockerRepository` y `DeviceInfoRepository`.
  - `domain/usecase/`: `ObserveDashboardMetricsUseCase`, `ManageRulesUseCase`, `ManageHistoryUseCase`, `GetDeviceInfoUseCase` y `EvaluateIncomingCallUseCase`.
  - `domain/PhoneNumberNormalizer.kt` y `domain/CallScreeningEvaluator.kt`.
- **`data/` (Capa de datos y persistencia local):**
  - `data/local/`: `AppDatabase` (`cortala_po.db`), entidades `BlockedRuleEntity` y `BlockedCallLogEntity`, y DAOs `BlockedRuleDao` y `BlockedCallLogDao`.
  - `data/preferences/`: `UserPreferencesRepository` (`cortala_po_preferences`) sobre Jetpack DataStore Preferences.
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
  - `ui/screens/`: `home/`, `rules/`, `history/`, `settings/`, `permissions/`.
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

Suite local de **26 pruebas unitarias (`@Test`) en 4 archivos** bajo `app/src/test/java/cl/raphology/cortala/`:

1. `domain/PhoneNumberNormalizerTest.kt` (**8** `@Test`)
2. `domain/CallScreeningEvaluatorTest.kt` (**6** `@Test`)
3. `domain/ManageRulesUseCaseTest.kt` (**4** `@Test`)
4. `util/DeviceInfoProviderTest.kt` (**8** `@Test`)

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
