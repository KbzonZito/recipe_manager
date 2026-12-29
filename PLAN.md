# Recetario: hoja de ruta

> Estado: **0.1.0 publicada (fases 0–14); 0.2.0 publicada (fases 15–18); 0.3.0 publicada (fases 19–20); 0.4.0 publicada (fases 21–25)** · Creado: 2026-12-20 · Actualizado: 2026-12-29
>
> **Lo que sigue**: probar Haiku con una key propia y 20 recetas reales (fase 23), y los criterios de la 1.0.
>
> Probado en el emulador (teléfono, claro/oscuro, EN/ES): calculadora, cronograma, importación por texto con conversión a métrico y °F → °C, escalado, lista de compras, temporizadores con alarma, conversor y tablas. 88 tests entre `core` y la app.
>
> Hecho el 2026-12-29: importador probado con 17 recetas reales de 13 sitios ES/EN, todas completas (`scripts/dev/check-sites.sh`; seis sitios más rechazan descargas automáticas y ahí se pega el texto), y revisión de nombres y tamaños táctiles de cada pantalla.
>
> Pendiente antes de la 1.0, porque necesita tus equipos: temporizadores en One UI (fase 9), restaurar un respaldo del teléfono en la tablet (fase 13), escuchar la app con TalkBack (fase 14) y los criterios de uso real de abajo.
>
> App Android para guardar, buscar e importar recetas, con una **calculadora de masas** pensada sobre todo para pizza (y pan, focaccia, pasta…), conversor de unidades, escalado de porciones, temporizadores, lista de compras, modo cocina y tablas de referencia. **Todo en sistema métrico**; las cucharadas, tazas, onzas y °F solo existen para convertirlas.

Niveles de pensamiento (esfuerzo sugerido para Claude):
🟢 mecánico (bajo) · 🟡 decisiones locales (medio) · 🟠 diseño con consecuencias (alto) · 🔴 difícil de revertir (máximo + modo plan)
🔬 = dato a verificar contra una fuente antes de darlo por bueno.

## Decisiones tomadas

| Tema | Decisión |
| --- | --- |
| Plataforma | Android nativo: Kotlin 2.5 + Jetpack Compose (BOM 2026.12) + Material 3, Navigation 3, Room (KSP), DataStore, WorkManager. AGP 9.5. Sin WebView. Mismo stack que Doable e Inkvault. |
| Dispositivos | S24 Ultra (principal, una mano) y Tab S9 (diseño adaptable a pantalla ancha: lista + detalle lado a lado). minSdk 31 (color dinámico, FTS sin tildes), target 36, compile 37.1. |
| Búsqueda | En **tus recetas** (texto completo sin tildes, ingredientes, etiquetas, tiempos) + **importar desde URL** (pegar link o "Compartir" desde el navegador). Sin catálogo online. |
| Guardado | **Local** (Room) + **respaldo** exportable/importable (`.zip` con JSON versionado + fotos) en la carpeta que elijas, con respaldo automático opcional. Sin cuentas ni servidores. |
| Unidades | Se guarda siempre en métrico: **g**, **ml**, **unidades** (huevo, diente de ajo) y cualitativas (pizca, a gusto). Volumen a peso solo cuando se conoce la densidad del ingrediente. Temperaturas en °C. |
| Extras | Escalar porciones/moldes, temporizadores múltiples, lista de compras, modo cocina y tablas (horno, temperaturas internas, sustituciones). |
| Idiomas | Inglés (por defecto) y español. Idioma por app (Android 13+) y selector en Ajustes. El parser de ingredientes entiende ambos. |
| Tema | Claro, oscuro y "seguir al sistema"; color dinámico (Material You) o un color semilla a elección. |
| Firma | La misma clave de Bookloft: `~/.config/biblioteca/release.p12`, alias `biblioteca`. Se copia `scripts/setup-signing.sh` de Doable y se corre con este repo como argumento. |
| appId | `dev.martinvergara.recetas`, fijo aunque cambie el nombre. La versión de desarrollo es `….recetas.debug` y convive con la instalada. |
| Repo | `KbzonZito/recipe_manager`, **público con GPL-3.0** (decidido el 2026-12-20), APK firmado en GitHub Releases por tags, como tus otras apps. |
| Nombre | **Recetario** (decidido el 2026-12-20). |
| Pruebas | Emuladores del Mac ("Telefono" y "Tablet") y luego APK en tus equipos. Commits locales → tú confirmas → push/release. |

## Módulos de la app

### 1. Recetas

- **Campos:** título, fotos (varias, la primera es portada), descripción, porciones o rendimiento ("2 pizzas de 30 cm", "1 molde de 24 cm"), tiempos (preparación, cocción, reposo/fermentación), ingredientes por secciones ("Masa", "Salsa"), pasos por secciones, etiquetas, fuente (URL y nombre), notas, valoración, favorita, veces cocinada y última vez.
- **Ingrediente:** cantidad (o rango "2–3"), unidad métrica, nombre, nota ("en cubos") y el texto original. Se enlaza a un catálogo de ingredientes (densidad, peso por unidad, pasillo del súper) cuando hay coincidencia.
- **Entrada rápida:** pegar o escribir los ingredientes como texto libre ("200 g harina 00", "2 cdas de aceite de oliva", "1 taza de leche") y el parser los separa; muestra en vivo cómo los entendió y lo que convirtió.
- **Pasos:** las duraciones se detectan ("hornear 10–12 min", "reposar 2 h") y se vuelven chips que lanzan un temporizador.
- **Masa vinculada:** una receta puede usar una fórmula de la calculadora de masas como componente; al escalar la receta se escala la masa.
- **Fotos:** selector de fotos del sistema (sin permisos) o cámara; se guardan comprimidas (WebP) en el almacenamiento interno.
- **Compartir:** como texto o Markdown.

### 2. Búsqueda

- Barra de búsqueda **abajo** (una mano). Texto completo con Room FTS4, tokenizador `unicode61` con `remove_diacritics=2` ("limon" encuentra "limón").
- Filtros como chips: etiquetas, tiempo total (≤ 15/30/60 min), favoritas, con foto, "nunca cocinadas".
- **"¿Qué cocino con lo que tengo?"**: eliges ingredientes y ordena las recetas por cuántos te faltan.
- Orden: reciente, alfabético, más cocinadas, valoración.

### 3. Importar desde URL

- Pegar link o "Compartir → Recetario" desde Chrome/Samsung Internet.
- Descarga el HTML (OkHttp) y extrae **schema.org/Recipe** en JSON-LD (incluido `@graph`, `HowToSection`/`HowToStep`, duraciones ISO 8601 `PT1H30M`, `recipeYield`, imágenes); si no hay, prueba microdata; si tampoco, ofrece "pegar el texto" y usa el mismo parser de la entrada rápida.
- Convierte todo a métrico (ver módulo 5) eligiendo la taza/cucharada según el origen (sitio de EE. UU. → taza de 240 ml; Australia → cucharada de 20 ml), con la opción de corregirlo.
- **Pantalla de revisión** antes de guardar: cada ingrediente muestra el original y el convertido, y marca lo que no se pudo convertir.
- Algunos sitios bloquean descargas automáticas: ahí se cae al modo "pegar texto", sin trucos para saltarse el bloqueo.

### 4. Calculadora de masas (el corazón de la app)

> Así quedó en la 0.1. Se simplifica en la 0.2: ver "Masas simples".

Todo en **porcentajes de panadero** (la harina total = 100 %).

- **Cuánta masa:** número de bolas × peso por bola, **o** tamaño y número de pizzas: redonda por diámetro, rectangular por medidas del molde. El peso sale del área × un factor de grosor (g/cm²) propio de cada estilo y ajustable. 🔬 Los factores iniciales se calibran contra recetas de referencia (la napolitana clásica: ~250 g para ~30–32 cm).
- **Ingredientes:** hidratación, sal, levadura, aceite, azúcar/malta, otros (leche en vez de agua, manteca, huevo), con **mezcla de harinas** (ej.: 80 % 00 + 20 % integral) y **% de merma** (lo que se queda en el bol).
- **Levadura:** fresca, seca instantánea, seca activa o masa madre, con conversión entre ellas. La cantidad se puede escribir a mano o **calcular según horas y temperatura de fermentación** (incluida la fermentación en frío en el refri). 🔬 El modelo se basa en una tabla publicada de levadura vs. tiempo y temperatura, interpolada, y se valida contra tus masas reales antes de confiar en él.
- **Prefermentos:** poolish, biga o levain, indicando el % de harina prefermentada y su hidratación; la app reparte cada ingrediente entre el prefermento y la masa final.
- **Temperatura del agua:** a partir de la temperatura deseada de la masa (TDM), con la fórmula del factor de fricción: agua = TDM × 3 − (harina + ambiente + fricción); × 4 sumando el prefermento si lo hay.
- **Cronograma:** dices a qué hora quieres hornear y propone cuándo hacer el prefermento, amasar, bolear y sacar del frío; cada etapa puede crear un temporizador o un recordatorio.
- **Resultado:** tabla en gramos (redondeo a 1 g; levadura y sal a 0,1 g), con totales, y botones para copiar, guardar como fórmula propia o vincular a una receta.
- **Estilos predefinidos** (valores iniciales 🔬, todos editables):

  | Estilo | Hidratación | Sal | Otros | Cálculo por |
  | --- | --- | --- | --- | --- |
  | Napolitana | 60–65 % | 2,5–3 % | — | bolas / diámetro |
  | New York | 60–65 % | ~2 % | aceite 2–3 %, azúcar 1–2 % | diámetro |
  | Romana en teglia / pala | 75–85 % | ~2,5 % | aceite | área del molde |
  | Al molde (Detroit, sartén) | 65–75 % | ~2 % | aceite | área del molde |
  | Focaccia | 75–85 % | ~2,5 % | aceite | área del molde |
  | Pan blanco | 65–70 % | ~2 % | — | peso total |
  | Pan de masa madre | 70–80 % | ~2 % | levain 15–25 % | peso total |
  | Pasta fresca al huevo | huevo en vez de agua | — | ~1 huevo por 100 g | porciones |
  | Masa para empanadas | — | — | grasa, leche/agua | n.º de discos |

- Tus fórmulas quedan guardadas, con historial de lo que hiciste ("12/12: 70 %, 24 h en frío, quedó perfecta") para ir afinando.

### 5. Conversiones

- **Conversor rápido** (pestaña Herramientas): cantidad + unidad + ingrediente opcional → métrico.
- Volumen → ml: cucharadita 5 ml, cucharada 15 ml (20 ml en Australia), taza 240 ml (EE. UU., configurable a 250 ml métrica), fl oz 29,57 ml, pinta, cuarto, galón.
- Peso → g: oz 28,35 g, lb 453,6 g. Longitud → cm (moldes en pulgadas). Temperatura °F → °C, y marca de gas.
- **Volumen → peso** con una tabla de densidades por ingrediente (harinas, azúcares, manteca, arroz, avena, cacao, miel, sal fina/gruesa…). 🔬 Densidades tomadas de una fuente publicada (FoodData de USDA o tablas de peso de panaderías reconocidas), con su fuente anotada en el código.
- Peso por unidad típico (huevo, diente de ajo, cebolla mediana) para listas de compras y escalado; siempre editable.
- Opción de mostrar "≈ 1 cda" junto a cantidades pequeñas, como ayuda, sin dejar de guardar en ml/g.

### 6. Escalar porciones

- Por porciones, por molde (redondo ↔ rectangular, por área) o por un ingrediente ("tengo 3 huevos" → todo lo demás se ajusta).
- Redondeos sensatos: huevos y unidades a enteros (o a medio, avisando), especias a 0,5 g, nada de "37,4 g de harina" si no aporta.
- Aviso de que los tiempos de horno no escalan linealmente.

### 7. Temporizadores

- Varios a la vez, con nombre ("Pizza 1", "Salsa"), lanzados desde los pasos, el cronograma de la masa o a mano.
- Notificación con cuenta regresiva y acciones (+1 min, pausa, parar). Suenan con la app cerrada y con el teléfono bloqueado (alarma exacta con `USE_EXACT_ALARM`, válido fuera de Play para una app con temporizador). 🟠 Revisar el comportamiento en One UI (ahorro de batería).
- Sobreviven a reinicio del teléfono y a cerrar la app.

### 8. Lista de compras

- Agregar los ingredientes de una o varias recetas (ya escaladas); suma las cantidades del mismo ingrediente con unidades compatibles (200 g + 0,5 kg = 700 g).
- Agrupada por pasillo (verdulería, lácteos, almacén…), tachar con un toque, ítems manuales, ocultar lo que "siempre tienes" (sal, aceite).
- Compartir como texto.

### 9. Modo cocina y tablas

- **Modo cocina:** pantalla siempre encendida, un paso por pantalla con letra grande, deslizar para avanzar, ingredientes de ese paso arriba del texto, temporizadores del paso en un toque, y los botones abajo.
- **Tablas:** temperaturas de horno (°C, °F, gas, ventilador ≈ −20 °C), temperaturas internas seguras de carnes, pescados y huevos 🔬 (fuente USDA/FSA anotada), sustituciones (huevo, buttermilk = leche + limón, entre levaduras, mantequilla ↔ aceite) y equivalencias de moldes.

## Diseño (tus preferencias)

- **Una mano.** Barra inferior: **Recetas · Masas · Compras · Herramientas** (conversor, temporizadores, tablas, ajustes). Botón **+** grande abajo, del lado de tu mano dominante; búsqueda abajo. Arriba solo el título.
- **Detalle de receta:** foto con transición compartida desde la lista, ingredientes y pasos con pestañas en el teléfono y lado a lado en la tablet; selector de porciones y "Empezar a cocinar" abajo.
- **Calculadora:** los valores clave (bolas, peso, hidratación, sal, levadura) con deslizadores y campos grandes; el resultado se actualiza en vivo con una animación corta de los números.
- **Animaciones con sentido:** transición de tarjeta a detalle, el + que se transforma en el editor, resortes en hojas, "atrás predictivo", el check de la lista de compras.
- **Personalizable:** tema y color, densidad (cómoda/compacta), lista o cuadrícula de recetas, mano dominante, taza de 240/250 ml, pestañas de la barra y vista de inicio.

## Arquitectura

```
core/        (Kotlin puro, JVM, muy testeado)
  units/     unidades, conversiones, densidades, catálogo de ingredientes (JSON en recursos)
  parse/     parser de ingredientes y duraciones ES/EN, ISO 8601, recipeYield
  dough/     motor de la calculadora: porcentajes, prefermentos, levadura, temperatura del agua, cronograma
  scale/     escalado por porciones/molde/ingrediente y redondeos
  shopping/  fusión de cantidades por ingrediente
  importer/  schema.org/Recipe (JSON-LD / microdata) → modelo de la app
app/
  data/      Room (recetas, ingredientes, pasos, fotos, etiquetas, fórmulas, compras, FTS), DataStore, fotos
  backup/    exportar/importar .zip, respaldo automático (WorkManager + carpeta SAF)
  net/       descarga HTML (OkHttp) + jsoup para el importador
  timers/    AlarmManager, notificaciones y acciones, reinicio
  ui/        Compose: recetas, detalle, editor, búsqueda, masas, compras, herramientas, modo cocina, ajustes, tema, i18n
```

- **Modelo de datos (Room):** `Recipe`, `IngredientLine` (receta, posición, sección, cantidad, cantidadMax, unidad, nombre, nota, texto original, refCatálogo), `Step`, `Photo`, `Tag` + `RecipeTag`, `DoughFormula` (parámetros en JSON versionado), `DoughBake` (historial), `ShoppingItem`, `RecipeFts`. Migraciones con esquema exportado y pruebas de migración desde la primera versión. 🔴
- **Respaldo:** `recetario-AAAA-MM-DD.zip` con `manifest.json` (versión de formato), `recipes.json`, `doughs.json`, `shopping.json` e `images/`. El formato es estable y versionado desde el día uno. 🔴
- **Sin red salvo para importar.** Ninguna analítica.

## Fases

| # | Fase | Nivel | Contenido |
| --- | --- | --- | --- |
| 0 | Esqueleto | 🟡 | Proyecto Gradle (`core` + `app`), tema M3 claro/oscuro/sistema + color dinámico, i18n EN/ES, Navigation 3 con barra inferior, CI de GitHub Actions (tests + lint + APK firmado), scripts (`dev.sh`, `build-apk.sh`, `release.sh`, `setup-signing.sh`) copiados de Doable. |
| 1 | Unidades y conversor | 🟠 | `core/units` con tests, catálogo inicial de ingredientes y densidades 🔬, pantalla Conversor. |
| 2 | Datos y recetas | 🔴 | Esquema Room, lista, detalle, editor (secciones, fotos, etiquetas), borrado con deshacer. |
| 3 | Parser de ingredientes | 🟠 | Entrada rápida ES/EN (fracciones "½", rangos, "a gusto"), detección de duraciones en pasos. Batería de casos reales. |
| 4 | Búsqueda | 🟡 | FTS sin tildes, filtros, orden, "¿qué cocino con lo que tengo?". |
| 5 | Calculadora de masas (base) | 🟠 | Motor en `core/dough`, estilos, bolas/diámetro/molde, mezcla de harinas, merma, guardar fórmulas, UI. |
| 6 | Fermentación y cronograma | 🟠 | Levadura por tiempo y temperatura 🔬, prefermentos, temperatura del agua, cronograma con recordatorios, historial de horneadas. |
| 7 | Escalado | 🟡 | Porciones, molde, ingrediente, redondeos, masa vinculada. |
| 8 | Importar desde URL | 🟠 | Compartir desde el navegador, JSON-LD/microdata, conversión a métrico, revisión, modo "pegar texto". Pruebas con HTML guardado de 15–20 sitios ES/EN. |
| 9 | Temporizadores | 🟠 | Múltiples, notificación con acciones, alarma exacta, reinicio, prueba en One UI. |
| 10 | Modo cocina | 🟡 | Paso a paso, pantalla encendida, temporizadores del paso. |
| 11 | Lista de compras | 🟡 | Desde recetas, fusión de cantidades, pasillos, compartir. |
| 12 | Tablas | 🟢 | Horno, temperaturas internas 🔬, sustituciones, moldes. |
| 13 | Respaldo | 🔴 | Exportar/importar `.zip`, respaldo automático semanal a una carpeta, restauración probada en otro equipo. |
| 14 | Pulido y 1.0 | 🟡 | Tablet (lista + detalle), animaciones, accesibilidad (TalkBack, contraste, tamaños táctiles), personalización, ícono, release. |

Las fases 1, 3 y 5–6 son Kotlin puro y se pueden avanzar en paralelo a la UI.

## Después de la 0.1: masas simples, estilo propio y más formas de agregar (Fases 15–25)

> Planeado el 2026-12-28. **Dirección visual elegida el mismo día: Loza enlozada**, después de comparar maquetas con Azulejo.

Qué cambia, en orden de importancia:

1. **Masas** pasa de una pantalla larga con 7 tarjetas a tres controles y el resultado a la vista.
2. La app deja el Material de fábrica y toma un **estilo propio: Loza enlozada**.
3. Se puede agregar una receta desde **una foto, un PDF, una captura, la voz o varios links**, no solo desde un link o texto.
4. **Haiku, opcional y con tu propia API key**, para leer lo que las reglas de la app no entienden.

### Masas simples

Referencia: la [calculadora de Dough Guy](https://doughguy.co/pages/dough). Se toman sus proporciones y su simpleza, no su marca ni su aspecto.

#### Las proporciones

Medidas en su página el 2026-12-28, cambiando tamaño, cantidad y grosor. Son **siempre las mismas**; el grosor solo cambia el peso del bollo.

| Ingrediente | % sobre la harina | 4 pizzas de 30 cm, normal |
| --- | --- | --- |
| Harina de fuerza (12–14 % de proteína) | 100 % | 615 g |
| Agua fría (bajo 15 °C) | 62 % | 381 g |
| Aceite de oliva | 3,3 % | 20 g |
| Sal | 2,5 % | 15 g |
| Azúcar | 2 % | 12 g |
| Levadura seca activa | 0,4 % | 2,5 g |

Sin gluten: harina sin gluten, agua 80 % y bollo ~17 % más pesado. El resto no cambia.

Peso del bollo, pasado de pulgadas a centímetros:

| Grosor | g/cm² | 25 cm | 30 cm | 35 cm | 40 cm |
| --- | --- | --- | --- | --- | --- |
| Fina | 0,315 | 155 g | 223 g | 303 g | 396 g |
| Normal | 0,370 | 182 g | 262 g | 356 g | 465 g |
| Gruesa | 0,482 | 237 g | 341 g | 464 g | 606 g |

**Dos diferencias a propósito:**

- **Nuestras sumas cierran.** En su tabla los ingredientes suman más que los bollos que anuncia: 0,8 % más en la masa normal y 11,5 % más en la sin gluten. Aquí los porcentajes son idénticos, pero la harina se calcula para que el total dé justo el peso indicado (6 pizzas de 16": 1692 g de harina en vez de 1705 g).
- **La levadura de la 0.1 se corrige.** Para 2–4 días de frío, el modelo de la 0.1 daba cerca de 0,1 % de levadura seca, porque contaba el refrigerador como una pieza lenta; la referencia usa 0,4 %. En el modo simple manda la referencia. Desde la fase 21 el modelo automático de Avanzado también se ajusta a ella (4 h a 21 °C más 72 h a 4 °C dan 0,4 % de seca activa) y la napolitana parte con 2–4 días de frío. Las fórmulas guardadas antes conservan sus gramos (`yeastModel = 1`).
- **Comprobado** (2026-12-28): 2 pizzas de 12" (30,5 cm) dan bollos de 270 g y 1,3 g de levadura seca activa, igual que la referencia. Todos los valores se ajustan de a 0,1.

#### La pantalla

```
┌──────────────────────────────┐
│  Pizza ▾                     │  tipo de masa
│         ◯  262 g             │  disco que crece con el tamaño y el grosor
│  Harina de fuerza     615 g  │
│  Agua fría            381 g  │
│  Aceite de oliva       20 g  │  ≈ 1½ cda
│  Sal                   15 g  │
│  Azúcar                12 g  │
│  Levadura seca        2,5 g  │  ≈ ¾ cdta
│  En frío 2–4 días            │
├──────────────────────────────┤
│  Tamaño   25 ──●────── 50 cm │  zona del pulgar
│  Pizzas    −   4   +         │
│  Fina  [Normal]  Gruesa      │
│  Ajustar     Hacer esta masa │
└──────────────────────────────┘
```

- Todo cabe sin desplazar en el teléfono. **Resultado arriba, controles abajo**, al revés que hoy.
- La ayuda en cucharadas aparece solo en lo que cuesta pesar (levadura, sal, azúcar, aceite). Los gramos mandan.
- **Ajustar** es una hoja con pocas cosas: agua, aceite de oliva, sal, azúcar, tipo de levadura (seca activa, instantánea, fresca), sin gluten y **Volver a la receta base**. Aceite y azúcar se pueden dejar en 0 y desaparecen de la lista.
- **¿Para cuándo?** reemplaza al cronograma: eliges "viernes 20:00" y dice cuándo amasar y cuándo sacarla del frío, con recordatorio.
- **Hacer esta masa** abre el modo cocina con los pasos y temporizadores: agua fría y levadura; harina y aceite, 2 min; azúcar y sal; amasar 10 min; reposo tapada de 1–3 h; bollos; frío 2–4 días (3 es lo ideal); temperar antes de usar.
- **Guardar** la deja como fórmula o como receta nueva.

| Masa | Controles | Proporciones |
| --- | --- | --- |
| **Pizza** (de fábrica) | Tamaño, cantidad, grosor | Las de arriba |
| **Al molde** | Largo × ancho o redondo, cantidad, grosor | Las de arriba, con más masa por cm² 🔬 |
| **Napolitana, focaccia, pan, pasta, empanadas** | Tamaño o peso y cantidad | Las de la 0.1, ya cargadas |

#### Lo avanzado no se borra

Mezcla de harinas, poolish, biga, masa madre, merma, temperatura del agua y levadura por horas pasan a **Modo avanzado**, apagado de fábrica en Ajustes. Las fórmulas y horneadas guardadas en la 0.1 se abren igual y dan los mismos gramos. Pan de masa madre vive ahí.

### Estilo propio: Loza enlozada

Hoy la app usa los colores del fondo de pantalla y las tarjetas de fábrica: podría ser cualquier app.

**La idea**: los platos, jarros y fuentes de fierro enlozado de las cocinas de campo, **blancos con el borde azul**. Cada receta es un plato; lo que se toca y lo que importa lleva borde.

**Por qué esta y no Azulejo**: es más callada, los nombres se leen grandes y la lista se recorre rápido. Lo que Azulejo resolvía mejor, las recetas sin foto, queda como tarea de la fase 19.

#### Reglas

- **Azul para todo, rojo solo para el calor**: horno, temporizadores corriendo y temperaturas. Si algo está en rojo, algo se está cocinando. Los errores usan otro color.
- **Un solo adorno: el borde.** Nada de saltaduras, brillos ni sombras de loza. Ingredientes y pasos van sobre fondo liso.
- El borde va en pocas piezas por pantalla (el plato, la tabla del resultado, el panel de abajo). Si todo tiene borde, nada resalta.
- No se pierde ninguna función de la 0.1. Material 3 sigue debajo (diálogos, campos, accesibilidad).
- Inglés y español; claro, oscuro y sistema; colores del fondo de pantalla como opción; una mano.

#### Sistema visual

| Pieza | Día | Noche |
| --- | --- | --- |
| Fondo | `#C9D7DC` | `#0F161C` |
| Loza (superficie) | `#FDFEFE` | `#1C2831` |
| Texto | `#16222E` | `#E9F0F4` |
| Texto secundario | `#465866` | `#A9B9C4` |
| Azul (botones, marca) | `#1B3F7A` | `#A5C3F0` |
| Borde | `#1B3F7A` | `#86A9DD` |
| Calor (horno, temporizadores) | `#B0361A` | `#FF9E7D` |

- **Contraste**: un test exige 4,5:1 en textos y 3:1 en bordes, en todas las paletas, de día y de noche.
- **Letra**: Alegreya Sans (OFL) en toda la app, un poco más grande que la de fábrica porque sus minúsculas son chicas. Cifras alineadas en las tablas.
- **Forma**: círculos y píldoras para lo que se toca; esquinas de 22–26 dp en paneles y hojas; borde de 3 dp.

#### Los momentos

| Momento | Cómo se ve |
| --- | --- |
| Abrir una receta | El plato crece hasta ser el encabezado; al volver, encaja en su lugar |
| Guardar una receta nueva | El plato se posa en la lista, con una vibración corta |
| Masas | El disco crece con el tamaño y engorda con el grosor |
| Temporizador corriendo | Aparece una píldora del color del calor con lo que falta |

Con las animaciones del sistema apagadas, todo cambia sin movimiento.

#### Personalización

Color del borde (azul de fábrica, otros esmaltes o el del fondo de pantalla), lista o cuadrícula, densidad, mano dominante y pestaña de inicio.

### Más formas de agregar recetas

El **+** abre una hoja con todas. Las que ya existen se mantienen: escribirla, pegar texto y un link.

| Forma | Cómo funciona | Sin IA | Con Haiku | Nivel |
| --- | --- | --- | --- | --- |
| **Foto** de un libro, cuaderno o envase | Una o varias páginas, con cámara o galería | Lee letra impresa en el teléfono y la pasa por el lector de texto actual | También letra manuscrita, columnas y páginas desordenadas | 🟠 |
| **Compartir una captura o imagen** | "Compartir → Recetario" desde cualquier app | Igual que la foto | Igual que la foto | 🟢 |
| **PDF** | Compartir o elegir el archivo, y marcar las páginas | Igual que la foto | Igual que la foto | 🟡 |
| **Redes sociales** | Compartir el link o pegar la descripción | Usa el texto si viene; si la red pide sesión, sugiere una captura | Separa la receta del resto del texto | 🟡 |
| **Dictar** | Hablas y queda escrito | Ingredientes uno por uno | La cuentas de corrido y la ordena | 🟡 |
| **Varios links** | Pegas una lista y se importan en fila | ✅ | Rescata las páginas sin datos de receta | 🟢 |
| **Por revisar** | Al compartir se guarda al tiro y la revisas después | ✅ | ✅ | 🟢 |
| **Archivo** | Markdown (Obsidian), Paprika, Mealie y Cooklang 🔬 | ✅ | — | 🟠 |
| **De una persona a otra** | Archivo `.receta` con foto, que abre directo en la app | ✅ | — | 🟡 |
| **Hacer una versión** | Copia vinculada a la original ("con menos azúcar") | ✅ | — | 🟢 |

Todas terminan en la **pantalla de revisión** que ya existe, con la foto o el texto original al lado y lo dudoso marcado.

### Funciones nuevas

| Función | Qué hace | Versión | Nivel |
| --- | --- | --- | --- |
| **¿Qué cocino hoy?** | Tres propuestas según lo que tienes, el tiempo y lo que hace rato no haces | 0.4 | 🟢 |
| **Diario** | Cada vez que cocinas: foto, nota y puntaje. El historial de masas entra aquí | 0.4 | 🟡 |
| **Leer en voz alta** | El modo cocina lee el paso, para manos con harina | 0.4 | 🟢 |
| **Colecciones** | "Asados", "Cumpleaños": una receta puede estar en varias | 0.6 | 🟡 |
| **Semana** | Recetas por día, y de ahí a la lista de compras | 0.6 | 🟠 |
| **Todo listo a las 20:30** | Junta varias recetas y ordena sus pasos hacia atrás desde la hora de comer | 0.6 | 🔴 |
| **Despensa** | Lo que siempre tienes, para compras y "¿qué cocino?" | 0.6 | 🟢 |
| **Widget y mosaico** | Temporizadores y receta del día | 0.6 | 🟡 |
| **Exportar a Obsidian** | Cada receta como `.md` en una carpeta | 0.6 | 🟢 |

### Haiku opcional

Con **tu propia API key**, como en Bookloft. La key **nunca va en el APK ni en el repo**, que es público: cualquiera podría sacarla y gastarla. Quien instale la app pone la suya o no usa la IA, y todo lo demás sigue funcionando.

**La regla: Haiku transcribe, la app calcula.** Devuelve cantidades y unidades tal como están escritas; la conversión a métrico la hace el código ya probado. Lo que no se lee queda marcado, no inventado.

| Función | Qué se manda | Nivel |
| --- | --- | --- |
| **Leer** foto, PDF, captura, dictado o página sin datos de receta | La imagen o el texto | 🟠 |
| **Traducir** una receta, guardando la original | Texto | 🟢 |
| **Ordenar** una receta mal escrita: secciones, tiempos, etiquetas | Texto | 🟢 |
| **Sustituir**: "no tengo buttermilk" o "sin lactosa", dentro de esa receta | Texto de la receta | 🟡 |
| **Crear con lo que tengo**, marcada como "sin probar" | Tus ingredientes | 🟡 |
| **¿Qué le pasó a mi masa?**: pegajosa, no subió, se rompe | La fórmula y tu nota | 🟡 |

**Costo estimado** con Haiku 5.5 (`claude-haiku-5-5`): US$ 0,10 por millón de tokens de entrada y US$ 0,50 de salida, con menos de 100 000 tokens por pedido. Precios revisados el 2026-12-28; los tokens son supuestos que hay que medir con recetas reales.

| Uso | Entrada / salida supuesta | Costo |
| --- | --- | --- |
| Una foto (1568 × 1176 px, ~2350 tokens) | 3500 / 1500 | ~US$ 0,0011 |
| Una página web sin datos de receta | 6000 / 1500 | ~US$ 0,0014 |
| Una consulta sobre una receta o masa | 2000 / 800 | ~US$ 0,0006 |
| **100 recetas desde foto** | | **~US$ 0,11** |

**Seguridad y privacidad**

- Apagado hasta que pones la key. La pegas tú en Ajustes, con un botón **Probar**, y queda cifrada con el Keystore, fuera de los respaldos.
- Nada se manda solo: cada envío parte de un toque tuyo y se ve qué sale.
- Tope mensual elegido por ti y gasto a la vista. Conviene una key aparte de la de Bookloft, con su propio límite en la consola.
- Lo que trae una página o una foto es un dato, no una orden: Haiku solo devuelve campos con formato fijo, y nada se guarda sin tu revisión.
- Sin señal, sin saldo o con una respuesta rechazada o cortada, queda el camino sin IA.

**SDK, medido el 2026-12-28**: el SDK oficial de Java (3.27.0) funciona con R8 solo agregando reglas `-dontwarn`, y deja el APK en 7,9 MB contra 5,7 MB sin él. Se llama a la API directamente (`core/ai/Haiku.kt`), que son tres pedidos.

**Falta**: la comparación con 20 recetas reales y cualquier llamada con una key de verdad. Lo probado hasta ahora son tests con respuestas simuladas y las pantallas.

**Lector de texto del teléfono**: ML Kit, en la versión que baja Google Play. Con todo lo de las fases 21–25 el APK pesa 6,8 MB. Lee en el teléfono; las estadísticas de uso que mandaría a Google quedan cortadas en el manifest.

### Fases

| # | Fase | Nivel | Contenido |
| --- | --- | --- | --- |
| 15 | Maquetas | 🟠 | ✅ Recetas, detalle, Masas y hoja del **+**, de día y de noche, en Azulejo y Loza enlozada. Elegida: Loza. |
| 16 | Motor de masas | 🟠 | ✅ Proporciones y grosores nuevos, sin gluten, levadura fija para 2–4 días, ayuda en cucharadas. Tests contra la tabla de arriba y contra fórmulas guardadas en la 0.1. |
| 17 | Base visual | 🟠 | ✅ Colores, letra, formas y borde en el tema; paso desde los ajustes actuales. Test de contraste en todas las combinaciones. |
| 18 | Pantalla Masas | 🟠 | ✅ Los tres controles, Ajustar, ¿Para cuándo?, Hacer esta masa, Modo avanzado. |
| 19 | Recetas | 🟠 | ✅ Lista de platos, un dibujo según el título y los ingredientes cuando no hay foto (`PlateDrawing`), detalle, editor, modo cocina y barra. Lista + detalle en tablet. |
| 20 | Compras, Herramientas y ajustes | 🟡 | ✅ El mismo estilo, pestaña de personalización, ícono y arranque. |
| 21 | Agregar sin IA | 🟠 | ✅ Foto, captura, PDF, dictado, varios links, Por revisar y versiones. |
| 22 | Hoy, Diario y voz | 🟡 | ✅ ¿Qué cocino hoy?, Diario y leer en voz alta. Cambia la base de datos: migración con test. |
| 23 | Haiku: base y lectura | 🟠 | Código ✅: SDK medido, key, gasto y tope. Falta comparar 20 recetas reales con el camino sin IA; si no mejora claramente, se saca. |
| 24 | Haiku: ayudas | 🟡 | ✅ Traducir, ordenar, sustituir, crear y masas. |
| 25 | Organizar y compartir | 🟠 | ✅ Colecciones, Semana, Despensa, "Todo listo a las…", archivos, `.receta`, Obsidian y widget. |

| Versión | Fases | Qué trae |
| --- | --- | --- |
| **0.2** | 15–18 | Masas simples y el estilo nuevo en esa pantalla y en los colores de toda la app |
| **0.3** | 19–20 | El estilo nuevo completo, y tablet |
| **0.4** | 21–25 | Más formas de agregar, Hoy, Diario, Haiku, organizar y compartir. Iban en tres versiones (0.4 a 0.6) y se juntaron en una |
| **1.0** | — | Los criterios de abajo, más lo pendiente de la 0.1 |

### Pendiente de decidir

- ~~Recetas sin foto~~: decidido el 2026-12-28, un dibujo simple según los ingredientes.
- ~~Pestañas~~: Hoy quedó como encabezado de Recetas, sin quinta pestaña.
- **Levadura para el mismo día o el día siguiente** 🔬: la referencia solo cubre 2–4 días. Ya se puede elegir en ¿Para cuándo?, con 5 h sin frío o 24 h en frío y la levadura del modelo por horas (0,37 % y 0,46 % de seca activa), marcada como estimación hasta probarla en tu cocina.

## Criterios para la 1.0

- Dos semanas de uso real: al menos 20 recetas propias guardadas, 10 importadas de sitios distintos y 5 pizzadas hechas con la calculadora.
- La calculadora da lo mismo (±1 g) que tus planillas o recetas de referencia en napolitana, NY, teglia y focaccia.
- Un respaldo exportado en el teléfono se restaura completo en la tablet.
- Cero pérdidas de datos y cero temporizadores que no sonaron.

## Ideas para después de la 1.0

- Información nutricional aproximada.
- Avanzar de paso por voz en el modo cocina, sin tocar el teléfono.

## Preguntas abiertas

- 🔬 Fuentes para densidades, levadura vs. tiempo/temperatura y temperaturas internas: se eligen y anotan en las fases 1, 6 y 12.
- ¿Tienes planillas o recetas de masa que ya uses? Sirven como casos de prueba de la Fase 5.
