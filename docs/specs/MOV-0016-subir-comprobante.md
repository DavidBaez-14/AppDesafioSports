---
id: MOV-0016
titulo: Subir comprobante de pago
tipo: feature
estado: en-curso
prioridad: P1
fase: F1
modo: Jugador
responsable: —
depende_de: [MOV-0014]
rama: mov-0016-subir-comprobante
---

# MOV-0016 · Subir comprobante de pago

## 1. Contexto

Cuando un torneo cobra cuota de inscripción, el equipo queda en estado
`PENDIENTE_PAGO` tras inscribirse. El delegado debe pagarle al organizador
y subir una foto o captura del comprobante para que el organizador lo apruebe.

Sin esta pantalla, el flujo de torneos de pago no se completa desde la app.

## 2. Alcance

- Pantalla `SubirComprobanteScreen` a la que se llega desde la confirmación
  de inscripción cuando `cuota > 0`.
- El delegado elige una imagen de la galería, la sube a Supabase Storage
  mediante una URL pre-firmada y registra el comprobante en el backend.
- Botón "Subir comprobante" en `InscribirEquipoScreen` (confirmación de
  inscripción con cuota) que abre la nueva pantalla.

## 3. Diseño

| Pantalla | Cargando | Sin archivo | Archivo elegido | Subiendo | Éxito | Error |
|---|---|---|---|---|---|---|
| SubirComprobante | — | "Elegir imagen" | nombre de archivo + botones | indicador + deshabilitado | EstadoVacio ✓ | mensaje inline |

**Textos:** ver `strings.xml` bajo el comentario `MOV-0016`.

**Accesibilidad:** botones ≥ 48 dp, `testTag` en todos los controles.

## 4. Contrato con el backend

| Endpoint | Método | Envía | Responde | Errores |
|---|---|---|---|---|
| `/api/finanzas/comprobantes/upload-url` | POST | `{equipoTorneoId}` | `{uploadUrl, fileKey}` | 403 `COMPROBANTE_AJENO` → `AccesoDenegado` |
| `{uploadUrl}` (Supabase Storage) | PUT | bytes del archivo | 200 OK | — |
| `/api/finanzas/comprobantes` | POST | `{tipo, referenciaId, urlArchivo}` | `ComprobanteRespuestaDto` | — |

## 5. Criterios de aceptación

1. **CA-1** · **Dado** que no hay archivo elegido **cuando** se abre la pantalla **entonces** el botón "Subir comprobante" está deshabilitado.
2. **CA-2** · **Dado** un archivo elegido **cuando** se toca "Subir comprobante" y el backend responde 200 en los tres pasos **entonces** la pantalla muestra la confirmación de éxito.
3. **CA-3** · **Dado** que el PUT a Supabase Storage falla **cuando** se toca "Subir comprobante" **entonces** la pantalla muestra el mensaje de error y el botón vuelve a estar habilitado.
4. **CA-4** · **Dado** que el archivo se está subiendo **cuando** la operación está en curso **entonces** el botón muestra "Subiendo…" y está deshabilitado (no hay doble envío).
5. **CA-5** · **Dado** una inscripción con cuota > 0 **cuando** se muestra la confirmación en `InscribirEquipoScreen` **entonces** hay un botón "Subir comprobante" visible.

## 6. Fuera de alcance

- Listar comprobantes anteriores.
- Aprobar/rechazar comprobantes (es rol del creador, no del delegado).
- Subida de comprobante de multas.

## 7. Plan de pruebas

| Criterio | Prueba | Nivel |
|---|---|---|
| CA-1 | `SubirComprobanteViewModelTest › CA-1 sin archivo el botón está deshabilitado` | ViewModel |
| CA-2 | `SubirComprobanteViewModelTest › CA-2 subida exitosa actualiza estado a hecho` | ViewModel |
| CA-3 | `SubirComprobanteViewModelTest › CA-3 error en subida muestra mensaje y habilita reintentar` | ViewModel |
| CA-4 | `SubirComprobanteViewModelTest › CA-4 doble toque no envía dos veces` | ViewModel |

## 8. Verificación en el emulador

1. Crear un torneo con cuota > 0, publicarlo.
2. Inscribir un equipo: llegar a la confirmación → aparece "Subir comprobante".
3. Tocar el botón → pantalla de subida.
4. Elegir una imagen de la galería → aparece el nombre del archivo.
5. Tocar "Subir comprobante" → indicador de carga → pantalla de éxito.
6. Capturas en `docs/specs/evidencias/MOV-0016/`.

## 9. Archivos afectados

- `docs/specs/MOV-0016-subir-comprobante.md`
- `app/src/main/res/drawable/ic_upload.xml`
- `app/src/main/res/drawable/ic_image.xml`
- `app/src/main/res/values/strings.xml`
- `app/src/main/java/co/edu/ufps/desafiosports/data/remote/api/FinanzasApi.kt`
- `app/src/main/java/co/edu/ufps/desafiosports/data/remote/dto/ComprobanteDtos.kt`
- `app/src/main/java/co/edu/ufps/desafiosports/domain/model/Comprobante.kt`
- `app/src/main/java/co/edu/ufps/desafiosports/domain/repository/ComprobanteRepository.kt`
- `app/src/main/java/co/edu/ufps/desafiosports/data/repository/ComprobanteRepositoryImpl.kt`
- `app/src/main/java/co/edu/ufps/desafiosports/domain/use_case/finanzas/SubirComprobanteUseCase.kt`
- `app/src/main/java/co/edu/ufps/desafiosports/presentacion/navigation/Rutas.kt`
- `app/src/main/java/co/edu/ufps/desafiosports/presentacion/delegado/SubirComprobanteViewModel.kt`
- `app/src/main/java/co/edu/ufps/desafiosports/presentacion/delegado/SubirComprobanteScreen.kt`
- `app/src/main/java/co/edu/ufps/desafiosports/presentacion/delegado/InscribirEquipoScreen.kt`
- `app/src/main/java/co/edu/ufps/desafiosports/di/AppContainer.kt`
- `app/src/main/java/co/edu/ufps/desafiosports/presentacion/navigation/AppNavigation.kt`
- `app/src/test/java/co/edu/ufps/desafiosports/testutil/FakesComprobante.kt`
- `app/src/test/java/co/edu/ufps/desafiosports/presentacion/delegado/SubirComprobanteViewModelTest.kt`

## 10. Datos de prueba

- Torneo con `cobraInscripcion = true` y `valorInscripcion > 0`.
- Archivo de imagen cualquiera de la galería del emulador.

## 11. Notas y decisiones

- El PUT a Supabase Storage usa un `OkHttpClient` sin interceptores de auth
  (la URL ya está pre-firmada).
- Los bytes se leen en la pantalla (con `ContentResolver`) para mantener el
  ViewModel libre de dependencias de Android.

## 12. Registro

| Fecha | Cambio |
|---|---|
| 2026-11-29 | Borrador inicial |
