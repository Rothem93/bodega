# Plan de implementación funcional — Bodega

Siguiente etapa tras cerrar `docs/plan-integracion.md`: lo que la aplicación no cubre del trabajo diario de la bodega. Cada tarea indica problema, cambio en backend y frontend, y criterio de aceptación, con las convenciones de `CLAUDE.md` (módulos Spring Modulith, ids sueltos entre módulos, movimientos de stock en la misma transacción, scripts Flyway válidos en H2 y PostgreSQL, permisos del operario).

Orden recomendado: **Fase 1 → 2 → 3 → 4 → 5**. Las fases 1 y 2 son el trabajo con el vino en la bodega y dan los datos que usa la trazabilidad (fase 5). La fase 6 queda pendiente de decidir.

Migraciones: la última es `V5__usuarios.sql`; cada tarea de abajo que cambie el esquema lleva el siguiente número libre.

---

## Fase 0 — Decisiones previas

Necesarias antes de la fase 1; condicionan el modelo de datos.

1. **Unidades de los productos enológicos.** Hoy `producto_enologico.cantidad` es `integer` y `TipoStock.PRODUCTO_ENOLOGICO` cuenta unidades enteras. Los tratamientos se dosifican en g/hL o ml/hL, así que hay que elegir:
   - **(recomendado)** stock en la unidad de dosificación con decimales: `cantidad numeric(12,3)` y un campo `unidad` (g, kg, ml, L, unidades) por ficha;
   - o seguir contando envases y guardar en la ficha el contenido de cada envase (más complejo de descontar).
2. **¿Solo barricas o también depósitos?** Si se trabaja con depósitos de acero o tinas, conviene que sean "recipientes" del mismo módulo que las barricas (un `tipoRecipiente`), no otra entidad. Afecta a los trasiegos y al coupage. Si solo hay barricas, no se toca.
3. **Ventas y facturación** (fase 6): si se llevan en otra herramienta, la fase 6 se reduce a exportar.

**Decidido (2026-12-17):**

1. Productos enológicos con **decimales y unidad** por ficha: se hace al principio de 1.4.
2. **También hay depósitos o tinas**: tarea nueva 1.0, antes de los trasiegos.
3. Ventas y facturación **sin decidir**: la fase 6 queda para el final; solo 6.4 (exportar) se puede hacer antes, porque vale en cualquier caso.

---

## Fase 1 — Operaciones de bodega

Módulo nuevo `operacion` (de orquestación, como `accion`): compone `BarricaService`, `VinoService`, `ProductoEnologicoService` y `MovimientoService`, y guarda cada operación en la tabla `operacion_bodega` (solo inserciones):

```
operacion_bodega(id, tipo, fecha, usuario, barrica_origen_id, barrica_destino_id, vino_id,
                 litros, merma_litros, producto_enologico_id, cantidad_producto, dosis, observaciones, tarea_id)
```

Es el historial de lo que le pasa a cada barrica y a cada vino, y la base de la trazabilidad (5.1). `tipo`: `TRASIEGO`, `RELLENO`, `MERMA`, `COUPAGE`, `TRATAMIENTO`.

### 1.0 Recipientes: barricas, depósitos y tinas

- **Problema**: el vino también está en depósitos de acero y tinas, que la aplicación no conoce. Los trasiegos y el coupage van y vienen entre unos y otros.
- **Cambio (backend)**:
  - En el módulo `barrica`, no en uno nuevo: columna `tipo_recipiente` (`BARRICA`, `DEPOSITO`, `TINA`; por defecto `BARRICA`) en la tabla `barrica`, con migración. Todo lo que ya hace una barrica (llenar, vaciar, limpiar, stock, umbral, código, tareas, embotellado) vale igual para un depósito.
  - Enum `TipoRecipiente` en el paquete raíz del módulo; `BarricaRequest/Response` con `tipoRecipiente`; filtro `?tipoRecipiente=` en el listado.
  - Sin renombrar tablas, rutas (`/api/barricas`) ni clases: el cambio de nombre costaría mucho y no aporta nada al usuario. En los textos nuevos se dice "recipiente".
  - `TipoBarrica` del catálogo (roble francés, americano…) solo tiene sentido en barricas: `null` en depósitos y tinas.
- **Cambio (frontend)**: el listado de barricas pasa a "Recipientes" en el menú, con filtro por tipo y columna de tipo; el formulario oculta el tipo de barrica si no es barrica. Las pegatinas usan el prefijo `BAR-` para todos (el código no cambia por tipo).
- **Aceptación**: alta de un depósito de 5.000 L; se llena, se trasiega a barricas (1.1) y se embotella desde él como desde una barrica; el listado filtra por tipo.
- **Hecho (2026-12-17)**: `TipoRecipiente` y migración `V6__tipo_recipiente.sql`; filtro `GET /api/barricas?tipoRecipiente=`; editar sin tipo (la app móvil anterior) conserva el de la ficha; 409 si un depósito o tina lleva tipo de barrica. Pantalla "Recipientes" con filtro y columna, y "recipiente" en panel, embotellado y tareas. El trasiego entre recipientes queda para 1.1.

En el resto de la fase 1, "barrica" quiere decir cualquier recipiente.

### 1.1 Trasiego entre barricas

- **Problema**: solo existen `llenar` y `vaciar` por separado. Al vaciar se pierde adónde fue el vino y no hay forma de pasarlo de una barrica a otra.
- **Cambio (backend)**:
  - `POST /api/operaciones/trasiego` con `{ barricaOrigenId, destinos: [{ barricaId, litros }], mermaLitros, observaciones }`.
  - En una transacción: comprueba que litros + merma ≤ cantidad del origen; descuenta del origen (`decrementarCantidad`, motivo `TRASIEGO`); llena cada destino con el mismo vino (`llenar`, que ya rechaza un vino distinto); apunta la merma (motivo `MERMA`). Si el origen queda a 0, `vaciar`.
  - `MotivoMovimiento`: `TRASIEGO`, `MERMA`. Referencia del movimiento: "Operación #id".
  - `TipoTarea.TRASIEGO`, con su validación en `TareaRequestValidator` y su caso en `TareaServiceImpl.ejecutar`, para programarlo.
  - Permiso de operario (trabajo diario) en `SecurityConfig`.
- **Cambio (frontend)**: pantalla `/operaciones` (grupo "Día a día" en `GRUPOS_MENU`) con el formulario de trasiego: origen, destinos con litros y la capacidad libre a la vista. En el escáner, una barrica añade la acción "Trasegar".
- **Aceptación**: trasiego de 225 L de A a B y C con 3 L de merma. A queda a 0 y sin vino; B y C con el vino de A; la suma de movimientos de cada barrica es su cantidad; un destino con otro vino da 409 y no cambia nada.
- **Hecho (2026-12-17)**: módulo `operacion` (`operacion_bodega` + `operacion_destino`, migración V7), `POST /api/operaciones/trasiego` y `GET /api/operaciones?barricaId=`; `BarricaService.recibir` mete vino en un recipiente vacío o con el mismo vino. `TipoTarea.TRASIEGO` con `barricaDestinoId` (litros nulos = todo). La V7 sustituye la columna `tipo` de `tarea_programada` para cambiar su check sin nombre; probada en PostgreSQL 17. Pantalla "Trasiegos" (Día a día) con varios destinos, merma e historial, y "Trasegar" en el escáner. El historial de operaciones no impide borrar un recipiente (como los movimientos).

### 1.2 Relleno y mermas por evaporación

- **Problema**: el relleno periódico (rellenar las barricas que pierden por evaporación) y la merma solo pueden apuntarse como ajuste genérico.
- **Cambio**:
  - `POST /api/operaciones/relleno`: trasiego pequeño desde una barrica "de relleno" del mismo vino a varias barricas (motivo `RELLENO`).
  - `POST /api/operaciones/merma` con `{ barricaId, litros, observaciones }` (motivo `MERMA`).
  - Frontend: relleno rápido desde el escáner (escanear barrica → litros añadidos) para recorrer la nave.
- **Aceptación**: el historial de una barrica distingue llenado, trasiego, relleno y merma; el informe de movimientos se puede filtrar por `MERMA`.
- **Hecho (2026-12-17)**: `TipoOperacion` RELLENO y MERMA y motivo de movimiento `RELLENO`; `POST /api/operaciones/relleno` (cada destino debe tener ya el vino del origen; si no, 409 "usa un trasiego") y `/merma` (409 si se pierde más de lo que hay; a 0 quita el vino). Trasiego y relleno comparten `mover` en `OperacionServiceImpl`. Sin migración: `operacion_bodega.tipo` es texto. La pantalla pasa a "Operaciones" con modos Trasiego, Relleno (botón "Completar hasta arriba") y Merma; el escáner de un recipiente ofrece Trasegar, Rellenar (`?accion=relleno&destino=`) y Merma (`?accion=merma&origen=`).

### 1.3 Coupage (mezcla de vinos)

- **Problema**: no se puede formar un vino a partir de varios. Un vino solo sale de un llenado.
- **Cambio (backend)**:
  - Tabla `vino_composicion(vino_id, vino_origen_id, litros)` en el módulo `vino`: de qué vinos se compone un vino de coupage.
  - `POST /api/operaciones/coupage` con `{ vinoDestino: { id } o { nombre, tipoVinoId… }, origenes: [{ barricaId, litros }], destinos: [{ barricaId, litros }] }`. Crea el vino si es nuevo, descuenta de cada origen, llena los destinos y guarda la composición. Comprueba que la suma de orígenes = suma de destinos + merma.
  - El coste del vino de coupage es la media ponderada de los costes de origen (encaja con el escandallo, 6.3).
- **Cambio (frontend)**: asistente de coupage con porcentajes calculados en vivo.
- **Aceptación**: coupage de 60 % vino A + 40 % vino B en una barrica vacía; el vino nuevo muestra su composición; el destino ocupado por otro vino da 409.
- **Hecho (2026-12-17)**: `POST /api/operaciones/coupage` con `{ vino: { id } | { nombre, tipoVinoId… }, origenes, destinos, observaciones }`; exige al menos dos vinos distintos y que salga lo mismo que entra (la merma va aparte, con una operación MERMA: así cada litro perdido queda en el recipiente donde se pierde). Migración V8: `operacion_origen` y `vino_composicion` (en `Vino`, mapa vino de origen → litros; un coupage a un vino existente suma). Vino nuevo con coste medio ponderado; uno existente conserva el suyo. Motivo de movimiento `COUPAGE`. Un vino que forma parte de un coupage no se puede borrar. `GET /api/vinos/{id}/composicion`; la ficha del vino la muestra con porcentajes. Modo "Coupage" en Operaciones con la mezcla en vivo.

### 1.4 Tratamientos con productos enológicos

- **Problema**: los productos tienen stock y caducidad, pero solo bajan con ajustes manuales; no queda qué se añadió a cada barrica.
- **Cambio (backend)**:
  - Según la decisión 0.1: migración con `producto_enologico.cantidad` y `umbral_warning` a `numeric(12,3)` y columna `unidad`; `ProductoEnologicoRequest/Response` con `BigDecimal`; `TipoStock.PRODUCTO_ENOLOGICO` deja de ser de unidades enteras.
  - `POST /api/operaciones/tratamiento` con `{ barricaIds, productoEnologicoId, dosis (por hL), observaciones }`. Calcula la cantidad por barrica (litros / 100 × dosis), descuenta el total del producto (motivo `TRATAMIENTO`, 409 si no hay stock o está caducado) y apunta una operación por barrica.
  - `UsoEntidad` de `operacion` que cuente productos y barricas usados, para que su borrado dé 409.
- **Cambio (frontend)**: formulario de tratamiento (multiselección de barricas, dosis y total calculado); en `shared/stock.ts` el producto enológico pasa a decimales con su unidad.
- **Aceptación**: tratar 3 barricas de 225 L con 5 g/hL descuenta 33,75 g; un producto caducado da 409; la ficha de la barrica lista el tratamiento.
- **Hecho (2026-12-17)**: migración V9 (`cantidad` y `umbral_warning` a `numeric(12,3)` con `SET DATA TYPE`, válido en H2 y PostgreSQL; columna `unidad`, por defecto `UNIDAD`; y columnas del tratamiento en `operacion_bodega`). `UnidadProducto` (ud, g, kg, ml, l): la dosis va en la unidad base por hL (g/hL para g y kg, ml/hL para ml y l) y se pasa a la unidad del producto. `POST /api/operaciones/tratamiento` (devuelve una operación por recipiente, cada una con su movimiento `TRATAMIENTO`); caduca hoy = aún vale. Un producto usado en tratamientos no se borra (`UsoEntidadOperacion`); los recipientes sí, como con los movimientos. Frontend: unidad en la ficha y el listado de productos, movimientos y panel con la unidad de cada producto, modo "Tratamiento" en Operaciones (casillas, dosis y total en vivo) y "Últimas operaciones" en la ficha del recipiente. Migraciones V8 y V9 probadas en PostgreSQL 17.

---

## Fase 2 — Análisis

### 2.1 Registro de análisis

- **Problema**: la tarea `QUIMICOS_CONTROLES` solo escribe en el log (`TareaServiceImpl.ejecutarQuimicos`); no se guarda ningún resultado.
- **Cambio (backend)**: módulo nuevo `analisis`:
  - Entidad `Analisis(id, barricaId, vinoId, fecha, origen INTERNO|LABORATORIO, laboratorio, tareaId, observaciones)` con los parámetros como columnas nullable: pH, acidez total (g/L tartárico), acidez volátil (g/L acético), SO₂ libre y total (mg/L), grado (% vol), densidad, temperatura, azúcares reductores, ácido málico.
  - `vinoId` se copia del vino que tiene la barrica al analizar (la barrica cambia de vino con el tiempo).
  - CRUD en `/api/analisis`, listado paginado con filtros `barricaId`, `vinoId`, `desde`, `hasta` (Specification). Alta por el operario.
  - Con `tareaId`: la tarea `QUIMICOS_CONTROLES` pendiente pasa a `COMPLETADA` (método nuevo en `TareaService`). El planificador deja de completar estas tareas por su cuenta: se quedan pendientes, y vencidas en el panel, hasta que se registra el resultado.
- **Cambio (frontend)**: pantalla `/analisis` con alta y listado; en la ficha de barrica y de vino, histórico con gráfica de cada parámetro; en tareas, "Registrar resultado" en las de controles.
- **Aceptación**: registrar un análisis desde una tarea la completa; el histórico de una barrica muestra la evolución de la acidez volátil.
- **Hecho (2026-12-17)**: migración V10 (`analisis`, valores en `analisis_valor` como mapa parámetro → valor en lugar de una columna por parámetro, y `rango_analisis`). `AnalisisService` con filtros, alta del operario (`POST /api/analisis`), edición y borrado del administrador. Con `tareaId` completa la tarea por `TareaService.completarControl` (409 si no es de controles, no está pendiente o es de otro recipiente) y el planificador ya no ejecuta las de controles. Frontend: pantalla `/analisis` (menú Bodega) con filtro por recipiente, evolución de cada parámetro (gráfica SVG con la banda del rango) y alta; "Registrar resultado" en las tareas de controles, "Análisis" en el escáner y enlace desde la ficha del recipiente.

### 2.2 Rangos y alertas

- **Cambio**:
  - Tabla `rango_analisis(tipo_vino_id nullable, parametro, minimo, maximo)`, editable por el administrador (rango general si `tipo_vino_id` es nulo).
  - `PanelResponse.analisisFueraDeRango`: último análisis de cada barrica con algún parámetro fuera de rango.
  - En el formulario, el valor fuera de rango se marca al escribirlo.
- **Aceptación**: una acidez volátil de 0,9 g/L con máximo 0,8 aparece en el panel; corregirla con un análisis nuevo la quita.
- **Hecho (2026-12-17)**: rangos generales de partida en V10 (pH 3,1–3,9; acidez volátil ≤ 0,8; SO₂ libre 15–45; SO₂ total ≤ 150), editables por el administrador en `/analisis`. El fuera de rango se calcula al leer, con los rangos vigentes; el panel solo avisa si el recipiente sigue teniendo el vino analizado. Un tipo de vino con rangos propios no se borra del catálogo (`UsoCatalogoAnalisis`). Migración V10 probada en PostgreSQL 17.

---

## Fase 3 — Etiquetas con código

### 3.1 Impresión de códigos de barras y QR

- **Problema**: la app gira alrededor del escáner, pero no imprime códigos; los `BOT-000123` generados no se pueden pegar en nada.
- **Cambio**:
  - Frontend: página `/etiquetas-codigo` que recibe una selección (desde los listados: "Imprimir códigos") y genera una hoja A4 de pegatinas con el código (Code 128 o QR) y el nombre, con `@media print` y tamaños de etiqueta configurables. El código se pinta en SVG en el navegador (librería pequeña con import dinámico, como `html5-qrcode`).
  - Botón "Generar código" en las fichas sin código: el backend lo asigna con un prefijo por tipo (`BAR-`, `LOT-`…) igual que `CodigoBarrasService.codigoBotella`.
- **Aceptación**: imprimir los códigos de 10 barricas en una hoja; cada pegatina, escaneada con el móvil, abre su ficha.
- **Hecho (2026-12-17)**: pantalla `/codigos` (menú Control y "Imprimir códigos" en los 9 listados con código) con hojas A4 de 24, 40 o 14 pegatinas y copias por ficha; Code 128 con `jsbarcode`. `POST /api/escaneo/etiquetas` (también el operario) asigna `PREFIJO-000id` a las fichas sin código, sin botón aparte en la ficha. Pendiente: QR (no hace falta para el escáner) y comprobar la impresión en papel con una hoja de pegatinas real.

---

## Fase 4 — Planificación

### 4.1 Tareas recurrentes

- **Problema**: rellenos, controles y limpiezas son periódicos y cada tarea se crea a mano.
- **Cambio (backend)**:
  - Tabla `tarea_recurrente(id, plantilla de TareaRequest, cada_n, unidad DIAS|SEMANAS|MESES, desde, hasta, activa)`.
  - El `TareaScheduler` genera la siguiente `TareaProgramada` de cada regla cuando la anterior se completa o vence (como mucho una pendiente por regla, para no llenar la cola). `tarea_programada.recurrente_id` enlaza las generadas.
- **Cambio (frontend)**: "Repetir" en el formulario de tarea; listado de reglas con activar y desactivar.
- **Aceptación**: una regla semanal de controles genera la tarea de la semana siguiente al registrar el análisis de esta.
- **Hecho (2026-12-18)**: tabla `tarea_recurrente` (migración V11) con la plantilla, `cada_n`, `unidad` y `hasta`; `tarea_programada.recurrente_id`. `POST /api/tareas/recurrentes` crea la regla y su primera tarea; `GET /api/tareas/recurrentes`, `/{id}/activar` y `/desactivar` (el operario también). Cada pasada del planificador genera la siguiente de las reglas sin tareas pendientes ni en proceso, en la primera fecha de su cadencia que no haya pasado (una hecha con retraso no adelanta las siguientes); pasada `hasta`, la regla se para. Cada regla va en su propia transacción y, si falla (recipiente borrado…), se desactiva. Una regla activa impide borrar su recipiente. "Repetir" en el formulario de tarea y tabla "Tareas que se repiten" con Parar y Reanudar.

### 4.2 Calendario

- Vista mensual y semanal en `/tareas` (alternativa al listado) con las tareas por día y color por estado. Solo frontend, sobre `GET /api/tareas?desde=&hasta=`.
- **Hecho (2026-12-18)**: selector Lista / Mes / Semana, semanas de lunes a domingo, navegación anterior, Hoy y siguiente, color por estado con leyenda, ↻ en las tareas de una regla. En el móvil la semana se ve en una columna.

### 4.3 Crianza

- `Vino.mesesCrianza` (objetivo) y aviso en el panel cuando las barricas del vino lo alcanzan (desde `fechaLlenado`).
- `Barrica`: roble, tostado, año de la barrica y número de usos (cada llenado tras un vaciado suma uno), y ubicación en la nave (zona, fila, altura) para encontrarla.
- **Hecho (2026-12-18)**: `vino.meses_crianza` y sección "Crianza cumplida" en el panel (recipientes con vino y `fechaLlenado` + meses ≤ hoy, con enlaces a Embotellar y Trasegar). En barrica: `tostado` (`Tostado`), `anio_barrica`, `usos`, `zona`, `fila` y `altura`, con columna Ubicación. El roble ya es el tipo de barrica del catálogo. `llenar` solo reinicia `fechaLlenado` y suma un uso si el recipiente estaba vacío (completar no reinicia la crianza); `recibir` igual.

---

## Fase 5 — Trazabilidad

### 5.1 Historial de barrica y de vino

- `GET /api/trazabilidad/barrica/{id}` y `/vino/{id}`: línea de tiempo con llenados, trasiegos, rellenos, mermas, tratamientos, análisis y embotellados (de `operacion_bodega`, `analisis` y `movimiento_stock`). Módulo de orquestación `trazabilidad`, como `panel`.
- Frontend: pestaña "Historial" en la ficha de barrica y de vino.
- **Hecho (2026-12-18)**: módulo `trazabilidad` (sin tablas) con `GET /api/trazabilidad/barrica/{id}`, `/vino/{id}`, `/vino/{id}/composicion` y `/botella/{id}`. Junta los movimientos del recipiente (alta, llenado, vaciado, limpieza, ajustes, embotellado; los de trasiegos, rellenos, mermas y coupages salen de su operación para no repetirlos), las operaciones, los análisis (marcados si salen fuera de rango), los llenados por tarea y los embotellados del vino. Los análisis solo tienen fecha y cuentan desde el principio del día. En vez de pestaña en la ficha, pantalla "Trazabilidad" (Control) con línea de tiempo y filtro por tipo, enlazada desde la ficha del recipiente y del vino, el listado de botellas y el escáner.

### 5.2 Ficha de trazabilidad de una botella

- Escanear una botella muestra: lote y viñedo, vino y su composición (coupage), barricas por las que pasó, tratamientos y análisis, fecha de embotellado. Para reclamaciones o una retirada de lote.
- Requiere guardar en `Botella` la barrica de la que salió (hoy el embotellado la recibe pero no la guarda) y la operación de embotellado.
- **Aceptación**: desde una botella se llega a todos los tratamientos aplicados a su vino.
- **Hecho (2026-12-18)**: `botella.barrica_id` (migración V12), que guarda el embotellado; las botellas anteriores y las dadas de alta a mano quedan sin recipiente. La ficha de la botella reúne vino, lote, recipiente, composición (%), recipientes por los que pasó y la historia del vino y, en un coupage, la de los vinos que lo forman (hasta 5 niveles), hasta la fecha de embotellado. El recipiente de una botella no impide borrarlo (como el historial de operaciones). Pendiente: el camino inverso (qué botellas llevan un vino que entró en un coupage) para una retirada de lote.

---

## Fase 6 — Comercial y costes (a decidir, ver 0.3)

- **6.1 Clientes**: ficha de cliente (particular, restaurante, distribuidor) y venta con cliente y varias líneas.
- **6.2 Documentos**: albarán o factura en PDF, IVA y devoluciones.
- **6.3 Proveedores y escandallo**: ficha de proveedor y coste unitario en cada entrada de mercancía; coste por botella (vino + corcho + cánula + etiquetas) y margen de cada venta; stock valorado.
- **6.4 Exportación**: CSV o Excel de existencias, movimientos y ventas; si la bodega tiene que presentar declaraciones de existencias y producción, exportación en el formato oficial (confirmar antes qué obligaciones hay).
  - **Hecho (2026-12-18)**: módulo `exportacion` con `GET /api/exportar/existencias`, `/movimientos` (filtros tipo, entidadId, motivo, desde, hasta) y `/ventas` (desde, hasta, con fila de total). CSV para Excel en español: `;`, coma decimal, fechas dd/MM/yyyy, UTF-8 con BOM, CRLF; los textos que empiezan por `= + - @` llevan un apóstrofo delante para que Excel no los ejecute como fórmulas. Pantalla "Exportar datos" (Control) y botón "Exportar CSV" en Movimientos y Ventas con sus filtros. Las descargas van con el token (`ApiService.descargar`). Pendiente: el formato oficial de las declaraciones de existencias y producción, si la bodega está obligada (confirmar antes), y guardar el fichero en la app de Android (el WebView no descarga ficheros; haría falta un plugin de ficheros o compartir).

---

## Resumen de prioridades

| Fase | Contenido | Valor | Esfuerzo |
|---|---|---|---|
| 0 | Decisiones de modelo | **Hecha** (0.3 sin decidir) | — |
| 1 | Recipientes, trasiego, relleno, merma, coupage, tratamientos | **Hecha** | — |
| 2 | Análisis con rangos y alertas | **Hecha** | — |
| 3 | Impresión de códigos | **Hecha** | — |
| 4 | Recurrencia, calendario, crianza | **Hecha** | — |
| 5 | Trazabilidad | **Hecha** | — |
| 6 | Clientes, facturas, costes (6.4 exportar: **hecha**) | Según 0.3 | Alto |

Fases 1 a 5 y 6.4 hechas. Queda el resto de la fase 6 (clientes, documentos, escandallo), según se decida 0.3.
