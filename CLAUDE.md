# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Qué es

Gestión de una bodega de vino: inventario de materiales (corchos, cánulas, etiquetas, productos enológicos, materiales auxiliares), barricas, vinos y lotes, embotellado, ventas y tareas programadas sobre barricas. Backend Spring Boot (raíz) + SPA Angular (`frontend/`). Casi todas las entidades tienen `codigoBarras` y la entrada principal del frontend es un escáner.

## Comandos

Backend (Java 25, Spring Boot 4, Maven wrapper; ejecutar desde la raíz):

```bash
cp application-local.example.yml application-local.yml   # una vez; credenciales de desarrollo (en .gitignore)
./mvnw spring-boot:run                       # arranca en :8080 con H2 en memoria
./mvnw spring-boot:run -Dspring-boot.run.profiles=prod   # PostgreSQL; exige DB_PASSWORD (y DB_URL, DB_USERNAME opcionales)
./mvnw compile
./mvnw test                                  # todos los tests (incluye ModularityTests)
./mvnw test -Dtest=TareaServiceTest          # una clase
./mvnw test -Dtest=TareaIntegrationTest#programarYEjecutarVaciado   # un método
```

Frontend (Angular 19, desde `frontend/`):

```bash
npm install
npx ng serve      # :4200; proxy.conf.js reenvía /api al backend en :8080
BODEGA_API_URL=http://localhost:18080 npx ng serve   # backend en otro puerto
npx ng build
```

App híbrida (Capacitor 9, desde `frontend/`): el mismo Angular dentro de un proyecto nativo en `android/` (en git; sus `build/` y `assets/public` no).

```bash
npm run build:movil                      # ng build -c movil (dist/bodega-movil) + npx cap sync
cd android && ./gradlew assembleDebug    # APK en app/build/outputs/apk/debug; necesita JDK 21 y ANDROID_HOME
npx cap open android                     # abrir en Android Studio
npm run beta:android -- --api-url https://<dominio>/api [--aab]   # APK/AAB de release firmado en dist/beta
```

- La URL de la API es fija al compilar: `src/environments/api-movil.json` (por defecto `http://10.0.2.2:8080/api`, el Mac visto desde el emulador). `capacitor.config.ts` lee el mismo fichero y solo permite tráfico sin cifrar si la URL es `http://`. El CORS del backend admite los orígenes del WebView (`https://localhost` en Android, `capacitor://localhost` en iOS).
- Android 17 (`targetSdk 37`) exige el permiso de ejecución `ACCESS_LOCAL_NETWORK` (grupo "Dispositivos cercanos") para llegar a IPs de la red local; sin él las peticiones fallan con `net::ERR_LOCAL_NETWORK_PERMISSION_MISSING` (status 0). La app lo pide al arrancar: `provideAppInitializer` llama a `pedirRedLocalSiHaceFalta` (`shared/red-local.ts`), que solo en Android y si la URL de la API es local (`esRedLocal`) invoca el plugin propio `RedLocalPlugin.java` (registrado en `MainActivity`). Si se deniega, el login muestra "No se puede conectar con el servidor…" y cómo concederlo en Ajustes. Para pruebas: `adb shell pm grant|revoke com.molinero.bodega android.permission.ACCESS_LOCAL_NETWORK`.
- El escáner usa ML Kit (`@capacitor-mlkit/barcode-scanning`, `BarcodeScanner.scan()`) en la app y `html5-qrcode` en la web. En Android descarga el módulo de Google la primera vez.
- iOS no está generado: el plugin de ML Kit no admite SPM y hace falta Xcode y CocoaPods. Con ellos: `npx cap add ios --packagemanager CocoaPods` y añadir `NSCameraUsageDescription` a `ios/App/App/Info.plist`.

Producción: el frontend va dentro del jar. Primero `npm run build` en `frontend/` y después `./mvnw package` en la raíz: el `pom.xml` copia `frontend/dist/bodega-frontend/browser` a `static/` del classpath. Si no se ha construido el frontend, el jar sale solo con la API, sin avisar.

Despliegue con Docker (`Dockerfile` multi-etapa que hace los dos pasos, `compose.yaml` con PostgreSQL, Caddy para HTTPS y copias diarias de `pg_dump`), beta de Android firmada y CI de GitHub Actions (`.github/workflows/ci.yml`): ver `docs/despliegue.md`. Notas:

- Firma de release: `frontend/android/keystore.properties` (fuera de git) o variables `BODEGA_KEYSTORE_FILE`, `BODEGA_KEYSTORE_PASSWORD`, `BODEGA_KEY_ALIAS`, `BODEGA_KEY_PASSWORD`. Sin ellas `assembleRelease` genera un APK sin firmar. `versionCode` es el número de commits (`git rev-list --count HEAD`) o `BODEGA_VERSION_CODE`.
- El release usa R8 (`minifyEnabled`); al añadir un plugin nativo propio, comprueba la build de release en el emulador, no solo la de depuración (en release no hay DevTools en el WebView).
- `package-lock.json` debe apuntar a `registry.npmjs.org`: con el npm del Mac configurado contra el Nexus corporativo, `npm install` puede escribir URLs de ese registro, que no se alcanzan desde Docker ni desde GitHub. Revisa el diff del lockfile.
- Solo `/actuator/health` se expone por web (sin detalles, abierto); el resto de `/actuator/**` exige token.

```bash
npm test          # ng test con el builder Jest de Angular (experimental en Angular 19): sin navegador, jsdom
```

Los specs (`*.spec.ts`) usan `HttpTestingController` para la API y `RouterTestingHarness` cuando el componente lee query params. No hay linter configurado.

Consola H2 en `http://localhost:8080/h2-console` (JDBC `jdbc:h2:mem:bodega`, usuario `sa`); `SecurityConfig` solo la deja abierta si `spring.h2.console.enabled` es true (en `prod` no). Login de la API: `POST /api/auth/login` (devuelve token, usuario y rol); el resto de `/api/**` exige `Authorization: Bearer <jwt>`.

Credenciales: `application.yml` no lleva secretos. Se leen de `BODEGA_JWT_SECRET` (mínimo 32 caracteres), `BODEGA_ADMIN_USERNAME` (por defecto `admin`) y `BODEGA_ADMIN_PASSWORD`, o de `./application-local.yml` si existe en el directorio de arranque. `JwtProperties` es `@Validated`: sin secreto, o con uno corto, la aplicación no arranca. `BODEGA_ADMIN_*` solo se usan en el primer arranque, con la tabla `usuario` vacía, para crear el administrador inicial (`AdminInicial`, que falla si falta la contraseña); después los usuarios y contraseñas se gestionan desde la aplicación. Los tests usan valores ficticios de `src/test/resources/config/application.yml` (admin/admin).

## Arquitectura backend

**Spring Modulith**: cada subpaquete directo de `com.molinero.bodega` es un módulo de aplicación, y `ModularityTests` (`ApplicationModules.verify()`) falla si un módulo accede a paquetes internos de otro. Reglas que se derivan:

- La API pública de un módulo es solo su paquete raíz: interfaz `XxxService` y DTO `XxxRequest` / `XxxResponse` (records, con `XxxResponse.from(entity)`), más enums compartidos (`PosicionEtiqueta`, `TipoTarea`, `EstadoTarea`).
- Los subpaquetes `domain/` (entidades JPA), `application/` (`XxxServiceImpl`) e `infrastructure/web|persistence/` (controllers, repositorios) son internos. Un módulo nunca importa la entidad ni el repositorio de otro: llama a su `XxxService`.
- Las relaciones entre módulos son IDs sueltos (`Long barricaId`, `vinoId`, `tipoCorchoId`…), no asociaciones JPA.
- Clases transversales (`GlobalExceptionHandler`) viven en el paquete raíz.

Módulos de orquestación (no tienen entidad propia, componen otros servicios):

- `accion`: embotellado. `EmbotellarServiceImpl` descuenta litros de la barrica elegida (que debe contener el vino) y una unidad de corcho, cánula y cada etiqueta por botella, y crea la `Botella`, todo en una transacción. `calcularOpciones` lista las barricas del vino con litros y, para cada una, las botellas posibles por tamaño estándar.
- `operacion`: operaciones de bodega con historial propio (`operacion_bodega`, solo inserciones, destinos en `operacion_destino`; tipos TRASIEGO, RELLENO y MERMA). `rellenar` es un trasiego cuyos destinos deben tener ya el mismo vino (motivo `RELLENO`); `registrarMerma` solo descuenta (motivo `MERMA`). `tratar` gasta un producto enológico (`ProductoEnologicoService.decrementarCantidad`, motivo `TRATAMIENTO`) en una operación por recipiente: litros / 100 × dosis, con la dosis en la unidad base de `UnidadProducto` por hL. `coupage` mezcla varios orígenes (`operacion_origen`) en un vino nuevo o existente: llena los destinos, suma la composición del vino con `VinoService.sumarComposicion` (`vino_composicion`) y exige que salga lo mismo que entra. `trasegar` saca del origen (motivos `TRASIEGO` y `MERMA`, referencia "Operación #id"), lo vacía si queda a 0 y mete el vino en cada destino con `BarricaService.recibir` (vacío o mismo vino), todo en una transacción. Las tareas `TRASIEGO` lo llaman con `barricaDestinoId`. El historial no cuenta como uso al borrar.
- `analisis`: análisis por recipiente (`analisis`, valores en `analisis_valor` por `ParametroAnalisis`) con el vino que tenía al analizarlo, y rangos de referencia (`rango_analisis`, general o por tipo de vino, que sustituye al general). `fueraDeRango` se calcula al leer. Con `tareaId` completa la tarea `QUIMICOS_CONTROLES` (`TareaService.completarControl`); el planificador no ejecuta esas tareas, esperan al análisis.
- `trazabilidad`: `GET /api/trazabilidad/barrica|vino|botella/{id}` arma líneas de tiempo (`EventoTraza`) leyendo movimientos, operaciones, análisis, tareas LLENADO completadas y botellas, sin tablas propias. En la de un recipiente, los movimientos de trasiego, relleno, merma y coupage se omiten porque ya salen de su operación. La ficha de botella sigue la composición de los coupages (hasta 5 niveles) y corta en la fecha de embotellado. `Botella.barricaId` lo guarda el embotellado (editar la ficha sin él no lo borra) y no cuenta como uso del recipiente.
- `panel`: `GET /api/panel` reúne las alertas de la pantalla de inicio (barricas y materiales bajo umbral, productos caducados o por caducar, tareas en ERROR y pendientes de hoy, último análisis fuera de rango de cada recipiente) llamando a los `findBajoUmbral` de cada servicio y a `TareaService.buscar`.
- Recipientes: el módulo `barrica` guarda también depósitos y tinas (`TipoRecipiente`, columna `tipo_recipiente`; por defecto `BARRICA`). Tablas, rutas y clases siguen llamándose barrica; en la interfaz se dice "recipiente". El tipo de barrica del catálogo solo vale para `BARRICA` (409 en otro tipo) y una petición sin `tipoRecipiente` conserva el de la ficha.
- Crianza: `Vino.mesesCrianza` y, en barrica, `tostado`, `anioBarrica`, `usos` y ubicación (`zona`, `fila`, `altura`). `llenar` y `recibir` solo reinician `fechaLlenado` y suman un uso si el recipiente estaba vacío: completar uno con vino no reinicia la crianza. El panel lista en `crianzaCumplida` los recipientes cuyo vino ha cumplido sus meses desde `fechaLlenado`.
- Relación vino-barrica: `Barrica.vinoId` es el vino que contiene ahora la barrica (un vino puede estar en varias). Lo fija `llenar` (tarea LLENADO, que exige `vinoId`) y lo borran `vaciar` y `limpiar`; `Vino` no guarda barrica.
- `codigobarras`: registro común `codigo_barras(codigo único, tipo, entidad_id)` que impide repetir un código entre tablas. Cada servicio con `codigoBarras` llama a `CodigoBarrasService.reservar` al mapear la petición (normaliza: vacío pasa a `null`; 409 si otra entidad lo usa), a `registrar` tras guardar y a `liberar` al borrar. Escribir `codigoBarras` directamente con un repositorio deja el registro desfasado. Los códigos generados llevan el prefijo de su `TipoCodigo` y el id (`COR-000012`, `CodigoBarrasService.codigoGenerado`); `BOT-` no se admite escrito a mano. Para generar el de una ficha sin código, `asegurar` (sufijo `-2`… si alguien ya escribió ese código en otra ficha), al que llega cada módulo por su `AsignadorCodigo` (componente `CodigoXxx` en su `application/`, mismo patrón que `GestorStock`).
- `escaneo`: `GET /api/escaneo/{codigo}` resuelve el código en el registro (`TipoCodigo`) y carga la entidad con su `findById`; devuelve `EscaneoResponse(tipo, id, nombre, detalle)`. El valor de `tipo` (el `TipoCodigo` en minúsculas) lo usa el frontend para navegar.
- `uso`: borrado con control de uso sin ciclos entre módulos. `UsosService.comprobarSinUsos(Referenciable, id, nombre)` suma lo que cuentan los `UsoEntidad` (componentes internos de `barrica`, `botella`, `tarea` y `venta`) y lanza `IllegalStateException` (409) si algo usa la entidad. Los `delete` de vino, barrica, corcho, cánula, etiqueta, botella y lote lo llaman; al guardar un id nuevo de esas entidades en otro módulo, cuéntalo en el `UsoEntidad` de ese módulo.
- Productos enológicos: stock `BigDecimal` con `unidad` por ficha (`UnidadProducto`); `TipoStock.PRODUCTO_ENOLOGICO` admite decimales. En el frontend, `unidadElemento` y `UNIDADES_PRODUCTO` de `shared/stock.ts`.
- `movimiento`: historial de stock (`movimiento_stock`, solo inserciones). Cada servicio con stock (barrica, botella, corcho, cánula, etiqueta, producto enológico, material auxiliar) apunta un movimiento con `MovimientoService.registrar` al cambiar la cantidad, en su misma transacción: alta (ALTA), edición de la ficha (EDICION), `decrementarCantidad` / `incrementarCantidad` / `fijarCantidad` y, en barrica, `llenar` / `vaciar` / `limpiar`. Quien provoca el cambio pasa un `OrigenMovimiento(motivo, referencia, observaciones)`: embotellado, venta ("Venta #id"), tarea ("Tarea #id"). Cambiar la cantidad de otra forma (repositorio, `setCantidad` fuera de esos métodos) deja el historial descuadrado: la suma de movimientos de una ficha debe ser su cantidad. `POST /api/movimientos/entrada` y `/ajuste` llegan a cada módulo por `GestorStock` (componente `StockXxx` en su `application/`, mismo patrón que `UsoEntidad`); `MovimientoServiceImpl` los resuelve en diferido con `ObjectProvider` porque los servicios dependen a su vez de `MovimientoService`. La barrica no admite entradas (se llena con una tarea) y su ajuste exige que tenga vino. El usuario es el del `SecurityContext` o `sistema` (scheduler).
- `tarea`: `TareaProgramada` + `TareaScheduler` (`@Scheduled`, intervalo `bodega.scheduler.intervalo-ms`, por defecto 60 s; `@EnableScheduling` en `BodegaApplication`). `TareaServiceImpl.ejecutar` despacha por `TipoTarea` a `BarricaService` o `EmbotellarService`. Tareas recurrentes (`tarea_recurrente`, `TareaRecurrente`): la regla guarda la plantilla y la cadencia (`cadaN` + `UnidadRecurrencia`, `hasta`); cada pasada del planificador llama antes a `generarRecurrentes`, que crea la siguiente tarea (con `recurrenteId`) solo si la regla no tiene ninguna PENDIENTE o EN_PROCESO, cada regla en su transacción (si falla, la desactiva). Una regla activa cuenta como uso de su recipiente.
- `catalogo`: tablas de tipos (`TipoUva`, `TipoVino`, `TipoBarrica`…) heredando de `TipoBase`, enumeradas en `TipoCatalogo`, con un único CRUD genérico en `/api/catalogo/{catalogo}` (`tipos-uva`, `tipos-vino`…; `GET /api/catalogo` los lista). Para que borrar un tipo en uso dé 409 sin crear dependencias hacia catálogo, cada módulo que guarda un id de tipo implementa `UsoCatalogo` (componente interno en su `application/`) con un `countBy…` de su repositorio: al añadir un campo `tipoXxxId` hay que contarlo ahí, y comprobarlo al guardar con `CatalogoService.comprobarExiste` (404 si no existe; nulo vale).

Convenciones:

- Bloqueo optimista: las 7 entidades con stock tienen `@Version` y su `XxxResponse` devuelve `version`. `PUT` acepta la cabecera `If-Match: <version>` (`update(id, request, version)`; el `update(id, request)` sin versión sigue valiendo) y responde 409 con `VersionDesfasadaException` si la ficha cambió. Dos cambios concurrentes de stock dan `ObjectOptimisticLockingFailureException`, también 409. Los cambios de stock usan `saveAndFlush` para devolver ya la versión nueva.
- Los descuentos de stock (`decrementarCantidad`) lanzan `IllegalStateException` si no hay stock; `GlobalExceptionHandler` la traduce a 409. `EntityNotFoundException` → 404, errores de validación → 400 con `ProblemDetail` y propiedad `errores`.
- Listados paginados con `Pageable` y respuesta `Page<T>` de Spring. Los filtros opcionales (tareas, ventas) se montan con JPA Specifications; las fechas de filtro son `LocalDate` ISO con ambos extremos incluidos.
- Esquema: lo crean las migraciones de Flyway (`src/main/resources/db/migration`), en H2 y en Postgres, y Hibernate arranca con `ddl-auto: validate` en todos los perfiles. Cambiar una entidad exige un script nuevo `V<n>__descripcion.sql` (nunca editar uno ya aplicado); si no, fallan el arranque y los tests. Los scripts deben valer para H2 y PostgreSQL a la vez.
- Seguridad (`seguridad/`): JWT HMAC (jjwt), sesión stateless, CSRF desactivado. Usuarios en la tabla `usuario` (`UsuarioDetailsService`, BCrypt) con `Rol` ADMIN u OPERARIO; no se borran, se desactivan. El filtro JWT carga el usuario en cada petición: desactivarlo o cambiar su contraseña (`credencialesDesde`, comparado con el claim `emitidoMs`) invalida sus tokens al momento. Permisos en `SecurityConfig`: GET de `/api/**` para cualquiera con sesión; el operario además embotella, vende, da entradas y ajustes de stock y crea, ejecuta o cancela tareas; el resto de escrituras y `/api/usuarios` son de ADMIN (403 con `ProblemDetail`). Al añadir un endpoint que cambia datos, decide si es trabajo diario y, si lo es, añádelo a la lista del operario. `IntentosLogin` bloquea 15 minutos (429) tras 5 fallos seguidos de un usuario desde la misma IP (en memoria, una instancia).

## Arquitectura frontend

- Componentes standalone con template inline y signals; rutas con `loadComponent` en `app.routes.ts`, todas bajo `LayoutComponent` protegido por `authGuard`. La ruta por defecto es `/panel` (alertas y acceso al escáner).
- `shared/api.service.ts` es el único cliente HTTP: métodos genéricos `getPage/get/post/put/delete` sobre `environment.apiUrl` (`src/environments/environment.ts`), que es la ruta relativa `/api`: en desarrollo la resuelve el proxy de `ng serve` y en producción el frontend lo sirve el propio jar. `FrontendConfig` (paquete raíz) responde con `index.html` a las rutas del SPA (sin extensión y fuera de `/api`), y `SecurityConfig` deja libres los GET que no son de `/api/**` ni de `/h2-console/**`. `auth.service.ts` usa la misma base. El CORS del backend (solo `http://localhost:4200`) solo hace falta si se llama a la API desde otro origen.
- Menú (`layout/`): las secciones están en `GRUPOS_MENU` de `layout/menu.ts` (grupos Día a día, Bodega, Materiales, Control y Configuración; `soloAdmin` las oculta al operario). En escritorio (≥ 900 px) es una barra lateral; en móvil, barra superior con el título de la pantalla (`tituloDeRuta`) y barra inferior con Inicio, Tareas, Escanear, Ventas y "Más", que abre todas las secciones. Una pantalla nueva se añade a `GRUPOS_MENU` (el spec comprueba que cada entrada sea una ruta de `app.routes.ts`).
- PWA instalable: `public/manifest.webmanifest` e iconos en `public/icons/` (se copian a la raíz del build), y `@angular/service-worker` con `ngsw-config.json`. El worker solo se genera en la configuración `production` de `angular.json` (ni `development` ni `movil`) y `shared/pwa.ts` lo registra solo fuera de modo desarrollo y fuera de Capacitor; al haber versión nueva pregunta si recargar. Guarda la aplicación, nunca `/api` (sin `dataGroups`): el stock y la sesión se leen siempre del servidor. `navigationUrls` excluye `/api`, `/actuator` y `/h2-console` para que el worker no les responda con `index.html`. Necesita HTTPS (o `localhost`).
- `auth/`: el token JWT y el usuario (nombre y rol) se guardan en el cliente; `auth.interceptor.ts` añade el token y, ante un 401 con sesión abierta, cierra la sesión y lleva a `/login?caducada=1`. `AuthService.esAdmin()` y la directiva `*siAdmin` ocultan al operario lo que no puede hacer (comodidad: el backend lo impide con 403); `adminGuard` protege `/usuarios`. `/cuenta` cambia la propia contraseña.
- El escáner usa `html5-qrcode` (import dinámico), acepta `?codigo=` y redirige según `tipo` con el mapa `RUTA_POR_TIPO` de `shared/rutas.ts`; al añadir una entidad escaneable hay que añadir su valor a `TipoCodigo`, conectar su servicio al registro y tocar ese mapa, el `switch` de `ResolutorEntidades` (módulo `escaneo`), su `AsignadorCodigo` y `TIPOS_CODIGO` de `codigos/codigos.component.ts`.
- `/codigos` imprime pegatinas Code 128 (`jsbarcode`, import dinámico) en hojas A4 de pegatinas (`FORMATOS`): `POST /api/escaneo/etiquetas` asigna los códigos que falten y devuelve nombre y segunda línea. Cada listado con código enlaza con `/codigos?tipo=…` y acepta `&ids=1,2`. `styles.css` oculta el menú y lo marcado `.no-imprimir` al imprimir.
- Hay pantallas para las entidades de inventario, embotellar (que también programa tareas EMBOTELLADO), ventas, tareas, movimientos de stock (historial, entrada de mercancía y ajuste de inventario), catálogo y panel de inicio. En las fichas de inventario la cantidad solo se escribe al crear; al editar está deshabilitada y enlaza a movimientos. `shared/stock.ts` describe los tipos con stock (ruta de API, unidad, si admiten entrada) y los motivos.
- Enlaces entre pantallas por query params: `?editar=ID` abre la ficha (formulario) de cualquier listado vía `editarDesdeUrl` en su constructor; `/scanner?codigo=`, `/tareas?estado=` y `?nueva=1&barricaId=`, `/ventas?botellaId=&nueva=1`, `/embotellar?vinoId=`, `/movimientos?tipo=CORCHO&entidadId=&accion=entrada|ajuste`.
- Ventanas modales con `<dialog>` abierto con `showModal()` (`shared/modal.directive.ts`, `dialog[appModal]`): la ficha de un listado va en `<app-ficha-modal (cerrar)="…">` con un `<h3>` como título (nombre accesible) dentro de un `@if`; Esc y el gesto atrás la cierran, pulsar fuera no. Nada de `confirm()` ni `alert()`: `ConfirmacionService.pedir(mensaje, { aceptar, peligro })` devuelve `Promise<boolean>` y `avisar(mensaje)` muestra un aviso; los pinta `<app-confirmacion>` en `AppComponent`. En los specs se simula con `jest.spyOn(TestBed.inject(ConfirmacionService), 'pedir').mockResolvedValue(true)`.
- Formularios: `<form ngNativeValidate (ngSubmit)>` (valida el navegador: no envía y enfoca el primer campo inválido) con restricciones HTML (`required`, `min`, `step`, `maxlength`) iguales a las del `Request` del backend; `CampoValidadoDirective` (en los `imports` de cada componente con `ngModel`) pinta el error tras interactuar (`:user-invalid`). Cada `<label>` lleva `for` al `id` del campo (`<pantalla>-<name>`). Errores en `.alert-error` con `role="alert"`; avisos con `role="status"`.
- Los desplegables de tipos se leen con `CatalogoOpcionesService.opciones(ruta)` (caché compartida por catálogo), no con llamadas propias a `/api/catalogo`.
- `ApiService.put(path, body, version)` envía la versión en `If-Match`: los formularios guardan `editVersion` al abrir la ficha. `ApiService.getPage/get` aceptan un objeto de filtros (los vacíos no se envían) y `mensajeError(err)` extrae el `detail` y los `errores` del `ProblemDetail` del backend. Los listados lo muestran en las señales `errorForm` (dentro del modal, se limpia en `openForm`) y `errorListado` (fallos al borrar).

## Trabajo pendiente conocido

`docs/plan-integracion.md` recoge las inconsistencias detectadas y las pantallas que faltan, con prioridad. `docs/plan-funcional.md` es la etapa siguiente: operaciones de bodega (trasiego, coupage, tratamientos), análisis, impresión de códigos, tareas recurrentes y trazabilidad.

`TareaServiceImpl.ejecutar` no es `@Transactional` a propósito: reserva la tarea (UPDATE atómico PENDIENTE → EN_PROCESO), ejecuta la operación y marca COMPLETADA en una transacción, y si falla marca ERROR en otra (`TransactionOperations`). Al arrancar, `TareasInterrumpidas` pasa a ERROR las tareas que quedaron en EN_PROCESO (supone una sola instancia). No lo envuelvas en una transacción única: la excepción de un servicio `@Transactional` interno marca rollback-only y el ERROR se pierde. Los tests de integración `@Transactional` no detectan ese tipo de fallo; para flujos con error usa tests sin `@Transactional` de clase, como `TareaEjecucionFallidaIntegrationTest`.
