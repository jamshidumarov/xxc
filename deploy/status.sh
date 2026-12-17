#!/usr/bin/env bash
# Umumiy holat. Faqat o'qiydi, hech narsani o'zgartirmaydi.
set -uo pipefail
cd "$(dirname "$0")/.."

q() { docker compose exec -T db psql -U xxc -d xxc -At -F ' | ' -c "$1"; }

echo "=== Versiya"; tail -n1 deploy/releases.log 2>/dev/null || echo "noma'lum"
echo; echo "=== Konteynerlar"; docker compose ps -a --format 'table {{.Service}}\t{{.Status}}'
echo; echo "=== Server"; uptime; free -h | sed -n '1,3p'; df -h / | tail -1
echo; echo "=== Xotira"; docker stats --no-stream --format 'table {{.Name}}\t{{.CPUPerc}}\t{{.MemUsage}}'
echo; echo "=== Katalog (mahsulot | ish)"
q "SELECT (SELECT count(*) FROM products WHERE is_active), (SELECT count(*) FROM portfolio_items WHERE is_active)"
echo; echo "=== Murojaatlar (jami | oxirgi 24 soat)"
q "SELECT count(*), count(*) FILTER (WHERE created_at > now() - interval '24 hours') FROM contacts"
echo; echo "=== Yuklangan fayllar"; docker compose exec -T backend du -sh /data
echo; echo "=== Oxirgi zaxira"; ls -1t deploy/backups/*.sql.gz 2>/dev/null | head -1 || true
echo; echo "=== Xatolar, oxirgi 24 soat"
docker compose logs --since 24h backend 2>/dev/null | grep ' ERROR ' | tail -15 | cut -c1-300
exit 0
