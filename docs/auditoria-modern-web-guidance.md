# Auditoría del frontend con Modern Web Guidance

Fecha: 2026-12-17. Alcance: `frontend/src` (Angular 19, 40 ficheros sin specs). Fuente: skill `modern-web-guidance` (`.claude/skills/modern-web-guidance`, commit `f86bda7` de GoogleChrome/modern-web-guidance), con las 207 guías del catálogo.

## Método

1. `legacy-scan frontend/src`: 38 guías con reglas automáticas (≈ 20 % del catálogo), **0 hallazgos**.
2. Revisión manual del resto: cada guía del catálogo se ha clasificado en *hallazgo*, *ya cumple* o *no aplica* (lista completa al final), y las que aplican se han cruzado con el código.

Política de navegadores asumida: la de las guías (Baseline *widely available* sin fallback; lo demás, con el fallback que marca cada guía). Si la app solo se usa en Chrome/Android (WebView de Capacitor) conviene fijarlo en `CLAUDE.md` y se podrían quitar fallbacks.

## Hallazgos por prioridad

### Alta

**H1. Modales hechos con `div` en lugar de `<dialog>`** — guías `dialog`, `light-dismiss-a-dialog`, `platform-controls-dismiss-dialog`, `prevent-page-scroll-under-modal-dialog`, `animate-to-from-top-layer`.
- **Hecho** (2026-12-17): `shared/modal.directive.ts`, `shared/ficha-modal.component.ts` y `shared/confirmacion.service.ts` / `confirmacion.component.ts`.
- Las 13 fichas de listado usan `.modal-overlay` + `.modal-content` (`styles.css:139`): sin foco atrapado, sin Esc, sin gesto atrás de Android, el fondo sigue accesible con teclado y lector, y la página de debajo hace scroll.
- El cierre al pulsar fuera se hace con `(click)` en el overlay y `stopPropagation`, que además cierra al soltar un arrastre de selección de texto que empezó dentro.
- El botón `×` (`.modal-close`) no tiene nombre accesible.
- Propuesta: un `<dialog>` abierto con `showModal()` (por ejemplo un componente compartido `app-ficha-modal`), `aria-labelledby` al `<h3>`, `autofocus` en el primer campo, `closedby="any"` con su fallback (no está en Safari), `overscroll-behavior: contain` en `dialog` y `::backdrop`, y `aria-label="Cerrar"` en el `×`. Mientras haya cambios sin guardar, `closedby="closerequest"`.

**H2. `confirm()` y `alert()` nativos** — guía `dialog` (Rule 1).
- **Hecho** (2026-12-17): `shared/modal.directive.ts`, `shared/ficha-modal.component.ts` y `shared/confirmacion.service.ts` / `confirmacion.component.ts`.
- 14 `confirm('Eliminar?')` en 13 ficheros y un `alert()` en `shared/editar-desde-url.ts:23`. Bloquean el hilo, no se pueden estilar, el texto no dice qué se borra y en el WebView de Capacitor salen con el título de la app.
- Propuesta: un `<dialog>` de confirmación compartido ("¿Eliminar el corcho *X*?", botones *Eliminar* / *Cancelar*, foco inicial en *Cancelar*), y el aviso de `editarDesdeUrl` en `errorListado`.

**H3. Etiquetas no asociadas a sus campos** — guías `forms`, `accessibility`, `autofill-sign-in-form`, `ime-safe-enter-submit`.
- **Hecho (2026-12-17)**: `for`/`id` en las 99 etiquetas.
- 99 `<label>` en 17 ficheros sin `for` ni campo dentro: el lector de pantalla no lee el nombre del campo, y pulsar la etiqueta no lo enfoca (en móvil, área táctil menor).
- Propuesta: meter el `input` dentro del `<label>` o usar `for` + `id` únicos.

**H4. Errores sin anunciar y validación solo del servidor** — guías `accessible-error-announcement`, `required-field-feedback`, `validate-input-after-interaction`.
- **Hecho (2026-12-17)**: formularios con `ngNativeValidate`, `shared/campo-validado.directive.ts` (error con texto, `aria-invalid`, `aria-describedby`), `role="alert"` en errores y `role="status"` en avisos, `min`/`step` alineados con el backend. Pendiente: los `<select>` con opción `[ngValue]="null"` no los valida el navegador (Angular da valor a esa opción).
- `.alert-error` (`errorForm`, `errorListado`, login, escáner) no tiene `role="alert"` ni `aria-live`: el lector no dice nada al fallar.
- Los campos `required` no muestran estado: no hay estilos `:user-invalid`, ni `aria-invalid` / `aria-describedby`; el asterisco del label no se explica.
- Propuesta: `role="alert"` en los contenedores de error que aparecen; CSS `input:user-invalid` con texto de error (no solo color); asociar el error con `aria-describedby` mientras sea inválido; tras un submit fallido, foco al primer campo inválido.

**H5. Foco invisible en los campos** — guía `accessibility`.
- **Hecho (2026-12-17)**: `:focus-visible` global en `styles.css`.
- `styles.css:76`: `outline: none` en `input`, `select` y `textarea`, sustituido solo por un cambio de color del borde (#6b2fa0 sobre #ddd), que no llega al contraste 3:1 de indicador de foco y desaparece en modo de alto contraste.
- Propuesta: `:focus-visible { outline: 2px solid var(--morado); outline-offset: 2px; }` y quitar `outline: none`.

### Media

**H6. Formulario de login** — guía `autofill-sign-in-form`.
- **Hecho (2026-12-17)**: `autocomplete`, `required`, botón Mostrar/Ocultar contraseña y `min-height: 100dvh`.
- Sin `autocomplete="username"` / `"current-password"` ni `id` (`auth/login.component.ts:28`): el gestor de contraseñas y Android Autofill no lo reconocen bien. Sin botón de mostrar contraseña. El error no se anuncia (H4). `height: 100vh` (línea 43) corta la tarjeta con la barra de direcciones del móvil o el teclado abierto: `min-height: 100dvh`.

**H7. Enter en el código manual del escáner** — guía `ime-safe-enter-submit`.
- **Hecho (2026-12-17)**: formularios `role="search"` con botón de envío en escáner y panel; renombrado del catálogo con `keydown.enter` e `isComposing`.
- `scanner/scanner.component.ts`: `(keyup.enter)` fuera de un `<form>`, que dispara también al confirmar una composición de IME y salta lectores de código de barras que envían Enter en `keydown`. Propuesta: `<form (ngSubmit)>` con `<button type="submit">`, `<search>` como contenedor y `inputmode`/`enterkeyhint="search"`. Lo mismo en el código manual del panel.

**H8. Sin modo oscuro ni `color-scheme`** — guías `dark-mode`, `color`, `brand-consistent-forms`, `component-specific-light-dark-theme`.
- No hay `color-scheme`, tokens de color ni `prefers-color-scheme`; los colores están escritos a mano en `styles.css` y en `style=""` de las plantillas. En una bodega (luz baja) el modo oscuro tiene sentido. Paso previo barato: `color-scheme: light` declarado y `accent-color: #6b2fa0` para checkboxes y radios. Paso completo: variables `--color-*` en `:root` con `light-dark()`.

**H9. Tamaños en `px` y unidades de viewport antiguas** — guías `respect-os-text-scale`, `typography`, `responsive-design`, `css-layout`.
- Todas las fuentes en `px` (solo 2 usos de `rem`); no se respeta el tamaño de texto del sistema (Android, iOS Dynamic Type).
- `100vh` / `80vh` en `layout.component.ts:140,183`, `login.component.ts:43`, `styles.css:156`: en móvil la barra del navegador tapa contenido. Usar `dvh`/`svh`.
- `white-space: nowrap` en todas las celdas en móvil (`styles.css:181`) obliga a scroll horizontal en textos largos.
- Inputs con `font-size: 14px`: en Safari iOS hacen zoom al enfocar (por debajo de 16px).

**H10. Tablas en móvil** — guías `responsive-table`, `scrollability-affordance-hints`, `single-line-overflow`, `state-aware-sticky-headers`.
- `.table-responsive` (`styles.css:170`) hace scroll horizontal sin ninguna pista de que hay más columnas, y la columna *Acciones* (la útil) queda la última, fuera de la vista. `-webkit-overflow-scrolling: touch` es obsoleto y sobra.
- Propuesta: cabecera y primera columna `position: sticky`, sombras de scroll con `scroll-state` container queries (con fallback), o vista apilada con `@container` en pantallas estrechas.

**H11. Estado de carga inexistente** — guías `spinner`, `skeleton`, `progress`.
- Los listados se pintan vacíos hasta que llega la respuesta; con red lenta (Neon arrancando, móvil en bodega) parece que no hay datos. Propuesta: estado `cargando` con skeleton de filas o spinner con `role="status"` y respeto a `prefers-reduced-motion`.

**H12. Chips de filtro sin estado accesible** — guías `tabs`, `forms` (`<search>`), `toolbar`.
- `catalogo` y `tarea` usan `<button class="chip">` con `.active` solo visual. Si filtran: `aria-pressed` (o `radio` en un `fieldset`) dentro de `<search>`. Si cambian de vista (catálogo): patrón de pestañas `role="tablist"`.

### Baja

**H13. Panel "Más" del móvil** — guías `navigation-drawer`, `dialog`.
- **Hecho** (2026-12-17): `shared/modal.directive.ts`, `shared/ficha-modal.component.ts` y `shared/confirmacion.service.ts` / `confirmacion.component.ts`.
- `role="dialog" aria-modal="true"` sobre un `section` normal (`layout.component.ts`): declara modal pero no atrapa el foco ni hace inerte el fondo. Ya cierra con Esc y respeta `prefers-reduced-motion`. Pasarlo a `<dialog>` con `showModal()` (hoja inferior) lo resuelve sin JS.

**H14. Transiciones entre pantallas** — guías `same-document-transitions`, `faster-spa-view-transitions`.
- Angular lo trae: `provideRouter(routes, withViewTransitions())` en `app.config.ts`, con `prefers-reduced-motion`. Mejora la sensación de app nativa en el móvil. Opcional.

**H15. Instalación de la PWA** — guía `install-web-app`.
- La app es instalable (manifest y service worker) pero no ofrece botón de instalar. Botón con `navigator.install()` / `<install>` y fallback `beforeinstallprompt`, oculto en Capacitor.

**H16. Fechas** — guías `js`, `support-global-calendar-systems`.
- `new Date(string)` para comparar caducidades (`producto-enologico-list.component.ts:143-150`, `panel.component.ts:166`): una fecha `yyyy-MM-dd` se interpreta como medianoche UTC y se compara con la hora actual, así que un producto que caduca hoy figura como caducado desde la 1:00 (las 2:00 en verano). `toLocaleString()` sin locale (`tarea-list.component.ts:287`) depende del dispositivo. Usar `Temporal.PlainDate` (con polyfill hasta que sea Baseline) o fijar `'es-ES'` y parsear a mano.

**H17. Estilos inline repetidos** — guías `css`, `reduce-style-repetition`, `css-layout`.
- 154 `style=""` en 19 ficheros (cabeceras de card, paginación, botones de acción), y `top/left/right/bottom: 0` en lugar de `inset: 0` (`styles.css:141`, `layout.component.ts:157,182`). Clases compartidas (`.card-header`, `.paginacion`) y propiedades lógicas. Los breakpoints no coinciden (768 px en `styles.css`, 899 px en el layout).

**H18. Seguridad del cliente** — guías `security`, `trusted-types`, `restrict-outbound-connections`.
- El backend no envía `Content-Security-Policy`. Angular es compatible con Trusted Types: `Content-Security-Policy: default-src 'self'; connect-src 'self'; require-trusted-types-for 'script'; trusted-types angular angular#bundler` (más lo que pida el worker de `ngsw` y `html5-qrcode`). Primero en modo `Report-Only`.

**H19. Barra lateral** — guía `browser-ui-theming`.
- `scrollbar-width: thin` (`layout.component.ts:109`) reduce el área para arrastrar; la guía pide `auto` salvo que haya otra forma de desplazarse (la hay: rueda y teclado, así que es menor). `-webkit-tap-highlight-color: transparent` en la barra inferior quita la respuesta táctil sin sustituirla por un `:active`.

## Ya cumple

- `navbar`, `accessibility` (landmarks): `aside`, `header`, `main` y `nav` con `aria-label`, `ariaCurrentWhenActive="page"`, `:focus-visible` en la navegación.
- `motion`: `prefers-reduced-motion` en el panel "Más".
- `html`: `lang="es"`, `viewport-fit=cover` con `env(safe-area-inset-*)`, `theme-color`, `noscript`.
- `conditional-async-dependencies`: `html5-qrcode` se carga con `import()` dinámico.
- `autofill-sign-up-form` (cambio de contraseña): `autocomplete="current-password"` / `"new-password"` en `cuenta` y `usuario`.
- `local-network-access`: el caso real (Android 17) está resuelto en nativo (`RedLocalPlugin`); la web va al mismo origen.
- `secure-external-subresources`: sin scripts ni estilos de CDN.
- `sanitize-untrusted-html`: no hay `innerHTML` ni `bypassSecurityTrust*`.
- `pwa`: manifest, iconos y service worker que no guarda `/api`.

## No aplica

Sin uso de la funcionalidad en la app (no hay imágenes de contenido, vídeo, carruseles, analítica, IA, pagos, canvas ni web components propios):

- **accessibility**: `accessible-generated-content`.
- **built-in-ai** (5): todas.
- **css**: `animate-to-intrinsic-sizes`, `atrule-support-conditionals`, `calculate-with-intrinsic-sizes`, `child-state-based-styling`, `content-based-styling`, `design-token-reactivity`, `dynamic-sibling-styling`, `fluid-scaling`, `individual-transform-properties`, `overflow-clipping-control`, `selector-atrule-combinations`, `size-aware-styling`, `style-parent-with-has`, `usage-aware-component-variations` (útiles solo como técnica al aplicar H8–H10 y H17).
- **forms**: `animated-select-picker`, `autofill-address-form`, `autofill-highlight-inputs`, `autofill-payment-form`, `branded-select-styling`, `custom-select-picker-layouts`, `rating`, `rich-media-picker`, `select-menu-interaction`, `slider`, `sms-otp-form`, `switch` (los 33 `<select>` nativos están bien así). `form-fields-automatically-fit-contents` (`field-sizing: content` en los 10 `textarea`) es una mejora opcional.
- **html** (8): web components, shadow DOM, custom elements (Angular los resuelve); `html.md` se ha revisado en H3, H7 y "Ya cumple".
- **js**: `calculate-event-differentials`, `capture-location-agnostic-data`, `coordinate-global-events`, `sort-high-precision-timestamps`.
- **performance** (29): todas salvo la general. Sin imágenes, vídeo, analítica, A/B, ML ni listas largas (paginadas por el backend); `defer-rendering-heavy-content` (`content-visibility`) no compensa con páginas de 20 filas.
- **privacy**: sin terceros ni rastreo.
- **pwa**: `migrate-web-app-origin` (solo si cambia el dominio de despliegue).
- **security**: `client-side-encryption`, `digital-signatures`, `validate-origins`, `verify-email-ownership`, `quick-sign-ins`, y las 6 de passkeys (posible mejora futura del login, no un defecto).
- **ui-atoms**: `carousel-slide-effects`, `icons` (SVG inline con `aria-hidden`, correcto), `position-aware-tooltips`, `pull-to-reveal`, `scroll-position-aware-elements`, `scroll-progress-indicator`, `shrinking-header-on-scroll`, `viewport-aware-dropdowns`.
- **ui-behaviors**: todas salvo las de diálogos y transiciones citadas (arrastrar, deslizar, parallax, scroll snap, scrollytelling, menús de interés…). `sortable-table` sería una mejora de producto, no un defecto.
- **ui-components**: `accordion`, `app-menus`, `breadcrumbs`, `card`, `carousel`, `checkbox`, `context-menu`, `copy-button`, `dark-mode-toggle` (depende de H8), `hovercard`, `menu`, `persistent-app-tours`, `persistent-toast-notifications` (los avisos están en línea y bien), `progress-ring`, `scrollspy`, `stack-drill-down`, `tooltip`.
- **user-experience**: `content-first-noise-reduction`, `form-factor-adaptation` y `natural-interactions` se cubren con el layout actual y H9–H10.
- **visual-design**: todas salvo `dark-mode`, `color`, `typography` y `browser-ui-theming` (shaders, canvas, 3D, formas, texturas, fuentes web…).
- **wasm**, **webmcp**: todas.

## Orden de trabajo sugerido

1. Componente de modal con `<dialog>` y diálogo de confirmación (H1, H2, H13): un cambio en un sitio que arregla 13 pantallas.
2. Formularios accesibles (H3, H4, H5, H6, H7): etiquetas, errores anunciados, foco visible, login.
3. Móvil: unidades `dvh`, tamaños relativos, tablas (H9, H10, H11).
4. Tema con variables y modo oscuro (H8, H17).
5. Resto (H12, H14–H16, H18, H19).
