# Recetario

**English** · Android app to save, search and import recipes, with a baker's-percentage **dough calculator** (pizza first: Neapolitan, New York, teglia, pan pizza; also bread, focaccia, fresh pasta), unit converter, serving scaler, multiple timers, shopping list, cooking mode and reference tables. Everything is metric; cups, spoons, ounces and °F exist only to be converted. Works offline, no accounts, with exportable backups.

**Español** · App Android para guardar, buscar e importar recetas, con **calculadora de masas** en porcentajes de panadero (sobre todo pizza: napolitana, New York, teglia, al molde; también pan, focaccia, pasta fresca), conversor de unidades, escalado de porciones, temporizadores, lista de compras, modo cocina y tablas de referencia. Todo en sistema métrico; tazas, cucharadas, onzas y °F solo existen para convertirlas. Sin conexión, sin cuentas, con respaldos exportables.

## What it does / Qué hace

- Add recipes by writing, dictating, pasting text, links, photos, PDFs or files (Paprika, Mealie, Cooklang, Markdown). · Agregar recetas escribiendo, dictando, pegando texto, links, fotos, PDF o archivos.
- Suggestions for today, cooking diary, collections, week plan, pantry, several dishes in one schedule. · Propuestas para hoy, diario, colecciones, semana, despensa y varios platos en un horario.
- Dough by diameter or weight, in steps of 0.1. · Masas por diámetro o peso, de a 0,1.
- Home screen widget and quick settings tile. · Widget y botón de ajustes rápidos.

## What uses the network / Qué usa internet

Your recipes stay on the phone. The app connects only for this: · Tus recetas quedan en el teléfono. La app se conecta solo para esto:

- **Links**: opens the page you ask it to import. · Abre la página que le pides importar.
- **Photo reader**: Google Play downloads the text reader once; reading happens on the phone and its usage statistics are cut off in the manifest. · Google Play baja el lector una vez; la lectura ocurre en el teléfono y sus estadísticas de uso están cortadas en el manifest.
- **Dictation**: uses the phone's own speech service, which may be online. · Usa el servicio de voz del teléfono, que puede ser en línea.
- **Haiku assistant** (off by default): only with your own Anthropic key and only when you tap. The key is encrypted on the phone and left out of backups. · Apagado de fábrica: solo con tu propia key de Anthropic y solo cuando lo tocas. La key queda cifrada en el teléfono y fuera de los respaldos.

Download the signed APK from [Releases](https://github.com/KbzonZito/recipe_manager/releases). Decisions, architecture and phases: [PLAN.md](PLAN.md) (Spanish).

Stack: Kotlin · Jetpack Compose · Material 3 · Room · DataStore · WorkManager.

License: [GPL-3.0-or-later](LICENSE).
