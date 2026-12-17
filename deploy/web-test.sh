#!/usr/bin/env bash
# Saytning haqiqiy Caddyfile'ini xxc-front/dist bilan vaqtinchalik konteynerda sinaydi.
# Backend ishlamaydi, shuning uchun 502 = "so'rov backendga to'g'ri uzatildi". Docker kerak; CI har safar yuritadi.
set -euo pipefail
cd "$(dirname "$0")/../xxc-front"
[ -f dist/index.html ] || { echo "Avval saytni yig'ing: cd xxc-front && npm ci && npm run build"; exit 1; }

NAME="xxc-web-test-$$"
PORT="${PORT:-18000}"
URL="http://127.0.0.1:$PORT"
trap 'docker rm -f "$NAME" >/dev/null 2>&1 || true' EXIT
docker run -d --name "$NAME" -p "127.0.0.1:$PORT:8000" --add-host backend:127.0.0.1 \
  -v "$PWD/Caddyfile:/etc/caddy/Caddyfile:ro" -v "$PWD/dist:/srv:ro" caddy:2-alpine >/dev/null
for _ in $(seq 1 30); do curl -s -o /dev/null "$URL/" && break; sleep 1; done

failed=0
check() { # izoh, kutilgan, olingan
  if [ "$2" = "$3" ]; then echo "ok    $1"; else echo "XATO  $1: kutilgan '$2', olingan '$3'"; failed=1; fi
}
code() { local path="$1"; shift; curl -s --max-time 10 -o /dev/null -w '%{http_code}' "$@" "$URL$path" || true; }
header() { curl -s --max-time 10 -o /dev/null -D - "$URL$2" | tr -d '\r' | awk -F': ' -v h="$1" 'tolower($1) == h { print $2 }'; }

for path in / /products /portfolio /about /certificates /contact /favicon.svg /og.jpg /resources/founders.jpg; do
  check "sayt $path" 200 "$(code "$path")"
done
check "katalog backendga" 502 "$(code '/api/v1/products?size=12')"
check "bitta mahsulot backendga" 502 "$(code /api/v1/products/1)"
check "tanlangan ishlar backendga" 502 "$(code /api/v1/portfolio/featured)"
check "yutuqlar backendga" 502 "$(code '/api/v1/certificates?type=AWARD')"
check "yuklangan surat backendga" 502 "$(code /media/products/x.jpg)"
check "murojaat backendga" 502 "$(code /api/v1/contacts -X POST -d x)"
check "murojaatlar ro'yxati yopiq" 404 "$(code /api/v1/contacts)"
check "admin kirishi yopiq" 404 "$(code /api/v1/auth/login -X POST -d x)"
check "statistika yopiq" 404 "$(code /api/v1/stats)"
check "o'chirish yopiq" 404 "$(code /api/v1/products/1 -X DELETE)"

js="$(curl -s "$URL/" | grep -o '/assets/[^"]*\.js' | head -1)"
check "skript" 200 "$(code "$js")"
check "hashli fayl keshlanadi" "public, max-age=31536000, immutable" "$(header cache-control "$js")"
check "sahifa har safar tekshiriladi" no-cache "$(header cache-control /products)"
check "yo'q skript 404" 404 "$(code /assets/yoq.js)"
check "404 keshlanmaydi" no-store "$(header cache-control /assets/yoq.js)"
check "yo'q surat 404" 404 "$(code /resources/yoq.jpg)"
check "CSP bor" 1 "$(header content-security-policy / | grep -c "default-src 'none'" || true)"

[ "$failed" = 0 ] || { docker logs "$NAME" 2>&1 | tail -30; exit 1; }
