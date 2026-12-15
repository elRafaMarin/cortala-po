# ¡Córtala Po! (Android 15 · Xiaomi HyperOS · Chile)

Aplicación nativa Android en **Kotlin** y **Jetpack Compose (Material 3)** para el bloqueo local de llamadas no deseadas mediante `CallScreeningService`, **Room**, **Jetpack DataStore Preferences** y arquitectura limpia en capas (**MVVM + Clean Architecture ligera**), sin servidores externos ni recopilación de datos.

- **Nombre de la app:** `¡Córtala Po!`
- **Paquete / `applicationId`:** `cl.raphology.cortala`
- **Versión:** `1.0.0` (`versionCode = 1`)
- **Autor:** `Raphology (@elRafaMarin)`

## Arquitectura y Estructura del Proyecto

La aplicación separa estrictamente la lógica de negocio pura de las implementaciones de plataforma, persistencia y UI dentro de `app/src/main/java/cl/raphology/cortala/`:

- **`domain/` (Capa de dominio pura, sin dependencias Android):**
  - `domain/model/`: modelos inmutables `BlockedRule`, `BlockedCallLog`, `DeviceInfo`, `ServiceRequirementsStatus`, `AddRuleResult` y `BulkImportResult` (`RuleResults.kt`).
  - `domain/repository/`: contratos `CallBlockerRepository` y `DeviceInfoRepository`.
  - `domain/usecase/`: casos de uso `ObserveDashboardMetricsUseCase`, `ManageRulesUseCase`, `ManageHistoryUseCase`, `GetDeviceInfoUseCase` y `EvaluateIncomingCallUseCase`.
  - `domain/PhoneNumberNormalizer.kt`: limpia espacios/guiones/paréntesis, normaliza números chilenos removiendo `+56` / `56` y valida importaciones masivas.
  - `domain/CallScreeningEvaluator.kt`: evalúa primero las reglas activas por prefijo/número (Regla 1) y luego los números desconocidos o privados/ocultos si el interruptor está activo (Regla 2).
- **`data/` (Capa de datos y persistencia local):**
  - `data/local/`: base de datos `AppDatabase` (`cortala_po.db`), entidades `BlockedRuleEntity` y `BlockedCallLogEntity`, y DAOs `BlockedRuleDao` y `BlockedCallLogDao`.
  - `data/preferences/`: `UserPreferencesRepository` (`cortala_po_preferences`) con Jetpack DataStore Preferences.
  - `data/mapper/`: `CallBlockerMappers.kt` para conversión bidireccional entre entidades Room y modelos de dominio.
  - `data/repository/DefaultCallBlockerRepository.kt`: implementación por defecto de `CallBlockerRepository` sobre Room y DataStore.
  - `data/device/AndroidDeviceInfoRepository.kt`: implementación de `DeviceInfoRepository` en `Dispatchers.IO`.
- **`util/` (Utilidades de plataforma):**
  - `util/DeviceInfoProvider.kt`: recopila marca/modelo, versión de Android/API, parche de seguridad, estado de batería en vivo, ABI/codename y detecta la capa OEM Xiaomi mediante `ro.mi.os.version.name` (`HyperOS`), con respaldo incremental y MIUI.
  - `util/PermissionHelper.kt`: inspecciona `RoleManager.ROLE_CALL_SCREENING` y permisos runtime, y construye *intents* de ajustes de la app, batería e Inicio Automático de Xiaomi/HyperOS.
- **`service/` (Servicio de interceptación):**
  - `service/CustomCallScreeningService.kt`: intercepta llamadas entrantes (`DIRECTION_INCOMING`), ejecuta `EvaluateIncomingCallUseCase`, responde mediante `CallResponse.Builder()` y registra el bloqueo en Room.
- **`di/` (Inyección de dependencias):**
  - `di/AppContainer.kt`: contenedor manual ligero que instancia repositorios, base de datos, preferencias y casos de uso.
- **`ui/` (Interfaz Material 3 y navegación):**
  - `ui/navigation/CortalaNavGraph.kt`: navegación inferior (`NavigationBar`) con **4 pestañas** principales (`Inicio`, `Reglas`, `Historial`, `Configuración`) más la **ventana dedicada de Permisos** (`PermissionsScreen.kt`, ruta `"permissions"`), en la cual se oculta la barra de navegación inferior.
  - `ui/screens/home/HomeScreen.kt`: estado operativo de protección, interruptor de bloqueo de números desconocidos, resumen rápido de métricas y la **Ficha del Dispositivo** (`DeviceInfoCard.kt`).
  - `ui/screens/rules/RulesScreen.kt`: gestión de reglas de prefijo/número y carga masiva.
  - `ui/screens/history/HistoryScreen.kt`: registro y limpieza del historial de llamadas bloqueadas.
  - `ui/screens/settings/SettingsScreen.kt`: acceso a la ventana de Permisos, tarjeta de **Optimización y sistema** y tarjeta **Acerca de** (`¡Córtala Po! · versión v1.0.0`, `Creado por Raphology (@elRafaMarin)`).
  - `ui/screens/permissions/PermissionsScreen.kt`: flujo guiado dedicado para `ROLE_CALL_SCREENING`, permisos (`READ_CONTACTS`, `READ_PHONE_STATE`, `READ_CALL_LOG`) y guía de ajustes restringidos en Android 15.
  - `ui/components/DeviceInfoCard.kt`: ficha visual del equipo sobre `res/drawable-nodpi/bg_device_card_smartphone.png` con *scrim* oscuro de alto contraste.
  - `ui/components/CortalaBrandMark.kt`: insignia oficial de **¡Córtala Po!** (`ic_brand_cortala_po.png`) reutilizada en **Inicio** y **Acerca de**.

## Identidad Visual, Recursos y Manifiesto

- **Ícono oficial (*El Manotazo*) adaptable y monocromático:**
  - `app/src/main/res/drawable/ic_launcher_background.xml`: fondo sólido `#232931`.
  - `app/src/main/res/drawable-nodpi/ic_launcher_foreground.png`: arte de alta resolución extraído de `imagenes/Iconografía.png` centrado en la zona segura de Adaptive Icon (`432×432` px).
  - `app/src/main/res/drawable/ic_launcher_monochrome.xml`: silueta plana blanca (auricular + mano en alto) para íconos temáticos de Android 13–15.
  - `app/src/main/res/drawable-nodpi/ic_brand_cortala_po.png`: ícono cuadrado limpio (`512×512` px) usado en la interfaz.
  - `app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml` y `ic_launcher_round.xml`: vinculan fondo, primer plano y monocromo.
- **Imagen de ficha técnica:** `app/src/main/res/drawable-nodpi/bg_device_card_smartphone.png`.
- **Manifiesto y SDK (`app/build.gradle.kts` y `app/src/main/AndroidManifest.xml`):**
  - `compileSdk = 35`, `targetSdk = 35`, `minSdk = 29`.
  - Declara `READ_CONTACTS`, `READ_PHONE_STATE`, `READ_CALL_LOG` y registra `CustomCallScreeningService` con `android.permission.BIND_SCREENING_SERVICE` y el intent-filter `android.telecom.CallScreeningService`.

## Pruebas Unitarias (QA)

Suite local de **26 pruebas unitarias (`@Test`) en 4 archivos** bajo `app/src/test/java/cl/raphology/cortala/`:

1. `domain/PhoneNumberNormalizerTest.kt` (**8** `@Test`)
2. `domain/CallScreeningEvaluatorTest.kt` (**6** `@Test`)
3. `domain/ManageRulesUseCaseTest.kt` (**4** `@Test`)
4. `util/DeviceInfoProviderTest.kt` (**8** `@Test`)

## Cómo compilar

```powershell
.\gradlew.bat clean testDebugUnitTest assembleDebug --no-daemon
```

El APK compilado queda en `app/build/outputs/apk/debug/app-debug.apk`.

## Configuración recomendada en Xiaomi HyperOS (Android 15)

1. **Ajustes restringidos (si instalas mediante APK):**
   `Ajustes > Aplicaciones > Administrar aplicaciones > ¡Córtala Po! > menú ⋮ (esquina superior derecha) > Permitir ajustes restringidos`.
2. **Rol del sistema y permisos:**
   En **Inicio** (botón **Configurar permisos**) o en **Configuración > Permisos y rol del sistema**, asigna el rol de filtro de llamadas y concede los permisos solicitados.
3. **Batería e Inicio Automático en HyperOS:**
   - **Ahorro de batería:** **Sin restricciones**.
   - **Inicio automático en segundo plano:** **Activado**.
   - Desactivar **Pausar actividad si no se usa**.
