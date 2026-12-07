# Dame la Vida · tablero de Irvin

*Fake it till you make it.* Kanban y calendario para **desarrollo profesional** y **vida**, hecho a partir del tablero de Creativity del SCD CDMX 2026.
Los datos viven en un Google Sheet; el tablero corre en Vercel.

```
Navegador ──► Vercel /api/board ──► Apps Script (/exec) ──► Google Sheets
 index.html    agrega API_SECRET      valida la clave         pestaña "Tareas"
               valida TEAM_CODE
```

La URL de Apps Script, la clave y tu número **nunca están en este repo**.

## Cómo está organizado

| Ámbito   | Materias / categorías | Tipos | Escuela / plataforma (hasta 2) | IDs |
|----------|-----------------------|-------|--------------------------------|-----|
| Desarrollo profesional (DP) | Algoritmos y Estructura de Datos · Programación para Ciencia de Datos · Introducción a la Ciencia de Datos · Ética y Legalidad · Matemáticas · Inglés · Nube · Framework · UX/UI · Python · C · FrontEnd · BackEnd | Tarea · Práctica · Estudio · Curso · Workshop · Certificación · Evento · Recordatorio · Examen · Nota | ESCOM · EBAC · Google · AWS · Oracle · FinOps · Udemy · Domestika · Código Facilito · Platzi · DataCamp | `DP-001` |
| Personal | IMSS · Salud · Jandy · Familia · Pagos | Recordatorio · Evento · Cita · Encargo | — | `PER-001` |

Cada asignación lleva **ámbito + materia + tipo + urgencia** (Urgente / Importante / Normal), hasta dos escuelas o plataformas, fecha límite, hora y fecha de inicio opcionales.
Ejemplo: *Certificación* de *Nube* en *AWS + Código Facilito*, *Urgente*, para el 10 de diciembre.

Las listas se cambian en `apps-script/Code.gs` (constante `AMBITOS`) y el tablero las toma solas.

## 1 · Google Sheet + Apps Script

1. Abre el Google Sheet **«Tablero personal · Irvin»** (ya tiene todas las pestañas con encabezados y menús) → **Extensiones → Apps Script**.
2. Reemplaza `Código.gs` con `apps-script/Code.gs`.
3. (Solo si partes de un Sheet vacío) ejecuta **`crearHoja`** (▶) para crear las pestañas.
4. Ejecuta **`generarSecreto`** → copia el `API_SECRET` del registro de ejecución.
5. **⚙️ Configuración del proyecto → Propiedades de la secuencia de comandos → Agregar**:
   - `MI_WHATSAPP` = tu número a 10 dígitos (el botón «Mandármelo por WhatsApp» lo usa).
6. **Implementar → Nueva implementación → Aplicación web** · Ejecutar como: **Yo** · Acceso: **Cualquier persona** → copia la URL `/exec`.

## 2 · Vercel

Importa el repo (Framework: **Other**, sin build) y agrega:

| Variable          | Valor                                   |
|-------------------|-----------------------------------------|
| `APPS_SCRIPT_URL` | La URL `/exec`                          |
| `API_SECRET`      | La clave de `generarSecreto()`          |
| `TEAM_CODE`       | Tu código de acceso (lo pide una vez)   |

Al pegar el `Code.gs` nuevo, Apps Script pedirá permiso de **Drive** (para las capturas de los cortes). Acéptalo y publica una nueva versión.

Si cambias `Code.gs`: **Implementar → Gestionar implementaciones → ✏️ → Nueva versión** (la URL no cambia).

## La hoja

- **Tareas**: ID · Ámbito · Categoría · Tipo · Tarea · Descripción · Responsable · Estado · Prioridad · Fecha · Hora · Notas · Entregable · Recursos · Creado · Actualizado · Actualizado por · Inicio · Instituciones
  - **Prioridad** es la urgencia (Urgente / Importante / Normal). **Inicio** es desde cuándo arranca algo que no tiene fecha límite. **Instituciones**: hasta dos, separadas por coma (`AWS, Udemy`).
  - **Entregable**: link del resultado final (repo, notebook, documento, comprobante).
  - **Recursos**: un link por línea, `Nombre | https://…`.
  - Las columnas se ubican por el texto del encabezado: puedes reordenarlas.
- **Equipo**: Nombre · Color. Solo estás tú (Irvin).
- **Recursos**: Etiqueta · Enlace · Notas · Ámbito · Categoría. Salen en el botón **Recursos** y se precargan en cada asignación nueva del mismo ámbito y categoría. Ámbito o categoría vacíos = aplica a todo.
- **Horario**: tu horario de clases tal cual (columna `HORA` con `07:00 - 08:30` y una columna por día). El calendario reconoce la materia y el salón.
- **Fijas**: tu rutina. Actividad · Tipo · Días · Día del mes · Inicio · Fin · Desde · Hasta · Excepto · Lugar · Notas · Aviso (min antes). Sin *Inicio* = todo el día (pagos); sin *Fin* = marca (comidas, medicamento). *Día del mes* acepta números y `último` (`15, último`). Tipo `Clase` se oculta en días sin clases.
- **Plan**: bloques de estudio. ID (de la tarea) · Actividad · Días · Inicio · Fin · Desde · Hasta · Notas · Excepto (fechas en que no aplica, separadas por coma). Días acepta `Diario`, `L-V` o letras `L,M,X,J,V,S,D`. El color sale de la urgencia de la tarea ligada.
- **Calendario IPN**: Evento · Inicio · Fin · Tipo · Notas. Tipo `Clases` marca el rango en que se muestra el horario; `Descanso` y `Vacaciones` ocultan las clases ese día.
- **Hechos**: se crea sola cuando marcas la primera cosa. Clave · Fecha · Marcado en. Cada fila es una ocurrencia marcada como hecha (una clase, bloque de estudio o actividad fija de un día concreto). Si borras una fila, esa marca desaparece.
- **Temario**: módulos de un curso. Camino (ID de la asignación, ej. `DP-007`) · Bloque · Módulo · Lecciones · Fecha meta · Hecho · Notas. Cada módulo es un hito del camino de esa asignación y se marca desde Progreso (o con la casilla).
- **Caminos**: hábitos y pagos que se miden en el tiempo. ID · Título · Tipo (`hábito` o `pago`) · Actividad (Fijas) (nombre exacto de la actividad de la pestaña Fijas) · Desde · Hasta · Meta · Meta fecha · Color · Notas. Ej.: medicina hasta el estudio molecular, deuda con Jandy (un hito por pago), ejercicio, lectura.
- **Cortes**: se llena sola desde el botón *Agregar corte*. Camino · Fecha · Nota · Link · Imagen (ID del archivo en Drive).
- **Plan UX EBAC**: módulos del curso con su fecha meta y una casilla de Hecho (solo vive en la hoja).

## Funciones

- **Escuela / Personal**: el selector de arriba cambia de tablero; se recuerda en tu navegador.
- **Filtros plegables** por materia, tipo, escuela/plataforma y urgencia, más buscador.
- **Calendario** (Mes / Semana / Día): clases y deporte en azul, comidas como marcas verdes, rutina, pagos, bloques del Plan (color por urgencia: rojo, ámbar, verde), fechas límite y calendario IPN. Toca una clase, actividad fija o bloque de estudio para abrir su ventanita con detalles, WhatsApp, Google Calendar y el botón **Marcar como hecha**. Lo ya pasado del día se ve más tenue. Lo hecho tiene ✓ verde; lo que ya pasó sin marcarse queda con un bullet rojo. Las asignaciones en Doing muestran una barra de progreso (hechas / totales, % transcurrido y % completado).
- **Progreso**: botón junto a Tablero y Calendario. Cada camino es una carretera con hitos: el **Semestre** (tareas, exámenes y fechas del IPN), una por **materia**, una por **curso o certificación** (módulos del Temario y cortes), y los **hábitos y pagos** de la pestaña Caminos (medicina mes a mes hasta tu estudio de julio, Jandy por pago, ejercicio, lectura). Muestra % recorrido (tiempo) y % hecho. Se filtra por tipo o se elige un camino para verlo solo.
- **Corte semanal**: los domingos aparece un aviso; *Agregar corte* guarda una nota, un link y/o una captura de pantalla como evidencia dentro del camino. Las capturas se reducen en el navegador y se guardan en tu Drive, carpeta «Dame la Vida · Evidencias», con enlace de solo lectura para quien lo tenga (no aparece en búsquedas).
- **Reloj** con la hora de Ciudad de México en el encabezado.
- **Próximo pendiente** con días restantes y conteo de vencidas.
- **Google Calendar**: con fecha, botón para agregarla (con hora si la pusiste) y `.ics` para otros calendarios, con recordatorio un día antes (y una hora antes si tiene hora).
- **Mandármelo por WhatsApp**: abre tu chat contigo mismo con todo el detalle y el link a la asignación. También aparece al crear una nueva.
- **Link directo**: `https://…vercel.app/#ESC-003` abre esa asignación.

## Recordatorios a lo largo del día

El Apps Script revisa cada 5 minutos qué empieza pronto y te manda un mensaje:

- **Al despertar**: el resumen del día (pagos, fechas límite, vencidas, clases y plan de estudio).
- **Clases**: 10 min antes, para salir a tiempo.
- **Actividades fijas**: según la columna *Aviso (min antes)* de la pestaña Fijas (vacía = sin aviso).
- **Bloques del Plan**: al empezar. **Tareas con hora**: 1 h antes.
- Lo que cae a la misma hora llega en un solo mensaje.

Canales (propiedades del script):

| Propiedad | Para qué |
|-----------|----------|
| `FORMSPREE_ENDPOINT` | Tu formulario, ej. `https://formspree.io/f/xxxx`. En Formspree activa el plugin **WhatsApp** en la pestaña *Workflow* del formulario. |
| `FORMSPREE_LIMITE` | Envíos al mes antes de pausar Formspree. Por defecto 50 (plan gratis). Súbelo si tienes un plan de pago. |
| `CALLMEBOT_APIKEY` | Opcional y gratis. Se usa si no hay Formspree o si ya se acabó el cupo del mes. |
| `AVISOS_WHATSAPP` | Opcional. `todo` manda todos los avisos; `resumen` solo el de la mañana y las citas con hora. Si la sincronización con Google Calendar está activa, por defecto es `resumen`. |

Sin Google Calendar, un día normal son unos 15 mensajes (unos 450 al mes): el plan gratis de Formspree (50) no alcanza, así que conviene CallMeBot como respaldo o un plan de pago. Con la sincronización activa (siguiente sección) solo llegan el resumen de la mañana y las citas con hora: unos 35 al mes.

## Google Calendar (calendario «Dame la Vida»)

Un calendario aparte, creado en tu cuenta, que se mantiene igual a la hoja: clases del Horario, rutina de Fijas, bloques del Plan, fechas límite de las asignaciones y calendario del IPN. Tu calendario personal no se toca; si algo sale mal, borras «Dame la Vida» y listo.

1. Pega el `Code.gs` nuevo y publica una **nueva versión** (Implementar → Gestionar implementaciones → ✏️).
2. Ejecuta **`simularSincronizacion`** (acepta los permisos de Calendar). Solo cuenta qué crearía, no toca nada.
3. Ejecuta **`instalarSincronizacion`**: crea el calendario, hace la primera carga y deja una sincronización diaria (≈5 a.m.).
4. En el celular, abre Google Calendar y revisa que «Dame la Vida» esté activo y con notificaciones.

Recordatorios (minutos antes; se cambian en `CAL_AVISOS`):

| Qué | Aviso |
|-----|-------|
| Clases, deporte, traslados, estudio (Plan) | 15 min antes |
| Medicamento | 15 min antes y a la hora |
| Comidas, despertar, leer | A la hora (Dormir no avisa: su columna *Aviso* está vacía) |
| Pagos, fechas límite, calendario IPN | Un día antes a las 9:00 |
| Citas, exámenes y tareas con hora | Un día antes y 1 h antes |

Colores: clases y deporte en azul, comidas en verde claro, medicamento en morado, pagos en amarillo y las asignaciones por urgencia (rojo, naranja, verde).

- **La hoja manda.** Cada día se corrige solo, y unos 2 min después de guardar, mover o borrar una asignación en el tablero. Para forzarlo: `sincronizarCalendario`. Cambios en Plan, Fijas u Horario tardan hasta el día siguiente o hasta que lo ejecutes.
- **Qué se crea.** Repeticiones hasta 3 meses adelante (las que no tienen fin quedan abiertas) y los pagos mes a mes. Los días sin clases, descansos y excepciones se respetan. No se crean eventos de antes de la primera corrida.
- **Pestaña «Sync Calendario»**: se crea sola y guarda qué eventos son del script. No la borres ni la edites; si la borras, se vuelven a crear los eventos y quedarían duplicados.
- **Funciones:** `simularSincronizacion` · `sincronizarCalendario` · `instalarSincronizacion` · `quitarSincronizacion` (apaga; el calendario se queda) · `borrarCalendario` (borra «Dame la Vida» completo).
- Si la primera carga tarda más de ~4 min, sigue sola en otra corrida.

Funciones (▶ en el editor): **`probarRecordatorio`** manda un mensaje de prueba, **`verAvisosDeHoy`** lista en el registro lo que te llegaría hoy, **`instalarRecordatorios`** los activa y **`quitarRecordatorios`** los apaga.

## App de Android

La carpeta `android/` es una app (Samsung o cualquier Android 11+) que abre este mismo tablero y además **programa avisos en el celular**: suenan y salen como ventana emergente aunque la app esté cerrada o el cel bloqueado.

- **Pomodoro**: «Enfócate» y «Descanso» en cada cambio de 25/5, con los mismos tonos del tablero (subiendo = enfoque, bajando = descanso). Por defecto solo en bloques de estudio (pestaña Plan); se cambia a todos los bloques o se apaga en la vista Pomodoro.
- **Clases** 10 min antes, **Fijas** según su columna *Aviso (min antes)*, **tareas con hora** 1 h antes. Lo que cae a la misma hora llega junto.
- Al abrir la app (o volver a ella) lee la hoja y reprograma los próximos 14 días. Sobrevive a reinicios del cel.
- «Con el cel en silencio → Pomodoro suena igual» usa el volumen de alarma.

**Instalar**: cada cambio en `android/` compila la APK en GitHub Actions y la publica en *Releases → apk* (`DameLaVida.apk`). Ábrela desde el celular, permite «Instalar apps desconocidas» para el navegador y, la primera vez, escribe la dirección del tablero (la de Vercel). Después: permitir notificaciones y, en *Ajustes del cel* (vista Pomodoro), poner la batería **sin restricciones**.

**Firma**: el secreto del repo `ANDROID_KEYSTORE` (el `.jks` en base64) hace que todas las APK lleven la misma firma, así cada versión se instala encima. Sin él, cada compilación sale con una firma distinta y hay que desinstalar antes de actualizar.

## Desarrollo local

```bash
npm i -g vercel
cp .env.example .env.local
vercel dev
```

Si abres `index.html` sin backend entra en **modo demo** con datos de ejemplo.

## 👨‍💻 Autor

**Irving Soriano** — Estudiante de la Licenciatura en Ciencia de Datos en la Escuela Superior de Cómputo (ESCOM) del IPN.

* **GitHub**: [Mind0T](https://github.com/Mind0T)
* **LinkedIn**: [Irving Soriano](https://www.linkedin.com/in/irving-soriano)
