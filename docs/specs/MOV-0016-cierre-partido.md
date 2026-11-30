---
id: MOV-0016
titulo: Cerrar el partido como en un torneo real — W.O., penales, descanso y solo aptos en la planilla
tipo: feature
estado: en-revision
prioridad: P1
fase: F2
modo: Árbitro
responsable: —
depende_de: [backend 0031, MOV-0009, MOV-0012]
rama: mov-0016-cierre-partido
---

# MOV-0016 · Cerrar el partido como en un torneo real

## 1. Contexto

Un compañero revisó el APK el 29-nov-2026 y señaló dos bugs de la app, además de otros del backend que resolvió la 0031:

- **`DESCANSO` sale como desconocido.** El backend marca así el "pasa directo" de la primera ronda y al rival de un equipo descalificado. `EstadoPartido` (`PartidoArbitro.kt:8`) no lo conoce, así que cae en `DESCONOCIDO`.
- **En la planilla se le ofrece anotar a un no apto.** `candidatos()` (`Planilla.kt:31`) no mira `apto`. Pasa cuando al jugador lo alinearon antes de que quedara suspendido. Con la 0031, el backend lo rechaza con 409 `JUGADOR_NO_APTO`.

Además, David decidió (30-nov-2026) que esta entrega traiga:

- **Penales:** una eliminatoria empatada se cierra anotando la tanda, y se muestra "1–1 (4–3 pen.)".
- **Declarar W.O.** desde la planilla.

## 2. Alcance

- **Planilla (árbitro y organizador):**
  - fila "Declarar W.O." con un diálogo para elegir qué equipo se presentó;
  - si una eliminatoria empatada se va a cerrar, el diálogo de cierre pide los penales;
  - el tablero muestra los penales;
  - el organizador también puede reabrir un W.O.;
  - a quien no es apto no se le ofrece para anotarle eventos.
- **`DESCANSO`:** estado conocido, con su chip en el tablero, en Árbitro y en el detalle del torneo.
- **Penales en las listas:** Árbitro, Partidos del creador y detalle público.

## 3. Diseño

- **Referencia:** los componentes que ya tiene la planilla (MOV-0009/0010/0012): `Fila` con `IconoEnCirculo`, `AlertDialog` y `ChipEstado`. No se agregan colores ni tipografías.
- **W.O.:** es poco frecuente, así que no va en la barra principal. Es una fila más, debajo de "Alineación", con el ícono de bandera y el detalle "Si un equipo no se presentó, el otro gana 3–0". El diálogo trae dos opciones de radio con los nombres de los equipos, y "Declarar W.O." queda apagado hasta que se elija uno. Advierte que se borran los eventos y la alineación.
- **Penales:** van en el mismo diálogo de cierre, con dos contadores (− cifra +) de 48 dp, uno por equipo, sin teclado. Debajo dice quién gana o "La tanda tiene que tener un ganador", y "Cerrar partido" queda apagado mientras estén iguales.
- **Tablero:** "(4–3 pen.)" debajo de las cifras, en tinta secundaria. TalkBack lee "…, penales 4 a 3".
- **Fixture (Árbitro y detalle público):** la cifra de penales entre paréntesis al lado de la cifra de goles, y el ganador por penales va en tinta.
- **Estados:**

| Pantalla | Cargando | Error | Éxito |
|---|---|---|---|
| Diálogo W.O. | botón "Cerrando…" | aviso con el mensaje del backend; el partido sigue abierto | "Partido cerrado por W.O."; planilla de solo lectura |
| Cierre con penales | botón "Cerrando…" | aviso con el mensaje del backend (`FALTAN_PENALES`, `PENALES_INVALIDOS`) | "Partido cerrado." |

- **Textos:** van en `strings.xml` (sección MOV-0016).
- **Accesibilidad:** contadores con etiqueta ("Un penal más para Halcones FC"), opciones de radio con `Role.RadioButton`, objetivos de 48 dp y letra al 130 % sin cortes.

## 4. Contrato con el backend (0031)

| Endpoint | Método | Envía | Responde | Errores → AppError |
|---|---|---|---|---|
| `/api/supercopa/admin/partidos/{id}/cerrar` | POST | `{ penalesLocal?, penalesVisitante? }` (`{}` sin penales) | ignorado | 409 `FALTAN_PENALES` · 400 `PENALES_INVALIDOS` · 409 `PENALES_NO_APLICAN` → `Negocio` con el mensaje |
| `/api/supercopa/admin/partidos/{id}/wo` | POST | `{ ganadorEquipoTorneoId, motivo }` | ignorado | 409 `PARTIDO_SIN_EQUIPOS` · 409 `EQUIPO_NO_PARTICIPA` |
| `/api/supercopa/admin/partidos/{id}/reabrir` | POST | — | ignorado | 409 `SIGUIENTE_PARTIDO_EN_JUEGO` |
| `/api/supercopa/arbitro/partidos/{id}/planilla` | GET | — | `partido.eliminatoria`, `partido.marcador.penalesLocal/penalesVisitante`, `estado: DESCANSO` | — |
| `/api/supercopa/admin/torneos/{id}/partidos` | GET | — | `penalesLocal`, `penalesVisitante` | — |
| Detalle público del torneo | GET | — | penales en `partidos[].marcador` | — |

Sin la 0031 desplegada, el backend ignora los campos nuevos y responde como antes: no hay penales y el W.O. no avanza el cuadro.

## 5. Criterios de aceptación

1. **CA-1** · `DESCANSO` se reconoce, cuenta como cerrado y se ve como "Descansa" en el tablero, en Árbitro y en el detalle del torneo.
2. **CA-2** · Un jugador alineado pero no apto no sale entre los candidatos para anotarle un evento.
3. **CA-3** · En la planilla editable, "Declarar W.O." abre el diálogo. Sin elegir equipo no se envía nada; al elegir el visitante, envía su `equipoTorneoId` y deja la planilla de solo lectura con el aviso "Partido cerrado por W.O.". Si falla, el partido sigue abierto y se ve el mensaje.
4. **CA-4** · Cerrar una eliminatoria empatada pide los penales. Con la tanda empatada no se cierra; con 4–3 se envían `penalesLocal: 4`, `penalesVisitante: 3`.
5. **CA-5** · Cerrar un partido sin empate, o de fase de grupos, no pide penales y no los envía (cuerpo `{}`).
6. **CA-6** · El tablero, las filas de Árbitro y del detalle del torneo, y el chip de Partidos del creador muestran los penales ("1–1 (4–3 pen.)"), con el ganador de la tanda en tinta.
7. **CA-7** · El organizador ve "Reabrir partido" en un W.O. y el diálogo explica que vuelve a programado sin el 3–0.

## 6. Fuera de alcance / qué NO debe cambiar

- El comprobante de pago: va en su propia spec.
- El motivo del W.O.: la app manda uno fijo ("No se presentó") y el backend no lo guarda.
- La planilla de un partido que no es eliminatoria sigue igual. "Cerrar partido" sin empate en eliminatoria se comporta como antes.

## 7. Plan de pruebas

| Criterio | Prueba | Nivel |
|---|---|---|
| CA-1, CA-2 | `CierreDePartidoTest › CA-1…, CA-2…` | Modelo |
| CA-3, CA-4, CA-5, CA-7 | `PlanillaViewModelTest › MOV-0016 CA-3…CA-7` | ViewModel |
| CA-4, CA-5, CA-3 | `CierreDePartidoRepositoryTest` (cuerpos de `cerrar` y `wo`, lectura de penales, `eliminatoria` y `DESCANSO`) | Red (MockWebServer) |
| CA-6 | `CierreDePartidoTest › CA-6 el ganador por penales…` y verificación en el emulador | Modelo + emulador |

## 8. Verificación en el emulador

Necesita la 0031 en Render, que se despliega desde `main`.

1. Como `admin01`, en un torneo de eliminación directa, empatar una semifinal 1–1 y cerrarla. Debe pedir los penales: con 3–3 no deja cerrar, y con 4–3 se cierra, el tablero dice "(4–3 pen.)" y el ganador aparece en la final.
2. En otro partido, "Declarar W.O." → elegir un equipo → 3–0 y solo lectura. Después "Reabrir partido" → vuelve a programado.
3. Revisar las capturas en claro, en oscuro y con letra al 130 %, y guardarlas en `docs/specs/evidencias/MOV-0016/`.

## 9. Archivos afectados

- `domain/model/PartidoArbitro.kt`, `Planilla.kt`, `GestionTorneo.kt`
- `domain/repository/ArbitrajeRepository.kt` y `domain/use_case/competicion/ArbitrajeUseCases.kt`
- `data/remote/api/ArbitrajeApi.kt`, `data/remote/dto/ArbitrajeDtos.kt`, `GestionTorneoDtos.kt`, `TorneosDtos.kt`
- `data/repository/ArbitrajeRepositoryImpl.kt`, `GestionTorneoRepositoryImpl.kt`, `TorneosRepositoryImpl.kt`
- `di/AppContainer.kt`
- `presentacion/arbitro/PlanillaViewModel.kt`, `PlanillaScreen.kt`, `TableroYLinea.kt`, `SeccionArbitroScreen.kt`
- `presentacion/creador/PartidosTorneoScreen.kt`, `presentacion/explorar/TorneoScreen.kt`
- `res/values/strings.xml`
- Pruebas: `CierreDePartidoTest`, `CierreDePartidoRepositoryTest`, `PlanillaViewModelTest` y `testutil/FakesArbitraje.kt`

## 10. Datos de prueba

- DesafioSportsDev: `admin01` organiza; los árbitros son `arbitro01` a `arbitro03` (clave en `SEED_PASSWORD`).
- Hace falta un torneo de eliminación directa con dos equipos aprobados y los partidos generados. No se crea en el entorno compartido sin acordarlo con David.

## 11. Notas y decisiones

- La regla de quién gana la decide el backend (`ResultadoPartido`). La app solo decide cuándo pedir los penales: `eliminatoria` y empate en el marcador que mandó el servidor.
- El contador de penales arranca en 0–0 cada vez que se abre el diálogo, y va de 0 a 30.

## 12. Registro

| Fecha | Cambio |
|---|---|
| 2026-11-30 | Spec escrita junto con el backend 0031 (rama `feature/0031-cierre-partidos-seguro`, 34c7449) |
| 2026-11-30 | Implementada en `mov-0016-cierre-partido`. Pruebas: `CierreDePartidoTest` (5), `CierreDePartidoRepositoryTest` (5) y 7 nuevas en `PlanillaViewModelTest`. Suite: 472 pruebas, 0 fallos; `assembleDebug` OK. **Falta la verificación en el emulador (§8)**, que necesita la 0031 en Render; por eso queda `en-revision` |
| 2026-11-30 | Integrada a `main` (3e5526c) con el backend 0031 (f3cea49), por pedido de David. Claude armó en DesafioSportsDev el torneo *PRUEBA MOV-0016 · Eliminación*: Halcones vs Tiburones, Cóndores con descanso y la final, con arbitro01 asignado. El recorrido para el emulador está en `docs/pruebas/emulador-mov-0016-0017.md` §4 |
