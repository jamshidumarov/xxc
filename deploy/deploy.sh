#!/usr/bin/env bash
# Berilgan versiyani ishga tushiradi. Odatda GitHub Actions chaqiradi (.github/workflows/ci-cd.yml).
# Serverda qo'lda, /opt/xxc ichida:
#   ./deploy/deploy.sh               ishlab turgan versiya va serverda saqlangan image'lar
#   ./deploy/deploy.sh <commit-sha>  shu versiyaga o'tish (orqaga qaytarish ham shu)
#
# Stek doim xxc-*:current image'larini ishlatadi, shuning uchun oddiy `docker compose` buyruqlariga
# versiya kerak emas. Yangi versiya ishga tushmasa, oldingisi avtomatik qaytariladi.
set -euo pipefail
cd "$(dirname "$0")/.."

REPO="${XXC_IMAGES:-ghcr.io/jamshidumarov/xxc}"
PARTS=(backend web)
KEEP=5
RELEASES=deploy/releases.log
BOT_READY="Telegram bot ulandi"
TRIES="${XXC_TRIES:-40}"
PAUSE="${XXC_PAUSE:-3}"

TAG="${1:-}"
if [ -z "$TAG" ]; then
  echo "Ishlab turibdi: $(tail -n1 "$RELEASES" 2>/dev/null || echo "noma'lum")"
  echo "Serverdagi versiyalar (yangisi birinchi):"
  docker images "$REPO/backend" --format '  {{.Tag}}  {{.CreatedSince}}'
  exit 0
fi

[ -f .env ] || { echo ".env yo'q: cp .env.example .env va to'ldiring"; exit 1; }
if [ "$(stat -c %a .env)" != "600" ] && ! chmod 600 .env 2>/dev/null; then
  echo ".env egasi $(stat -c %U .env), $(whoami) emas. Bir marta tuzating:"
  echo "  sudo chown $(whoami): $PWD/.env && sudo chmod 600 $PWD/.env"
  exit 1
fi
docker network inspect edge >/dev/null 2>&1 || {
  echo "edge tarmog'i yo'q. Avval qalam-ai'ning yangi versiyasini deploy qiling: uni o'sha stek yaratadi."
  exit 1
}
# .env dagi yetishmagan qiymat hech narsaga tegmasdan oldin bilinsin
docker compose config --quiet

# Ikkala image ham joyida bo'lmaguncha ishlab turgan versiyaga tegilmaydi
for part in "${PARTS[@]}"; do
  docker image inspect "$REPO/$part:$TAG" >/dev/null 2>&1 && continue
  echo "==> Yuklanmoqda: $part:$TAG"
  docker pull --quiet "$REPO/$part:$TAG" >/dev/null || {
    echo "!! $REPO/$part:$TAG yuklanmadi. Hali yig'ilmagan, SHA xato yoki ghcr.io ga kirilmagan."
    echo "   (serverda yo'q eski versiya uchun: GitHub -> Actions -> CI/CD -> Run workflow -> tag)"
    exit 1
  }
done

previous=()
for part in "${PARTS[@]}"; do
  previous+=("$(docker image inspect -f '{{.Id}}' "xxc-$part:current" 2>/dev/null || true)")
done

# Bot backend ichida ishlaydi. Token xato bo'lsa sayt ishlayveradi, lekin bu qator logga chiqmaydi.
bot_started() {
  local id
  for _ in $(seq 1 "$TRIES"); do
    id="$(docker compose ps -q backend)"
    if [ -n "$id" ] && [ "$(docker inspect -f '{{.State.Status}}' "$id")" = running ] \
      && [[ "$(docker logs "$id" 2>&1)" == *"$BOT_READY"* ]]; then
      return 0
    fi
    sleep "$PAUSE"
  done
  echo "!! Bot Telegram'ga ulanmadi: BOT_TOKEN'ni yoki serverdan api.telegram.org ga ulanishni tekshiring"
  return 1
}

start_stack() {
  docker compose up -d --no-build --remove-orphans --wait --wait-timeout 240 && bot_started
}

echo "==> Deploy: $TAG"
for part in "${PARTS[@]}"; do docker tag "$REPO/$part:$TAG" "xxc-$part:current"; done

if start_stack; then
  echo "$(date '+%F %T') $TAG" >> "$RELEASES"
  echo "==> $TAG ishlayapti"
  docker compose ps
  # Tez orqaga qaytish uchun oxirgi $KEEP versiya serverda qoladi, eskilari GHCR'da bor
  for part in "${PARTS[@]}"; do
    docker images "$REPO/$part" --format '{{.Tag}}' | tail -n +$((KEEP + 1)) \
      | xargs -r -I{} docker rmi "$REPO/$part:{}" >/dev/null 2>&1 || true
  done
  docker image prune -f >/dev/null
  exit 0
fi

echo "!! $TAG ishga tushmadi. Oxirgi loglar:"
docker compose ps -a || true
docker compose logs --tail=60 backend web || true
if [ -n "${previous[0]}" ] && [ -n "${previous[1]}" ]; then
  echo "==> Oldingi versiya qaytarilmoqda"
  for i in "${!PARTS[@]}"; do docker tag "${previous[$i]}" "xxc-${PARTS[$i]}:current"; done
  start_stack && echo "==> Oldingi versiya ishlayapti" || echo "!! Oldingi versiya ham ishga tushmadi"
fi
exit 1
