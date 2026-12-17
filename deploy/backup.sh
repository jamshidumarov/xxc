#!/usr/bin/env bash
# Kunlik zaxira: baza (14 kun saqlanadi) va yuklangan fayllar (bitta to'ldirib boriladigan nusxa). Cron (DEPLOY.md):
#   45 3 * * * /opt/xxc/deploy/backup.sh >> /opt/xxc/deploy/backups/backup.log 2>&1
set -euo pipefail
cd "$(dirname "$0")/.."

DIR=deploy/backups
KEEP_DAYS=14
mkdir -p "$DIR"
FILE="$DIR/xxc_$(date +%Y%m%d_%H%M%S).sql.gz"
trap 'rm -f "$FILE.tmp"' EXIT

docker compose exec -T db pg_dump -U xxc -d xxc --no-owner --clean --if-exists | gzip > "$FILE.tmp"
# Chala nusxa yaxshisining o'rnini bosmasin: pg_dump oxirida shu qatorni yozadi
if [[ "$(gzip -cd "$FILE.tmp" | tail -n 10)" != *"PostgreSQL database dump complete"* ]]; then
  echo "$(date) zaxira OLINMADI: nusxa chala"
  exit 1
fi
mv "$FILE.tmp" "$FILE"
# Fayllar o'zgarmaydi, faqat qo'shiladi: yo'qlari ko'chiriladi. Saytdan o'chirilgani nusxada qoladi.
mkdir -p "$DIR/media"
docker compose exec -T backend tar -C /data -cf - . | tar -C "$DIR/media" --skip-old-files -xf -
find "$DIR" -maxdepth 1 -name 'xxc_*.sql.gz' -mtime +$KEEP_DAYS -delete
echo "$(date) zaxira tayyor: $FILE ($(du -h "$FILE" | cut -f1)), fayllar: $(du -sh "$DIR/media" | cut -f1)"
