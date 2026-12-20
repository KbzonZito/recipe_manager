# Recetario: hoja de ruta

> Estado: **fases 0–14 implementadas en una primera versión (0.1.0)** · Creado: 2026-12-20 · Actualizado: 2026-12-20
>
> Probado en el emulador (teléfono, claro/oscuro, EN/ES): calculadora, cronograma, importación por texto con conversión a métrico y °F → °C, escalado, lista de compras, temporizadores con alarma, conversor y tablas. 43 tests de `core`.
>
> Pendiente antes de la 1.0: vista lista + detalle en tablet (fase 14), batería de HTML guardado de 15–20 sitios (fase 8), prueba de temporizadores en One UI (fase 9), restauración de respaldo en otro equipo (fase 13), revisión con TalkBack (fase 14) y los criterios de uso real de abajo.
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
| Nombre | ⏳ Pendiente. Propuestas: **Mise** (de *mise en place*), **Hornada**, **Recetario**. "Recetario" es el nombre de trabajo. |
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

## Criterios para la 1.0

- Dos semanas de uso real: al menos 20 recetas propias guardadas, 10 importadas de sitios distintos y 5 pizzadas hechas con la calculadora.
- La calculadora da lo mismo (±1 g) que tus planillas o recetas de referencia en napolitana, NY, teglia y focaccia.
- Un respaldo exportado en el teléfono se restaura completo en la tablet.
- Cero pérdidas de datos y cero temporizadores que no sonaron.

## Ideas para después de la 1.0

- Planificador semanal de comidas que alimenta la lista de compras.
- Leer una receta desde una foto (de un libro o una tarjeta) con reconocimiento de texto en el equipo (ML Kit).
- Widget de temporizadores y de "receta del día"; atajos del ícono.
- Información nutricional aproximada.
- Exportar recetas como `.md` a la bóveda de Obsidian.

## Preguntas abiertas

- ⏳ Nombre de la app.
- 🔬 Fuentes para densidades, levadura vs. tiempo/temperatura y temperaturas internas: se eligen y anotan en las fases 1, 6 y 12.
- ¿Tienes planillas o recetas de masa que ya uses? Sirven como casos de prueba de la Fase 5.
