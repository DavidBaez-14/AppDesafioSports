# Cómo probar MOV-0016 y MOV-0017 en el emulador

Recorrido para verificar a mano lo que integró el 30-nov-2026: cerrar partidos como en un torneo real (W.O., penales y "Descansa", MOV-0016 / backend 0031) y el comprobante de pago de la inscripción (MOV-0017 / backend 0032). Todo va contra **DesafioSportsDev + Render**, el mismo entorno que usan los compañeros, pero sobre **dos torneos de prueba aparte**.

Se tarda unos 25 minutos. Si algo no sale como dice "Esperado", anota el paso y el mensaje, y sácale una captura.

## 1. Antes de empezar

En PowerShell:

1. **Trae `main`** en tu copia de la app:
   ```powershell
   cd C:\Users\PC\Desktop\CODECUP\DesafioSports
   git pull
   ```
   Si tienes abierto el backend, haz `git pull` también en `BackendCodeCup` (el emulador no lo necesita, usa Render).
2. **Compila con el emulador apagado**, porque la RAM no alcanza para los dos:
   ```powershell
   .\gradlew.bat assembleDebug
   .\gradlew.bat --stop
   ```
3. **Arranca el emulador en frío.** El Pixel_8 se cuelga si carga el snapshot.
   ```powershell
   & "$env:LOCALAPPDATA\Android\Sdk\emulator\emulator.exe" -avd Pixel_8 -no-snapshot-load -no-boot-anim -no-audio
   ```
4. **Instala el APK:**
   ```powershell
   & "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe" install -r app\build\outputs\apk\debug\app-debug.apk
   ```
5. **Comprueba que Render tenga la versión nueva. Sin esto no tiene sentido seguir.** Abre `https://backendcodecup.onrender.com/v3/api-docs` en el navegador (la primera vez tarda hasta un minuto, porque Render se duerme) y busca `penalesLocal` en la página.
   - **Si aparece:** Render ya tiene la 0031 y la 0032.
   - **Si no aparece:** Render no desplegó. El 30-nov no lo hizo solo tras el push a `main`: a los 26 minutos seguía sirviendo la 0030. El compañero que maneja Render tiene que entrar al servicio del backend → **Manual Deploy → Deploy latest commit**, y revisar *Events/Logs* si falla.
   - El build no debería fallar: el jar se arma bien en local con el mismo comando del Dockerfile.
   - Sin la versión nueva, el diálogo de penales no aparece, "Ver comprobante" no sale y volver a subir la foto falla.
6. **Prepara dos fotos en el emulador.** Abre la app **Cámara** del emulador y toma dos fotos; sale una escena virtual. Son las que vas a usar como "comprobante".

**Cuentas** (todas `@prueba.local`; la clave es `SEED_PASSWORD` de `BackendCodeCup\.env.dev`):

| Cuenta | Quién es en las pruebas |
|---|---|
| `admin01` (Laura Méndez) | organiza los dos torneos de prueba |
| `delegado01` (Andrés Gómez) | delegado de **Halcones FC** |
| `delegado02` (Valentina Ruiz) | delegado de **Tiburones FC** |
| `delegado03` (Santiago Herrera) | delegado de **Cóndores FC** |
| `arbitro01` (Carlos Ramírez) | árbitro asignado a la semifinal y a la final |

**Al iniciar sesión:** escribe el correo, pasa al otro campo con **TAB** y escribe la clave. Tocar el campo de la clave no siempre le da el foco.

**Para cambiar de cuenta:** en Inicio, toca tu foto → **Perfil** → **Cerrar sesión**.

## 2. Los torneos de prueba

Los creó Claude el 30-nov con la API y las cuentas del seed. Son **no listados**, así que no salen en Explorar; los ven quienes participan.

**PRUEBA MOV-0017 · Comprobante**
- Liga de fútbol sala que **cobra $ 50.000**.
- Halcones FC (delegado01) y Tiburones FC (delegado02) están **pendientes de pago**.
- Todavía **no tiene datos de pago**: los pones tú en el paso 3.1.
- Si Claude ya corrió la prueba de punta a punta (§5), también aparece **Pumas FC (delegado04) aprobada**. No la toques.

**PRUEBA MOV-0016 · Eliminación**
- Eliminación directa con 3 equipos, en curso.
- Cada equipo tiene a su delegado y 3 jugadores de prueba (camisetas 7, 9 y 10).
- Partidos:
  - **Semifinal:** Halcones FC vs Tiburones FC, con arbitro01.
  - **Semifinal:** Cóndores FC **descansa** (pasa directo a la final).
  - **Final:** *Por definir* vs Cóndores FC, con arbitro01.

## 3. Recorrido A · Comprobante de pago (MOV-0017)

**3.1 El organizador pone los datos de pago** (`admin01`)
1. Inicio → **Creador** → *PRUEBA MOV-0017 · Comprobante* → **Datos de pago**.
2. Deja el número vacío y toca **Guardar**.
   - **Esperado:** en rojo, "Si cobras la inscripción, escribe el medio de pago y el número."
3. Escribe Medio `Nequi`, Número `3001234567` y A nombre de `Laura Méndez`. Toca **Guardar**.
   - **Esperado:** "Datos de pago guardados." La cuota ya venía en 50000.

**3.2 El delegado sube la foto** (`delegado01`)
1. Inicio → **Mis equipos** → Halcones FC · *PRUEBA MOV-0017*.
   - **Esperado:** el chip dice "Falta comprobante".
2. En el detalle del torneo, la franja dice "Paga la cuota y sube la foto del comprobante…" y muestra el botón **Pagar la inscripción**. Tócalo.
3. **Esperado** en *Pago de la inscripción*:
   - la cuota, $ 50.000;
   - "Cómo pagar": Nequi, 3001234567 y Laura Méndez. El número se copia con toque largo;
   - "Tu comprobante": **Falta la foto**.
4. Toca **Subir foto del comprobante** y elige una de las fotos.
   - **Esperado:** el botón dice "Preparando la foto…" y luego "Subiendo…"; aparece el aviso "Foto enviada. El organizador la revisará."; el estado pasa a **En revisión** y el botón a **Cambiar la foto**.
5. Vuelve al torneo.
   - **Esperado:** la franja dice "El organizador revisa la foto de tu pago." y muestra **Ver el pago**.

**3.3 El organizador rechaza la foto** (`admin01`)
1. Creador → *PRUEBA MOV-0017* → **Inscripciones**.
   - **Esperado:** Halcones FC tiene "Comprobante por revisar" y **Ver comprobante**; Tiburones FC dice "Sin comprobante".
2. Toca **Ver comprobante**.
   - **Esperado:** se abre la foto a pantalla completa, con "Antes de aprobar, revisa en tu banco o billetera que el dinero sí llegó."
3. Toca **Rechazar foto** y confirma sin escribir motivo.
   - **Esperado:** "Escribe por qué no sirve la foto: lo verá el delegado."
4. Escribe `No se lee el valor` y confirma.
   - **Esperado:** el aviso "Foto de Halcones FC rechazada. El delegado puede subir otra." y en la fila, **Foto rechazada**. La inscripción sigue en "Por aprobar".

**3.4 El delegado sube otra** (`delegado01`). Este paso prueba el reemplazo de la foto (`x-upsert`).
1. En el torneo, la franja dice "El organizador rechazó la foto de tu pago: sube otra." Toca **Pagar la inscripción**.
   - **Esperado:** "Foto rechazada" y "Motivo: No se lee el valor. Sube otra foto del pago."
2. Toca **Subir otra foto** y elige **la otra** foto.
   - **Esperado:** "Foto enviada…" y el estado **En revisión**.

**3.5 El organizador aprueba** (`admin01`)
1. Inscripciones → Halcones FC → **Ver comprobante**.
   - **Esperado:** se ve **la foto nueva**.
2. Toca **Aprobar pago**.
   - **Esperado:** "Pago de Halcones FC aprobado: la inscripción quedó aprobada." y Halcones FC pasa a **Aprobadas**.
3. Con `delegado01`: la franja del torneo ya no ofrece pagar y, en Inicio, el chip de trámite desaparece.

**3.6 Pago en persona** (`admin01`, opcional)
- Tiburones FC ("Sin comprobante") → **Aprobar**.
  - **Esperado:** pasa a Aprobadas, como siempre.
- Si prefieres repetir el recorrido A con otro delegado, **no hagas este paso** y usa `delegado02` en lugar de `delegado01`.

## 4. Recorrido B · Cerrar partidos como en un torneo real (MOV-0016)

**4.1 Semifinal empatada, definida por penales** (`arbitro01`)
1. Inicio → **Árbitro** → Halcones FC vs Tiburones FC (*PRUEBA MOV-0016*) → planilla.
   - **Esperado:** debajo de "Alineación" está la fila **Declarar W.O.** No la toques todavía.
2. **Alineación** → **Alinear a todos** en los dos equipos.
3. Anota un **Gol** a un jugador de Halcones y otro a uno de Tiburones (1–1).
4. Toca **Cerrar partido**.
   - **Esperado:** el diálogo pide la tanda: "Terminó empatado y es de eliminatoria…", con un contador (− cifra +) por equipo.
5. Deja 0–0, y luego pon 3–3.
   - **Esperado:** las dos veces, "La tanda tiene que tener un ganador." y **Cerrar partido** apagado.
6. Pon 4 para Halcones y 3 para Tiburones.
   - **Esperado:** "Gana Halcones FC en penales."
7. Toca **Cerrar partido**.
   - **Esperado:** "Partido cerrado." El tablero muestra **1 – 1** y debajo **(4–3 pen.)**.
8. Vuelve a Árbitro.
   - **Esperado:** la semifinal muestra "(4) 1" en tinta para Halcones y "(3) 1" en gris para Tiburones.

**4.2 La final se llena sola y se declara W.O.** (`arbitro01`)
1. La final ahora dice **Halcones FC vs Cóndores FC**. Abre su planilla y toca **Declarar W.O.**
2. En "¿Qué equipo se presentó?", sin elegir equipo, el botón **Declarar W.O.** está apagado. Elige **Cóndores FC** y confirma.
   - **Esperado:** "Partido cerrado por W.O.", el tablero 0 – 3 con el chip **W.O.** y la planilla de solo lectura.

**4.3 El organizador revisa y reabre** (`admin01`)
1. Creador → *PRUEBA MOV-0016* → **Partidos**. Tocar un partido cerrado abre directo su planilla.
   - **Esperado:** la semifinal dice **1–1 (4–3 pen.)**, la de Cóndores **Descansa** y la final **W.O.**
2. Abre la final → **Reabrir partido**.
   - **Esperado:** el diálogo dice "Vuelve a programado: se borra el 3–0 del W.O.…". Al reabrir, el partido queda programado, editable y 0 – 0.
3. *(Opcional, prueba que reabrir corrige el cuadro)* Abre la semifinal → **Reabrir partido** → **Cerrar partido** con penales **2–4**.
   - **Esperado:** la final pasa a ser **Tiburones FC** vs Cóndores FC.

**4.4 El detalle público** (`delegado03`, Cóndores FC)
- Inicio → Mis equipos → Cóndores FC · *PRUEBA MOV-0016* → pestaña **Partidos**.
  - **Esperado:** la semifinal con "(4)" y "(3)" junto a las cifras, la de Cóndores con el chip **Descansa** y la final con su estado.

## 5. Lo que ya verificó Claude (30-nov)

- **Supabase Storage de DesafioSportsDev**, con un archivo temporal que después se borró, subiendo igual que la app (PUT a la URL firmada, sin `apikey` ni token):
  - subir → 200;
  - reemplazar la foto en la misma clave con la firma `x-upsert` (backend 0032) → 200, y la descarga devuelve la nueva;
  - sin `x-upsert` (como era antes) Supabase ni firma la subida: `409 KeyAlreadyExists`.

  Por eso el paso 3.4 debería funcionar en cuanto Render tenga la 0032. Al bucket no hay que cambiarle nada: es privado, admite hasta 5 MB y JPEG, PNG o PDF.
- **El backend completo** (0031 + 0032): 216 pruebas en verde y el jar se arma con el comando del Dockerfile.
- **La app:** 498 pruebas en verde y `assembleDebug` OK.
- **Falta:** la prueba de punta a punta contra Render (subir → rechazar → subir otra → aprobar, con `delegado04` / Pumas FC). Claude la corre cuando Render tenga la versión nueva; pídeselo.

## 6. Capturas para las specs

PowerShell daña los binarios con `>`, así que la captura se toma en el teléfono y después se copia:

```powershell
$adb = "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe"
& $adb shell screencap -p /sdcard/captura.png
& $adb pull /sdcard/captura.png docs\specs\evidencias\MOV-0017\pago-claro.png
```

- **Tema oscuro:** `& $adb shell cmd uimode night yes`. Vuelve con `no`.
- **Letra al 130 %:** `& $adb shell settings put system font_scale 1.3`. Vuelve con `1.0`.

Capturas mínimas:
- MOV-0017: *Pago de la inscripción*, *Datos de pago* y el visor del comprobante;
- MOV-0016: el diálogo de penales, el tablero con "(4–3 pen.)" y el diálogo del W.O.

Cada una en claro y en oscuro, y una con letra al 130 %.

## 7. Si algo falla

| Síntoma | Qué pasa |
|---|---|
| Al cerrar el 1–1 de la semifinal **no** aparece el diálogo de penales, en Inscripciones no sale "Ver comprobante" o la segunda foto falla | Render sigue con la versión anterior: ver el paso 1.5 (*Manual Deploy*). |
| La primera acción tarda o falla "sin conexión" | Render estaba dormido: espera un minuto y repite. |
| "Storage no configurado…" al subir | A Render le falta `SUPABASE_SECRET_KEY`: lo revisa el compañero que despliega. |
| "No pudimos subir la foto…" solo en el paso 3.4 | Supabase no aceptó reemplazar la foto. Avísale a Claude con la hora. |
| Al cerrar la semifinal sale el aviso "anota cómo quedó la tanda de penales" en vez del diálogo | Render ya está al día, pero el APK es viejo: recompila después de `git pull`. |
| "Este partido todavía no tiene sus dos equipos…" en la final | Es lo esperado mientras la semifinal no esté cerrada. |

**Al terminar:** dile a Claude "MOV-0016 y MOV-0017 verificadas" (o qué falló). Así pasan a `hecha` y se guardan las capturas.
