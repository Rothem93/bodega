# Plan de mejoras — Bodega

`plan-integracion.md` está completo. Esto recoge lo siguiente, por fases y con prioridad. Cada punto indica el porqué y el alcance aproximado (S: horas, M: un día o dos, L: varios días).

## Fase A — Beta instalable y despliegue (prioridad alta)

Sin esto la app solo funciona en el emulador. A1–A6 hechos: ver `docs/despliegue.md`. Falta elegir servidor y dominio, crear el keystore real y configurar los secretos de GitHub; A7 depende de eso.

| # | Mejora | Por qué | Tamaño |
|---|--------|---------|--------|
| A1 | HECHO. Firma de release (`signingConfig` leyendo `keystore.properties` fuera de git) y script `npm run beta:android` que compila, sincroniza y genera el APK/AAB firmado | Hoy solo hay APK de depuración | S |
| A2 | HECHO. `versionCode` derivado del número de commits o de la fecha | Si no sube, la beta nueva no se instala encima | S |
| A3 | HECHO. `Dockerfile` multi-etapa (Node construye el frontend, Maven el jar) y `docker-compose.yml` con PostgreSQL, probado con Colima | Desplegar el backend en un servidor con un comando | M |
| A4 | HECHO. HTTPS delante del backend (Caddy con certificado automático) | La app y la web sin tráfico en claro; quita `cleartext` de Capacitor | S |
| A5 | HECHO. CI en GitHub Actions: `mvnw test`, `npm test`, `ng build` y el APK como artefacto descargable en cada push a `develop` | Detectar roturas y tener siempre una beta a mano | M |
| A6 | HECHO. Spring Boot Actuator (`/actuator/health`) y copia de seguridad diaria de PostgreSQL | Saber si está vivo y no perder datos | S |
| A7 | Reparto de la beta con Firebase App Distribution o prueba interna de Google Play | Avisos de versión nueva a los probadores | S |

## Fase B — Fiabilidad de los datos (prioridad alta)

| # | Mejora | Por qué | Tamaño |
|---|--------|---------|--------|
| B1 | HECHO. Historial de movimientos de stock: cada entrada o salida queda registrada con motivo (embotellado, venta, ajuste, recepción), cantidad, fecha y origen | Hoy la cantidad se sobrescribe y no se puede saber por qué cambió | L |
| B2 | HECHO. Pantalla de "entrada de mercancía" y "ajuste de inventario" en lugar de editar la cantidad en la ficha | Que todo cambio de stock pase por B1 | M |
| B3 | HECHO. Bloqueo optimista (`@Version`) en las entidades con stock | Dos móviles, o el scheduler y una persona, editando a la vez pisan los cambios sin aviso | M |
| B4 | PENDIENTE (el historial de movimientos ya dice quién cambió el stock). Auditoría básica: creado y modificado (fecha y usuario) | Saber quién tocó qué; prepara la fase C | S |

## Fase C — Usuarios y seguridad (prioridad media)

| # | Mejora | Por qué | Tamaño |
|---|--------|---------|--------|
| C1 | HECHO. Usuarios en base de datos con contraseña BCrypt y roles (administrador, operario) | Hoy hay un único usuario en memoria; con varios trabajadores hace falta separar permisos | M |
| C2 | HECHO. Gestión de usuarios y cambio de contraseña en el frontend | Complemento de C1 | M |
| C3 | HECHO. Sesión caducada: el interceptor detecta el 401, borra el token y vuelve al login con aviso; valorar token de refresco | El JWT dura 24 h sin renovación | S |
| C4 | HECHO. Límite de intentos de login | Protección contra fuerza bruta si el backend se expone a internet | S |

## Fase D — Experiencia en el móvil (prioridad media)

| # | Mejora | Por qué | Tamaño |
|---|--------|---------|--------|
| D1 | Probar el escáner ML Kit en un móvil real (en el emulador no se descarga el módulo de Google) | Es la entrada principal de la app y nunca se ha probado escaneando de verdad | S |
| D2 | Modo inventario: escaneo continuo que suma o resta unidades sin salir de la cámara | Recuento rápido de corchos, etiquetas o botellas | M |
| D3 | Generar e imprimir etiquetas con código de barras o QR (PDF) para barricas, lotes y botellas | Hoy el código se escribe a mano o se reutiliza uno existente | M |
| D4 | Notificaciones locales de tareas del día y stock bajo | Que el panel avise sin abrir la app | M |
| D5 | Desplegables con búsqueda en lugar de cargar 500 elementos | Escala mal con catálogos grandes y es incómodo en pantalla pequeña | M |
| D6 | Modo sin conexión con cola de operaciones | Bodegas con mala cobertura; es complejo (conflictos con B3) | L |

## Fase E — Funciones de negocio (a decidir)

| # | Mejora | Por qué | Tamaño |
|---|--------|---------|--------|
| E1 | Informes: ventas por periodo y vino, stock valorado, consumo de materiales; exportar a CSV o Excel | Hoy solo hay listados | M |
| E2 | Trazabilidad completa: lote → barricas → botellas → ventas en una vista | Requisito habitual en el sector (registro sanitario, retiradas) | M |
| E3 | Mediciones de barrica (temperatura, grado, SO₂, acidez) con histórico y gráfica | Seguimiento enológico | M |
| E4 | Tareas recurrentes (trasiego cada N meses) y vista de calendario | Hoy cada tarea se programa a mano | M |
| E5 | Clientes y precios en las ventas | Base para facturación | M |

## Fase F — Calidad del código (continua)

| # | Mejora | Por qué | Tamaño |
|---|--------|---------|--------|
| F1 | Componente o clase base para los 9 listados CRUD casi idénticos | Cada cambio común (como los errores del backend) se repite 9 veces | M |
| F2 | ESLint (angular-eslint) y Prettier, ejecutados en CI | No hay linter | S |
| F3 | OpenAPI con springdoc y tipos del frontend generados | Los interfaces TypeScript se escriben a mano y pueden desfasarse | M |
| F4 | Pruebas extremo a extremo con Playwright del flujo principal (login, escanear, embotellar, vender) | Hoy esa verificación es manual | M |
| F5 | Generar iOS (requiere Xcode, CocoaPods y cuenta de Apple Developer) | Decidido en su día, pendiente de herramientas | M |

## Orden propuesto

1. A1, A2, A3, A4, A5 — beta instalable con backend accesible.
2. D1 — validar el escáner en un móvil real con esa beta.
3. B1, B2, B3 — antes de que haya datos reales que corregir.
4. C1, C3 — antes de dar acceso a más personas.
5. F1 y F2 — reducen el coste de todo lo que venga después.
6. Fase E y resto de D según lo que pidan los probadores.

## Decisiones pendientes

- Dónde se aloja el backend (servidor propio, VPS, nube) y con qué dominio: condiciona A3, A4 y A7.
- Si habrá varios usuarios y con qué permisos: condiciona C1.
- Qué funciones de la fase E aportan más al uso real de la bodega.
