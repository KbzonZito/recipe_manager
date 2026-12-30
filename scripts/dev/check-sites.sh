#!/usr/bin/env bash
# Prueba el importador con recetas reales: baja las páginas a una carpeta temporal y muestra
# qué entendió de cada una. Las páginas son de sus sitios: no se guardan en el repo.
#
#   scripts/dev/check-sites.sh            # la lista de abajo
#   scripts/dev/check-sites.sh URL…       # solo esas
set -euo pipefail
cd "$(dirname "$0")/../.."
source scripts/env.sh
SITES=(
  https://www.directoalpaladar.com/postres/sorbete-de-mandarina-receta
  https://www.gourmet.cl/recetas/kuchen-o-tarta-de-frutilla/
  https://www.gourmet.cl/recetas/atun-con-risotto-de-pesto/
  https://www.paulinacocina.net/lomo-de-cerdo/44769
  https://www.paulinacocina.net/manzanas-asadas-en-freidora-de-aire/44871
  https://www.pequerecetas.com/receta/bizcocho-de-yogur/
  https://www.hogarmania.com/cocina/recetas/postres/bizcocho-yogur-8698.html
  https://www.hogarmania.com/cocina/recetas/sopas-cremas/crema-calabaza-thermomix-receta-facil.html
  https://www.annarecetasfaciles.com/berenjena-rebozada-con-salsa-de-yogur.html
  https://www.annarecetasfaciles.com/canapes-con-queso-philadelphia-2.html
  https://www.bbcgoodfood.com/recipes/classic-lasagne
  https://www.kingarthurbaking.com/recipes/northern-lights-iced-sugar-cookies-recipe
  https://www.recipetineats.com/spicy-chilli-prawn-pasta/
  https://minimalistbaker.com/fudgy-sweet-potato-brownies-v-gf/
  https://www.jamieoliver.com/recipes/chicken/chicken-and-veg-pie/
  https://www.loveandlemons.com/banana-bread/
  https://www.recetasgratis.net/receta-de-pan-amasado-chileno-75107.html
)
[ $# -gt 0 ] && SITES=("$@")
UA="Mozilla/5.0 (Linux; Android 15; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/132.0 Mobile Safari/537.36"
DIR=$(mktemp -d)
i=10
for u in "${SITES[@]}"; do
  i=$((i + 1))
  (
    code=$(curl -sL -m 25 -A "$UA" -H 'Accept-Language: es,en;q=0.8' -o "$DIR/$i.tmp" -w '%{http_code}' "$u" || true)
    if [ "$code" = 200 ]; then mv "$DIR/$i.tmp" "$DIR/$i.html"; echo "$u" > "$DIR/$i.url"; else echo "NO BAJA ($code)  $u"; fi
  ) &
done
wait
RECIPE_PAGES="$DIR" ./gradlew -q :core:test --rerun --no-configuration-cache --tests '*ImporterTest.realSites'
cat "$DIR/report.txt"
echo; echo "Páginas en $DIR"
