# AGENTS.md — Autu Mandu

App Android (un solo módulo `:app`, paquete `org.juanro.autumandu`) para registro de gastos de vehículos: repostajes, viajes, neumáticos, recordatorios, informes, CSV y sincronización WebDAV.

## Comandos

- Usa el wrapper (`./gradlew`), no `gradle`. Toolchain: **JDK 21** obligatorio (`app/build.gradle` lo fija con `JavaLanguageVersion.of(21)`).
- Build release: `./gradlew :app:assembleRelease` (lo que ejecuta CI). Debug: `./gradlew :app:assembleDebug`.
- **No existen product flavors**: usa siempre `assembleRelease`.
- Tests unitarios: `./gradlew :app:testDebugUnitTest`.
- Un solo test: `./gradlew :app:testDebugUnitTest --tests "org.juanro.autumandu.viewmodel.TripViewModelTest"`.
- Lint no bloquea: `checkReleaseBuilds = false`, `abortOnError = false`.
- CI (`.github/workflows/android.yml`, push/PR a `master`): compila release estándar y F-Droid y los compara con `diffoscope`; el APK debe ser reproducible bit a bit. No añadas pasos no deterministas (por eso `jniLibs.useLegacyPackaging`, `vcsInfo.include=false`, `dependenciesInfo` desactivado).

## Arquitectura y convenciones

- Mayoritariamente **Java (Views/XML Fragments + Material 3)**; Kotlin solo en `gui/chart/kubit/` (gráficas Compose embebidas en Views vía `KubitChartBridge.kt`, usan `androidx.compose.material` M2, no M3).
- DI con **Hilt**: `AutuManduApplication` es `@HiltAndroidApp`; Activities/Fragments relevantes llevan `@AndroidEntryPoint` y los ViewModels `@HiltViewModel`. `di/DatabaseModule` expone los DAOs de Room. Si añades una entidad/DAO, regístralo también en `DatabaseModule`.
- ViewModels en `viewmodel/` exponen `LiveData` desde DAOs; `AutuManduApplication.getContext()` es un singleton estático usado ampliamente (no lo rompas en tests/backup).
- Ante cambios de preferencias de tema/idioma/color, la app recrea todas las Activities y aplica locale con `AppCompatDelegate.setApplicationLocales`.
- Room: `model/AutuManduDatabase.java`, `VERSION = 18`, instancia única con `resetInstance()` (usado por backup/restore). Para cambiar el esquema:
  1. Sube `VERSION`.
  2. Añade `app/src/main/assets/migrations/<nuevaVersion>.sql` (la migración se ejecuta por archivo de assets).
  3. Deja que Room exporte el JSON en `app/schemas/` (configurado con `room.schemaLocation`).
- Reglas ProGuard en `app/proguard-rules.pro` mantienen clases por reflexión (informes, preferencias, sync providers); actualízalas si añades clases accedidas reflexivamente.
- Tests unitarios: JUnit 4 + Mockito + `InstantTaskExecutorRule`; **sin Robolectric**: clases Android (Application, Room, DAOs) se mockean. `src/androidTest` es solo un smoke test.

## Versión, releases y traducciones

- `versionCode`/`versionName` viven en `app/build.gradle`; el nombre de salida del APK se fija como `Autu-Mandu_<versionName>.apk` (lo esperan CI y F-Droid). `metadata/org.juanro.autumandu.yml` registra cada build de F-Droid con su `commit`.
- Traducciones gestionadas desde Weblate: **no edites a mano** `res/values-*/strings.xml`; los textos base están en `res/values/strings.xml`.
- Para añadir un idioma seleccionable hay que tocar `values/arrays.xml` (`language_entries`), las cadenas de idioma y `res/xml/locales_config.xml`; las ayudas HTML viven en `assets/help/<locale>/` (fallback en `assets/help/`).
- Estilo: `.editorconfig` (UTF-8, LF, 4 espacios). Archivos nuevos llevan cabecera de licencia Apache 2.0. Los commits del repo se escriben en español; no hagas commit/push salvo petición explícita.
