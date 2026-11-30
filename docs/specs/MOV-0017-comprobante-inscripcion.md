---
id: MOV-0017
titulo: Comprobante de pago de la inscripción — el delegado sube la foto y el organizador la revisa
tipo: feature
estado: en-revision
prioridad: P1
fase: F1
modo: Jugador · Creador
responsable: —
depende_de: [backend 0032, MOV-0008, MOV-0014]
rama: mov-0017-comprobante-inscripcion
---

# MOV-0017 · Comprobante de pago de la inscripción

## 1. Contexto

Un compañero pidió el comprobante de pago para que la app se parezca más al torneo real. MOV-0014 dejó la inscripción en `PENDIENTE_PAGO` "y el organizador la aprueba al recibir el pago". MOV-0008 dejó para su propia spec revisar los comprobantes.

**Decisión de David (30-nov-2026):** el comprobante es **solo una foto**. Es un aviso: el organizador confirma el pago por su cuenta. No hay pasarela de pagos.

## 2. Alcance

- **Delegado:** en el detalle del torneo, si la inscripción espera el pago y el torneo cobra, la franja dice cómo va la foto y ofrece "Pagar la inscripción" (o "Ver el pago" si está en revisión). Eso lleva a **Pago de la inscripción**, que muestra:
  - la cuota;
  - a dónde pagar (medio, número que se puede copiar con toque largo, y titular);
  - el estado de la foto con el motivo si la rechazaron;
  - el botón para subirla, cambiarla o subir otra, con el selector de fotos del sistema.
- **Creador:**
  - **Datos de pago** en la gestión del torneo: cuota, medio, número y titular;
  - en **Inscripciones**, cada pendiente dice si tiene comprobante. "Ver comprobante" abre la foto a pantalla completa con "Aprobar pago" y "Rechazar foto" (con motivo).
- **Sin cambios:** aprobar la inscripción sin foto, que es el pago en persona.

## 3. Diseño

- **Referencia:** los componentes que ya existen (`Fila`, `ChipEstado`, `BotonPrimario`/`BotonContorno`, `BotonPrincipal`, panel con `colorDePanel`). No se agregan colores ni dependencias.
- **La foto:**
  - se elige con `PickVisualMedia`, que no pide permisos;
  - se endereza según el EXIF;
  - se reduce a 1600 px de lado y se comprime a JPEG (unos cientos de KB; el bucket admite hasta 5 MB);
  - se sube directo a Supabase Storage con la URL que firma el backend, por un cliente **sin** el token de la sesión.
- **El visor del creador:** se descarga con la URL firmada y se decodifica con `BitmapFactory`, sin librería de imágenes. Antes de los botones recuerda: "revisa en tu banco o billetera que el dinero sí llegó".
- **Estados:**

| Pantalla | Cargando | Error | Vacío | Éxito |
|---|---|---|---|---|
| Pago de la inscripción | `Cargando` | `EstadoError` + Reintentar | sin datos de pago: "Pregúntale al organizador…" | "Foto enviada. El organizador la revisará." |
| Visor del comprobante | indicador | mensaje + Reintentar | archivo que no es imagen: "Pídele que suba otra" | "Pago de X aprobado" / "Foto de X rechazada" |
| Datos de pago | `Cargando` | `EstadoError` | campos vacíos | "Datos de pago guardados." |

- **Accesibilidad:**
  - foto con descripción ("Foto del comprobante de X");
  - botones de 48 dp o más;
  - número de cuenta seleccionable;
  - el error del formulario en texto, no solo en color.

## 4. Contrato con el backend (0032)

| Endpoint | Método | Envía | Responde | Errores → AppError |
|---|---|---|---|---|
| `/api/supercopa/delegado/torneos/{id}/inscripcion-info` | GET | — | cuota, datos, `estadoComprobante`, `estadoInscripcion`, `motivoRechazoComprobante` | — |
| `/api/finanzas/comprobantes/upload-url` | POST | `{ equipoTorneoId }` | `{ uploadUrl, fileKey }` | 403 `INSCRIPCION_AJENA`, 409 `INSCRIPCION_SIN_PAGO_PENDIENTE` → `Negocio` |
| *URL firmada de Supabase Storage* | PUT | JPEG, `x-upsert: true` | — | 413 → `Validacion`; otros → `Negocio("STORAGE_n")` |
| `/api/finanzas/comprobantes` | POST | `{ tipo: INSCRIPCION, referenciaId, urlArchivo: fileKey }` | ignorado | 403 `ARCHIVO_AJENO` |
| `/api/supercopa/admin/torneos/{id}/inscripciones` | GET | — | cada una con `comprobante: { id, estado, fechaSubida, motivoRechazo } \| null` | — |
| `/api/finanzas/comprobantes/{id}/download-url` | GET | — | `{ url }` | 403 `COMPROBANTE_AJENO` |
| `/api/finanzas/comprobantes/{id}/aprobar` y `…/rechazar` | POST | `{ motivo }` al rechazar | ignorado | 409 sin cupo (0029) |
| `/api/supercopa/admin/torneos/{id}/finanzas-config` y `…/inscripcion-config` | GET / PUT | `{ monto, cuentaDestino, bancoDestino, titularCuenta }` | — | — |

**Supabase (DesafioSportsDev), revisado el 30-nov:** el bucket `comprobantes-inscripcion` es privado, con 5 MB y tipos JPEG, PNG y PDF. No hay nada que cambiar.

## 5. Criterios de aceptación

1. **CA-1** · El delegado ve la cuota, a dónde pagar y el estado de su comprobante.
2. **CA-2** · Solo se ofrece subir si el torneo cobra, la inscripción espera el pago y la foto no está aprobada. Una foto en revisión se puede cambiar; una rechazada, reemplazar.
3. **CA-3** · Subir firma, sube la foto directo a Storage (`x-upsert: true`, sin el token) y la registra; después el estado se vuelve a pedir. Una foto ilegible, vacía o de más de 5 MB no se envía. Si Storage la rechaza, no se registra nada.
4. **CA-4** · En Inscripciones, cada pendiente dice "Comprobante por revisar", "Foto rechazada" o "Sin comprobante".
5. **CA-5** · "Ver comprobante" muestra la foto (con error y reintento). "Aprobar pago" aprueba el comprobante y con él la inscripción.
6. **CA-6** · "Rechazar foto" exige un motivo. La inscripción sigue pendiente y el delegado ve el motivo y puede subir otra.
7. **CA-7** · El creador carga y guarda los datos de pago. Si cobra, hacen falta el medio y el número.

## 6. Fuera de alcance / qué NO debe cambiar

- El comprobante de una **multa** (lo sube el jugador o el delegado): va en otra spec (backend y MOV).
- PDF desde la app: solo foto, por decisión de David. Un PDF subido desde la web se ve como "no es una foto".
- Las notificaciones.
- Aprobar y rechazar la inscripción (MOV-0008) siguen igual.

## 7. Plan de pruebas

| Criterio | Prueba | Nivel |
|---|---|---|
| CA-2, CA-3, CA-6, CA-7 | `ComprobanteTest` (reglas y validaciones de los casos de uso) | Modelo |
| CA-1, CA-3, CA-4, CA-5, CA-7 | `ComprobantesRepositoryTest` (MockWebServer: la cadena firmar → PUT → registrar, la descarga, la configuración y la lista del creador) | Red |
| CA-1, CA-2, CA-3 | `PagoInscripcionViewModelTest` | ViewModel |
| CA-4 a CA-7 | `ComprobanteDelCreadorTest` (visor, aprobar, rechazar y datos de pago) | ViewModel |
| Selector, compresión y visor | verificación en el emulador (§8) | Emulador |

## 8. Verificación en el emulador

Necesita las ramas 0031 y 0032 en `main` (Render) y un torneo que cobre, con una inscripción pendiente. En DesafioSportsDev no se envían inscripciones sin acordarlo con David.

1. Como el creador: Gestión del torneo → **Datos de pago** → poner Nequi y un número → Guardar.
2. Como el delegado: detalle del torneo → **Pagar la inscripción** → ver la cuota y el número → **Subir foto del comprobante** → elegir una captura → "Foto enviada". La franja dice "El organizador revisa la foto de tu pago".
3. Como el creador: Inscripciones → **Ver comprobante** → se ve la foto → **Rechazar foto** con un motivo.
4. Como el delegado: el pago dice "Foto rechazada · Motivo…" → **Subir otra foto**. Este paso comprueba el `x-upsert` de la 0032.
5. Como el creador: **Aprobar pago** → la inscripción pasa a Aprobadas.
6. Capturas en claro, en oscuro y con letra al 130 %, guardadas en `docs/specs/evidencias/MOV-0017/`.

## 9. Archivos afectados

- `domain/model/Comprobante.kt` (nuevo) y `Torneo.kt` (`Inscripcion.comprobante`)
- `domain/repository/ComprobantesRepository.kt` y `domain/use_case/finanzas/ComprobantesUseCases.kt` (nuevos)
- `data/remote/api/ComprobantesApi.kt`, `data/remote/dto/ComprobantesDtos.kt`, `data/remote/red/ArchivosFirmados.kt` y `data/repository/ComprobantesRepositoryImpl.kt` (nuevos)
- `data/remote/dto/CreadorDtos.kt` y `data/repository/CreadorRepositoryImpl.kt`
- `di/AppContainer.kt`
- `presentacion/delegado/PagoInscripcionScreen.kt`, `PagoInscripcionViewModel.kt` y `FotoDeComprobante.kt` (nuevos)
- `presentacion/creador/DatosDePagoScreen.kt`, `DatosDePagoViewModel.kt` y `VisorDeComprobante.kt` (nuevos)
- `presentacion/creador/InscripcionesScreen.kt`, `InscripcionesViewModel.kt` y `GestionTorneoScreen.kt`
- `presentacion/explorar/TorneoScreen.kt`
- `presentacion/navigation/Rutas.kt` y `AppNavigation.kt`
- `res/values/strings.xml`
- Pruebas: `ComprobanteTest`, `ComprobantesRepositoryTest`, `PagoInscripcionViewModelTest`, `ComprobanteDelCreadorTest`, `testutil/FakesComprobantes.kt` y `SeccionCreadorViewModelTest`

## 10. Datos de prueba

- DesafioSportsDev: `admin01` organiza; los delegados son `delegado01` a `delegado04` (clave en `SEED_PASSWORD`).
- Una captura de pantalla cualquiera sirve como comprobante.

## 11. Notas y decisiones

- **"Aprobar pago" usa el `aprobar` del comprobante:** aprueba la inscripción y respeta el cupo. Aprobar la inscripción directamente sigue disponible para el pago en persona, y también resuelve el comprobante (`resolverComprobanteInscripcion`).
- **La foto viaja como bytes hasta la pantalla**, así los ViewModel se prueban sin Android. La compresión y el decodificado (`FotoDeComprobante.kt`) se verifican en el emulador.
- **El motivo del rechazo de la foto** usa el mismo mínimo que el de la inscripción (3 caracteres).

## 12. Registro

| Fecha | Cambio |
|---|---|
| 2026-11-30 | Spec escrita e implementada en `mov-0017-comprobante-inscripcion` (sobre `mov-0016-cierre-partido`). Backend 0032 en `feature/0032-comprobante-inscripcion-movil` (f3cea49). 26 pruebas nuevas; suite: 498 pruebas, 0 fallos; `assembleDebug` OK. **Falta el emulador (§8)** |
| 2026-11-30 | Integrada a `main` (3e5526c) con el backend 0032 (f3cea49), por pedido de David. Claude armó en DesafioSportsDev el torneo *PRUEBA MOV-0017 · Comprobante*: cobra $50.000, con Halcones y Tiburones pendientes y sin datos de pago. **Storage verificado** contra DesafioSportsDev con una clave temporal ya borrada: el PUT como lo hace `ArchivosFirmados` (sin `apikey` ni token) → 200; reemplazar la foto con la firma `x-upsert` → 200 y la descarga devuelve la nueva; sin `x-upsert` Supabase no firma (`409 KeyAlreadyExists`). **Render no desplegó la 0031 y la 0032 por su cuenta**: hace falta un *Manual Deploy* antes de probar en el emulador. Recorrido: `docs/pruebas/emulador-mov-0016-0017.md` §3 |
