# Plan de integración — Bodega

Plan para cerrar las funcionalidades que faltan y corregir las inconsistencias detectadas en la revisión del código (backend Spring Boot + frontend Angular). Cada tarea indica problema, evidencia, cambio propuesto y criterio de aceptación.

Orden recomendado: **Fase 0 → 1 → 2 → 3 → 4**. La Fase 1 corrige errores que hoy pueden dejar datos o tareas en estado incorrecto, por eso va antes que las pantallas nuevas.

---

## Fase 0 — Base del proyecto

### 0.1 Inicializar control de versiones — HECHO

> Resuelto: repositorio git en la rama `develop` con un primer commit de todo el proyecto. `.gitignore` excluye además `frontend/node_modules/`, `frontend/.angular/`, `frontend/dist/`, `.mm-harness-cache/`, `.claude/settings.local.json` y `.DS_Store`. Revisado antes del commit: ninguna carpeta generada ni credencial real (solo valores ficticios de tests y la plantilla `application-local.example.yml`). Sin remoto configurado.
- **Problema**: el directorio no es un repositorio git.
- **Cambio**: `git init`, revisar `.gitignore` (excluir `target/`, `frontend/node_modules/`, `frontend/.angular/`, `.mm-harness-cache/`), primer commit en `develop`.
- **Aceptación**: `git status` limpio tras el primer commit; ninguna carpeta generada versionada.

### 0.2 Sacar credenciales de `application.yml` — HECHO

> Resuelto: secretos por variables de entorno (`BODEGA_JWT_SECRET`, `BODEGA_ADMIN_PASSWORD`, `DB_PASSWORD`; opcionales `BODEGA_ADMIN_USERNAME`, `BODEGA_JWT_EXPIRATION_MS`, `DB_URL`, `DB_USERNAME`) o `./application-local.yml` (en `.gitignore`, plantilla en `application-local.example.yml`). `JwtProperties` y `AdminProperties` validan que no falten ni estén vacíos y que el secreto JWT tenga 32 caracteres o más; se quitan los valores por defecto `admin` de `UserConfig`. Tests con valores ficticios en `src/test/resources/config/application.yml`. Cubierto por `SeguridadPropertiesTest` y comprobado arrancando el jar con y sin variables. El secreto y la contraseña anteriores estuvieron en claro en el fichero: no los reutilices.
- **Problema**: secreto JWT, usuario `admin/admin` y contraseña de Postgres en claro en `src/main/resources/application.yml`.
- **Cambio**: sustituir por variables de entorno (`${BODEGA_JWT_SECRET}`, `${BODEGA_ADMIN_PASSWORD}`, `${DB_PASSWORD}`), sin valor por defecto en el perfil `prod`. Mantener valores de desarrollo solo en un `application-local.yml` no versionado o en `.env.example`.
- **Aceptación**: arrancar con perfil `prod` sin las variables falla al iniciar; ningún secreto en ficheros versionados.

### 0.3 Migraciones de esquema — HECHO

> Resuelto:
> - Flyway 11 (`spring-boot-starter-flyway` + `flyway-database-postgresql`) con scripts en `src/main/resources/db/migration`.
> - `V1__esquema_inicial.sql`: las 21 tablas, generadas del DDL que Hibernate espera para PostgreSQL y válidas también en H2. Incluye litros `NUMERIC(12,3)`, `barrica.vino_id` (sin `vino.barrica_id`), el registro `codigo_barras` y la tabla `event_publication` de Spring Modulith. Añade índices en `barrica(vino_id)` y `tarea_programada(estado, fecha_programada)`.
> - `V2__catalogo_inicial.sql`: tipos base de uva, vino, barrica, corcho, cánula, etiqueta, producto enológico y material auxiliar, sin ids explícitos para no desajustar las secuencias. Son una propuesta editable desde la API.
> - `ddl-auto: validate` también en local: H2 se crea con las mismas migraciones y cualquier desvío entre entidades y scripts hace fallar el arranque y los tests.
> - Comprobado: los 132 tests en H2 con Flyway, y el perfil `prod` contra un Postgres 17 vacío en Colima (migra, valida, arranca, y la API funciona de punta a punta).
>
> No hacía falta rellenar `codigo_barras` con datos previos: no había ninguna base de datos con esquema que migrar.
- **Problema**: el perfil `prod` usa `ddl-auto: validate` y no hay Flyway/Liquibase, así que nadie crea el esquema en Postgres.
- **Cambio**: añadir Flyway, script `V1__esquema_inicial.sql` con todas las tablas actuales, y `V2__catalogo_inicial.sql` con tipos base (uvas, vinos, barricas, corchos…). En local mantener H2 pero también con Flyway (`ddl-auto: validate`) para detectar desvíos pronto.
- **Aceptación**: `prod` arranca contra un Postgres vacío; `ModularityTests` y tests de integración siguen en verde.

### 0.4 URL del backend configurable en el frontend — HECHO

> Resuelto: `api.service.ts` y `auth.service.ts` (que también fijaba la URL) usan `environment.apiUrl`, la ruta relativa `/api`. `ng serve` la reenvía al backend con `proxy.conf.js` (por defecto `http://localhost:8080`; otro puerto con `BODEGA_API_URL`). El build de producción no contiene `localhost:8080`; los únicos `localhost` que quedan son de la librería `html5-qrcode`, que comprueba si la cámara va en contexto seguro. Comprobado en el navegador: login, listados, desplegables del catálogo y alta de un vino pasan por `localhost:4200/api` sin errores en consola.
>
> Decidido y resuelto: el frontend va dentro del jar. El `pom.xml` copia el build de Angular a `static/`; `FrontendConfig` reenvía a `index.html` las rutas del SPA (un `/api/...` inexistente da 404 y un `.js` que falta también), y `SecurityConfig` deja libres esos GET. Cubierto por `FrontendIntegrationTest`; comprobado con el jar: enlace directo a `/tareas?estado=PENDIENTE`, login y API en el mismo puerto, sin errores en consola. Pendiente: el build de Maven no lanza el de Angular (no hay `frontend-maven-plugin`), hay que ejecutar `npm run build` antes de `./mvnw package`.
- **Problema**: `frontend/src/app/shared/api.service.ts:5` fija `http://localhost:8080/api`.
- **Cambio**: usar `environment.ts` / `environment.prod.ts` o un proxy de `ng serve` (`proxy.conf.json`) con ruta relativa `/api`.
- **Aceptación**: el build de producción no contiene `localhost`.

---

## Fase 1 — Inconsistencias de backend (bugs)

### 1.1 Ejecución de tareas: el estado ERROR nunca se guarda — HECHO

> Resuelto: `ejecutar` en tres transacciones (`TransactionOperations`), reserva atómica con `TareaProgramadaRepository.cambiarEstado`, `try/catch` por tarea en `TareaScheduler`, `errorDetalle` recortado a 255. Cubierto por `TareaEjecucionFallidaIntegrationTest`, `TareaSchedulerTest` y nuevos casos en `TareaServiceTest`. Las tareas que se quedan en `EN_PROCESO` porque la aplicación se cayó a mitad pasan a `ERROR` al arrancar (`TareasInterrumpidas`, con `ApplicationReadyEvent`); como la operación y el COMPLETADA van en la misma transacción, no se aplicó ningún cambio y el motivo pide reprogramarla. Supone una sola instancia de la aplicación.
- **Problema**: `TareaServiceImpl.ejecutar` (`tarea/application/TareaServiceImpl.java:85`) es `@Transactional` y captura la excepción en la línea 104. Pero los servicios llamados (`BarricaServiceImpl.decrementarCantidad`, `llenar`, `CorchoServiceImpl.decrementarCantidad`…) también son `@Transactional`: al lanzar la excepción marcan la transacción compartida como *rollback-only*. Al intentar hacer commit se lanza `UnexpectedRollbackException` y se deshace todo, también el cambio a `ERROR`. La tarea vuelve a `PENDIENTE` y el scheduler la reintenta cada minuto para siempre.
- **Agravante**: `TareaScheduler` (`tarea/application/TareaScheduler.java:22`) no captura excepciones en el bucle, así que una tarea fallida bloquea las siguientes de esa pasada.
- **Por qué no lo detectan los tests**: `TareaIntegrationTest` es `@Transactional` y solo prueba caminos felices.
- **Cambio**:
  1. Separar la parte de negocio en una transacción propia: el registro del estado (`EN_PROCESO`, `COMPLETADA`, `ERROR`) en un método con `REQUIRES_NEW` (o un bean auxiliar `TareaEstadoService`), y la operación de negocio en otra transacción que pueda deshacerse entera.
  2. En `TareaScheduler`, envolver cada `ejecutar` en `try/catch` y registrar con `log.error("...{}", id, e)`.
  3. Evitar ejecuciones dobles: cambio de estado `PENDIENTE → EN_PROCESO` con bloqueo optimista (`@Version`) o `UPDATE ... WHERE estado = 'PENDIENTE'`.
- **Aceptación**: test de integración **sin** `@Transactional` en clase que programa un EMBOTELLADO con stock insuficiente y comprueba: tarea en `ERROR` con `errorDetalle`, stock intacto, siguiente tarea de la cola ejecutada.

### 1.2 Validación de tareas según su tipo — HECHO

> Resuelto: `@TareaRequestValida` (validador `TareaRequestValidator`) exige `barricaId` en VACIADO, LLENADO, LIMPIADO y QUIMICOS_CONTROLES, y todos los datos del embotellado en EMBOTELLADO, con cantidad entera de botellas; cada campo que falta sale en `errores` con 400. Al crear se comprueba que la barrica existe (404 si no). Decisión: se admite `fechaProgramada` pasada, se ejecuta en la siguiente pasada. Cubierto por `TareaRequestValidacionTest`, `TareaCrearIntegrationTest` y `TareaServiceTest`. En EMBOTELLADO se comprueba además al crear que existen vino, corcho, cánula y etiquetas (404) y que cada etiqueta va en su posición (409), con `EmbotellarService.comprobarMateriales`; ni el stock ni que la barrica contenga ya el vino, que pueden cambiar antes de ejecutarse (`ValidacionesAlGuardarIntegrationTest`).
- **Problema**: `TareaRequest` solo exige `tipo` y `fechaProgramada`. Se puede programar un VACIADO sin `barricaId` o un EMBOTELLADO sin vino/corcho/etiquetas; el fallo aparece al ejecutar, no al crear.
- **Cambio**: validación por tipo al crear (validador de clase `@ValidTareaRequest` o comprobación en `crear`):
  - VACIADO, LLENADO, LIMPIADO, QUIMICOS_CONTROLES → `barricaId` obligatorio y existente.
  - EMBOTELLADO → `vinoId`, `corchoId`, `canulaId`, etiquetas, `tipoUvaId`, `tipoVinoId` y `cantidad > 0` obligatorios.
  - `fechaProgramada` no anterior a ahora (o permitirlo explícitamente como "ejecutar en la próxima pasada").
- **Aceptación**: `POST /api/tareas` incompleto devuelve 400 con la lista de campos.

### 1.3 Campo `cantidad` con doble significado en tareas — HECHO

> Resuelto: `cantidad` se sustituye en entidad, `TareaRequest` y `TareaResponse` por `litros` (LLENADO), `cantidadBotellas` (Integer, EMBOTELLADO) y `litrosPorBotella` (EMBOTELLADO, columna con escala 3). El validador rechaza cada magnitud en los tipos donde no se usa, en vez de ignorarla. Una tarea de embotellado sin botellas queda en ERROR en lugar de embotellar 0. Cambio de contrato de `/api/tareas` (sin consumidores todavía en el frontend). Cubierto por `TareaRequestValidacionTest`, `ValidacionCantidadesTest`, `TareaServiceTest` y `TareaIntegrationTest` (embotellado de 375 ml).
>
> Detectado y resuelto después: las columnas `BigDecimal` sin `scale` usan escala 2, y `Barrica.cantidad` redondeaba (99,625 L se guardaba como 99,63 L). Ahora las columnas de litros (`Barrica.capacidad`, `cantidad`, `umbralWarning` y `TareaProgramada.litros`) tienen `precision = 12, scale = 3`. Cubierto por `EmbotellarIntegrationTest` y `TareaIntegrationTest`, que releen de la base de datos. `V1__esquema_inicial.sql` (tarea 0.3) ya las crea como `NUMERIC(12,3)`.
- **Problema**: en `TareaProgramada.cantidad` (BigDecimal) significa litros para LLENADO y número de botellas para EMBOTELLADO (`intValue()` trunca decimales sin avisar).
- **Cambio**: separar en `litros` (BigDecimal) y `cantidadBotellas` (Integer), o documentar y validar que en EMBOTELLADO sea entero positivo. Añadir también `litrosPorBotella` para que la tarea de embotellado no quede fija en 0,75 L.
- **Aceptación**: una tarea EMBOTELLADO de botellas de 375 ml descuenta los litros correctos.

### 1.4 Validaciones de cantidad en ventas — HECHO

> Resuelto: `@Positive` en cantidad de venta, `litrosPorBotella` de embotellado, capacidad de barrica y `cantidad` de tarea; `@PositiveOrZero` en precio de venta, stocks, umbrales, graduación y coste de vino. Cubierto por `ValidacionCantidadesTest` y `VentaValidacionIntegrationTest`. La cantidad de una barrica ya no puede superar su capacidad al crearla o editarla (409). Los `decrementarCantidad` e `incrementarCantidad` rechazan cantidades no positivas con `IllegalArgumentException` (500: es un fallo de programación, las peticiones ya las validan).
- **Problema**: `VentaRequest.cantidad` (`venta/VentaRequest.java:9`) solo tiene `@NotNull`. Una venta con cantidad negativa pasa la comprobación de stock y **aumenta** las botellas. Lo mismo con `precioUnitario` negativo.
- **Cambio**: `@Positive` en `cantidad` y `@PositiveOrZero` en `precioUnitario`. Revisar el resto de `Request` con cantidades (corcho, cánula, etiqueta, barrica…) y aplicar lo mismo.
- **Aceptación**: tests de validación devuelven 400 para valores negativos.

### 1.5 Embotellado: datos derivados y trazabilidad — HECHO

> Resuelto:
> - `Vino` tiene `tipoUvaId`, `tipoVinoId` y `loteId`. El embotellado copia los tipos del vino a la botella; ya no se piden en `EmbotellarRequest` ni en las tareas de embotellado. Esto arregla además el frontend, que enviaba esos campos a `null` y recibía 400.
> - Se rechaza con 409 una etiqueta en la posición equivocada (o la misma en los dos huecos) y un vino sin barrica.
> - `BotellaService.create` genera `BOT-000123` si no llega código, y `update` sin código conserva el anterior.
> - Frontend: el formulario de vinos tiene desplegables de tipo de uva, tipo de vino y lote; el embotellado muestra el error del backend y el código de la botella.
> - Cubierto por `EmbotellarServiceTest`, `BotellaServiceTest` y `EmbotellarIntegrationTest`; comprobado con el jar y peticiones HTTP.
>
> Al guardar un vino se comprueba que existen el tipo de uva, el tipo de vino y el lote (404). Los `tipoXxxId` de barrica, corcho, cánula, etiqueta, producto enológico y material auxiliar también se comprueban al guardar (404), con `CatalogoService.comprobarExiste`. Borrar un lote que usa algún vino da 409 (`Referenciable.LOTE`, contado por `UsoEntidadVino`). El prefijo `BOT-` queda reservado para los códigos generados de las botellas: `CodigoBarrasService.reservar` rechaza (409) un código escrito a mano que empiece así, salvo el propio de la botella (`CodigoBarrasService.codigoBotella(id)`).
- **Problema**:
  - `tipoUvaId` y `tipoVinoId` vienen del cliente (`accion/application/EmbotellarServiceImpl.java:63,66`) en vez de salir del vino o del lote; pueden contradecir al vino.
  - La botella creada no tiene `codigoBarras`, así que no se puede escanear aunque el escáner la busca.
  - No se comprueba que la etiqueta delantera sea `DELANTERA` ni la trasera `TRASERA`.
  - `Vino` no se relaciona con `Lote`, así que no hay trazabilidad cosecha → barrica → botella.
- **Cambio**:
  1. Añadir `loteId` y `tipoVinoId` / `tipoUvaId` a `Vino` (o derivarlos del lote) y dejar de pedirlos en `EmbotellarRequest`.
  2. Generar `codigoBarras` al crear la botella (p. ej. `BOT-{vinoId}-{fecha}-{id}`) o aceptarlo en la petición.
  3. Validar la posición de cada etiqueta.
- **Aceptación**: embotellar con una etiqueta trasera en el hueco delantero devuelve 409; la botella creada se encuentra por `/api/escaneo/{codigo}`.

### 1.6 Llenado de barrica sin vino asociado — HECHO

> Resuelto con el modelo `Barrica.vinoId` (vino que contiene ahora la barrica; un vino puede estar en varias):
> - `Vino.barricaId` desaparece de la entidad, los DTO y el formulario de vinos.
> - `BarricaService.llenar(id, litros, vinoId)` fija el vino y rechaza con 409 llenar con un vino distinto si quedan litros del anterior; rellenar con el mismo se permite. `vaciar` y `limpiar` lo ponen a `null`. Crear o editar una barrica con un `vinoId` inexistente da 404.
> - Las tareas LLENADO exigen `vinoId`; las EMBOTELLADO exigen además `barricaId`; VACIADO, LIMPIADO y QUIMICOS_CONTROLES rechazan `vinoId`. Al crear la tarea se comprueba que existan la barrica y el vino (404).
> - `EmbotellarRequest` lleva `barricaId` y el embotellado rechaza con 409 una barrica que no contiene ese vino (por ejemplo, ya vaciada). `calcularOpciones` devuelve `barricas`: cada barrica del vino con litros y sus tamaños posibles (cambia el JSON de `/api/acciones/embotellar/opciones`).
> - Frontend: columna y desplegable de vino en barricas (y la edición ya no borra las fechas de llenado y vaciado); el embotellado pide la barrica, la elige sola si solo hay una, y ahora sí muestra el resultado (antes la recarga lo borraba).
> - Cubierto por `BarricaServiceTest`, `EmbotellarServiceTest`, `EmbotellarIntegrationTest` (aceptación: tras vaciar, la barrica deja de ofrecerse y no se puede embotellar de ella), `TareaIntegrationTest`, `TareaServiceTest` y `TareaRequestValidacionTest`; comprobado con el jar y peticiones HTTP.
>
> Resuelto el borrado con control de uso: el módulo `uso` publica `UsoEntidad`, que implementan `barrica`, `botella`, `tarea` y `venta` contando sus registros, y `UsosService.comprobarSinUsos` da 409 con el detalle ("está en uso (barricas: 1, tareas pendientes: 2)"). Se comprueban: vino (barricas, botellas, tareas pendientes), barrica, corcho y cánula (tareas pendientes), etiqueta (botellas, tareas pendientes) y botella (ventas). Cubierto por `BorradoConUsosIntegrationTest`. El esquema de la tarea 0.3 ya refleja el modelo (`barrica.vino_id`, sin `vino.barrica_id`).
- **Problema**: `llenar` solo cambia litros; no registra qué vino entra. La relación vive en `Vino.barricaId`, y una barrica vacía sigue apuntada por su vino anterior.
- **Cambio**: decidir el modelo (recomendado: `Barrica.vinoId` como vino actual, actualizado en LLENADO y puesto a `null` en VACIADO) y pedir `vinoId` en la tarea LLENADO.
- **Aceptación**: tras VACIADO, `calcularOpciones` del vino anterior no ofrece embotellar desde esa barrica.

### 1.7 Endpoint de escaneo — HECHO

> Resuelto con un módulo nuevo `codigobarras`: tabla `codigo_barras` con `codigo` único y `(tipo, entidad_id)` único.
> - Los nueve servicios con código (barrica, botella, corcho, cánula, etiqueta, lote, material auxiliar, producto enológico y vino) reservan el código al guardar, lo registran con el id y lo liberan al borrar. Un código que ya usa otra entidad, de cualquier tabla, da 409 con el tipo y el id que lo tienen.
> - Los códigos se normalizan: sin espacios a los lados y vacío como `null`. Antes dos entidades de la misma tabla con código `""` chocaban con la restricción única.
> - El escaneo hace una consulta al registro y después carga la entidad por id; ya no usa excepciones para saltar de tabla. Las respuestas no cambian, así que el frontend sigue igual.
> - `GlobalExceptionHandler` traduce `DataIntegrityViolationException` (dos peticiones simultáneas con el mismo código) a 409 sin exponer el mensaje de la base de datos.
> - Cubierto por `CodigoBarrasIntegrationTest`, `BotellaServiceTest` y `EmbotellarIntegrationTest`; comprobado con el jar y peticiones HTTP.
>
> Los formularios de inventario muestran ahora el error del backend (409 por código repetido, errores de validación campo a campo) dentro del modal, y el 409 al borrar algo en uso encima del listado (`corcho-list.component.spec.ts`). Los `findByCodigoBarras` de cada servicio ya no los usa el escaneo; se mantienen como API pública (`GET /api/<recurso>/codigo-barras/{codigo}`). El formulario de botellas elige vino y etiquetas en desplegables (las etiquetas filtradas por posición) en lugar de pedir el id.
- **Problema**: `EscaneoController` hace hasta 9 consultas seguidas y usa `EntityNotFoundException` para saltar a la siguiente.
- **Cambio**: métodos `Optional<...> buscarPorCodigoBarras` en cada servicio, o una tabla/índice único `codigo_barras(codigo, tipo, entidad_id)` que garantice que un código no se repite entre entidades (hoy la unicidad es solo por tabla).
- **Aceptación**: un código repetido en dos tablas se rechaza al guardar; el escaneo hace una consulta.

### 1.8 Consola H2 — HECHO

> Resuelto: `SecurityConfig` abre `/h2-console/**` (y relaja `X-Frame-Options` a `SAMEORIGIN`) solo si `spring.h2.console.enabled` es true. En `prod` está a false, así que `/h2-console` pide token como el resto (401) y `X-Frame-Options` vuelve a `DENY`. Se eligió la propiedad en vez de `@Profile("!prod")` para que la regla siga a la consola en cualquier perfil. La consola sigue aceptando solo conexiones desde la propia máquina (`web-allow-others` por defecto a false). Cubierto por `ConsolaH2SeguridadTest`; comprobado con el jar: 200 con la consola activada y 401 con ella desactivada (no se ha probado el perfil `prod` real porque necesita Postgres).
- **Problema**: `/h2-console/**` con `permitAll` (`seguridad/SecurityConfig.java:40`).
- **Cambio**: registrar esa regla solo con el perfil local (`@Profile("!prod")`) o exigir autenticación.
- **Aceptación**: con perfil `prod`, `/h2-console` devuelve 401/404.

---

## Fase 2 — API que falta en backend

### 2.1 Filtros y consultas para las nuevas pantallas — HECHO
- `GET /api/tareas?estado=&tipo=&desde=&hasta=` paginado (Specification; fechas ISO `yyyy-MM-dd`, ambos extremos incluidos; orden por defecto `fechaProgramada` descendente).
- `GET /api/ventas?desde=&hasta=&botellaId=` paginado (orden por defecto `fecha` descendente) y `GET /api/ventas/resumen?desde=&hasta=`: totales y líneas por mes (`yyyy-MM`) y vino. Se agrega en memoria leyendo botellas y vinos por lote (`findAllById`); una botella sin vino sale como "Sin vino".
- Catálogo con un único controlador: `GET /api/catalogo` lista los catálogos y `/api/catalogo/{catalogo}[/{id}]` hace el CRUD (`tipos-uva`, `tipos-vino`, …; ruta desconocida, 404). `TipoCatalogo` enumera las tablas.
- `DELETE` en catálogo con control de uso: cada módulo que guarda un id de tipo publica un `UsoCatalogo` (bean interno) que cuenta sus registros; si la suma no es cero, 409 con el detalle ("está en uso (barricas: 1, botellas: 2)"). Así catálogo no depende de los demás módulos.
- De paso: un parámetro con valor no convertible (`?estado=RARO`, fecha mal formada) da 400 con el nombre del parámetro, y `/error` queda abierto en `SecurityConfig` (antes esos errores acababan en 401).

### 2.2 Panel de alertas — HECHO
- Módulo de orquestación `panel` con `GET /api/panel` (`PanelResponse`):
  - `barricasBajoUmbral`.
  - `stockBajo`: corchos, cánulas, etiquetas, productos enológicos y materiales auxiliares en su umbral o por debajo, cada uno con `tipo` (el mismo valor que el escaneo) y ordenados por margen sobre el umbral. El umbral ya existía en todos los materiales: no hizo falta migración.
  - `productosCaducados` y `productosPorCaducar` (próximos `bodega.panel.dias-caducidad` días, 30 por defecto).
  - `tareasConError` (las `bodega.panel.max-tareas-error` más recientes, 20 por defecto) y `totalTareasConError`.
  - `tareasPendientesHoy`: pendientes hasta el final de hoy, incluidas las vencidas que el planificador no ha ejecutado.

---

## Fase 3 — Pantallas que faltan en el frontend

Todas como componentes standalone con signals, igual que las existentes, y enlazadas en `layout.component.ts` y `app.routes.ts`.

### 3.1 Ventas (`/ventas`) — HECHO
- Listado paginado con filtros de fecha y botella, y franja de resumen del periodo (unidades, importe y desglose por mes y vino de `GET /api/ventas/resumen`).
- Alta: solo botellas con stock, cantidad con el disponible a la vista y total calculado; el 409 de stock insuficiente y los 400 de validación se muestran en el formulario (`mensajeError` en `api.service.ts`, reutilizable en las demás pantallas).
- Borrado con confirmación que avisa de que el stock vuelve a la botella.
- Accesos rápidos: botones "Vender" y "Ventas" en el listado de botellas y "Vender" en el escáner cuando el código es de una botella (`/ventas?botellaId=N&nueva=1`).
- De paso: la barra de navegación ya no ensancha la página en pantallas medianas (los enlaces tienen scroll propio).

### 3.2 Tareas (`/tareas`) — HECHO
- Listado paginado con chips de estado, filtros de tipo y fechas, botón "Actualizar" (el planificador pasa cada minuto) y `errorDetalle` visible en la fila.
- Alta para VACIADO, LLENADO (vino y litros opcionales: vacío llena hasta la capacidad), LIMPIADO y QUIMICOS_CONTROLES. Para EMBOTELLADO el formulario remite al asistente, que es quien calcula botellas y materiales.
- "Ejecutar ahora" y "Cancelar" solo en `PENDIENTE`. Si la operación falla, la tarea vuelve en ERROR (no es un error HTTP) y se muestra su detalle; un 409 (ya no está pendiente) también se muestra.
- Asistente de embotellado: "Embotellar ahora" o "Programar" con fecha y hora, que crea la tarea EMBOTELLADO con lo elegido. Al ejecutarse se usa el stock de ese momento.

### 3.3 Catálogo (`/catalogo`) — HECHO
- Un componente genérico con una pestaña por catálogo (salen de `GET /api/catalogo`; la elegida va en `?tipo=`): listar, añadir, renombrar en línea y borrar. Si el tipo está en uso, se muestra el 409 del backend ("está en uso (barricas: 1)").
- `shared/catalogo-opciones.service.ts` carga cada catálogo una vez y lo comparte; la pantalla de catálogo lo refresca tras cada cambio, así los desplegables ven el cambio sin recargar.
- Los formularios de barricas, corchos, cánulas, etiquetas, productos enológicos y materiales auxiliares tienen ahora desplegable y columna de tipo (antes no se podía fijar); vinos usa el mismo servicio. Las botellas no, porque sus tipos los copia el embotellado.
- Los nombres de cada catálogo son únicos: el servicio los compara sin mayúsculas ni espacios a los lados (409 "ya existe") y `V3__catalogo_nombre_unico.sql` añade la restricción única por si dos altas llegan a la vez.

### 3.4 Panel de inicio (`/panel`) — HECHO
- Es la ruta por defecto (también tras el login). Arriba, acceso destacado al escáner y un campo de código manual que abre `/scanner?codigo=…` ya buscando.
- Alertas de `GET /api/panel` por secciones: tareas con error (con su detalle), pendientes hasta hoy (marcando las vencidas), barricas bajo umbral, materiales con poco stock (agotados en rojo, con enlace a su pantalla) y productos caducados o por caducar. Sin alertas, un mensaje de "todo en orden".
- Enlaces a `/tareas?estado=ERROR` y `?estado=PENDIENTE`, que abren la pantalla de tareas ya filtrada.
- `shared/rutas.ts` reúne la pantalla de cada tipo de entidad (la usan el escáner y el panel).

### 3.5 Escáner: ir a la ficha, no al listado — HECHO
- "Ver ficha" abre el listado con `?editar=ID`, que carga ese elemento y abre su formulario de edición (`shared/editar-desde-url.ts`, usado por los nueve listados). Se optó por el formulario en vez de rutas `/:id` nuevas para no duplicar pantallas. El panel enlaza igual los materiales y barricas de sus alertas.
- Acciones según lo escaneado: botella → "Vender" (`/ventas?botellaId=N&nueva=1`), barrica → "Programar tarea" (`/tareas?nueva=1&barricaId=N`), vino → "Embotellar" (`/embotellar?vinoId=N`, con el vino y, si solo hay una, la barrica ya elegidos).

---

## Fase 4 — Pruebas y calidad

- Tests de integración sin `@Transactional` de clase para los flujos con varias transacciones — HECHO: tareas (`TareaEjecucionFallidaIntegrationTest`, ya existía), embotellado que falla en el último descuento sin dejar nada descontado (`EmbotellarFallidoIntegrationTest`) y venta y borrado de venta por HTTP, incluido el 409 sin stock (`VentaFlujoIntegrationTest`).
- Tests de validación por HTTP — HECHO: `ValidacionPeticionesHttpTest` cubre `TareaRequest` y `EmbotellarRequest` (400 con un mensaje por campo en `errores`); `VentaRequest` ya lo cubría `VentaValidacionIntegrationTest`. Se usa `@SpringBootTest` con MockMvc en vez de `@WebMvcTest` para pasar por la seguridad real y el `GlobalExceptionHandler`.
- Test de `TareaScheduler` con una tarea que falla seguida de una correcta — ya cubierto: `TareaSchedulerTest` (unitario) y `TareaEjecucionFallidaIntegrationTest.planificador_tareaQueFalla_noBloqueaLasSiguientes` (integración).
- Frontend: `ng test` — HECHO, con el builder Jest de Angular (experimental en Angular 19; sin navegador, jsdom). Pruebas de `ApiService` y `mensajeError`, de `CatalogoOpcionesService` (caché, refresco, reintento) y del formulario dinámico de tareas (`RouterTestingHarness` y `HttpTestingController`).
- `ModularityTests` en verde con los módulos nuevos (`panel`).

---

## Resumen de prioridades

| Prioridad | Tareas | Motivo |
|---|---|---|
| Alta | 1.1, 1.4, 0.2 | Pueden dejar stock o tareas en estado incorrecto, o exponer secretos |
| Media | 0.1, 0.3, 1.2, 1.3, 1.5, 1.6, 1.8 | Necesarias para producción y coherencia de datos |
| Media | 3.1, 3.2, 3.3 | Funcionalidad con API ya hecha pero sin pantalla |
| Baja | 0.4, 1.7, 2.x, 3.4, 3.5, Fase 4 restante | Mejoras de rendimiento y uso |
