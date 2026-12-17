# Serverga deploy

Stek: **sayt (Caddy) + backend (API va Telegram bot) + PostgreSQL**, hammasi `docker compose` ichida, serverda
`/opt/xxc` da. Server `qalam-ai` bilan umumiy: 80/443 portlar va HTTPS o'sha loyihaning Caddy'sida.

```
brauzer ── https://xxceramics.uz ──> qalam-ai Caddy ── edge tarmog'i ──> xxc web ──> backend ──> db
Telegram <── admin bot (backend ichida)
```

| Hodisa | Nima bo'ladi |
|---|---|
| Pull request | Testlar va image'lar yig'ilishi, serverga tegilmaydi |
| `master`'ga push | Testlar → 2 ta image (`ghcr.io/jamshidumarov/xxc/{backend,web}:<sha>`) → deploy |
| Actions → CI/CD → Run workflow, `tag` bilan | Mavjud versiyani qayta deploy qilish (rollback) |

Image'lar GitHub'da yig'iladi. Serverga faqat `docker-compose.yml` va `deploy/` ko'chadi, `.env` ga tegilmaydi.

## Birinchi marta sozlash

Quyida `SERVER_IP` — `deploy/known_hosts` faylining birinchi so'zi. Tartib muhim.

**1. Domen va DNS.** `xxceramics.uz` ni oling va DNS'ga yozing:

| Tur | Nom | Qiymat |
|---|---|---|
| A | `@` | SERVER_IP |
| CNAME | `www` | `xxceramics.uz` |

`dig +short xxceramics.uz` server IP'sini qaytarguncha kuting.

**2. Serverdagi papka va sirlar.**

```bash
ssh -t deploy@SERVER_IP 'sudo install -d -o deploy -g deploy /opt/xxc'
scp .env.example deploy@SERVER_IP:/opt/xxc/.env
ssh -t deploy@SERVER_IP 'chmod 600 /opt/xxc/.env && nano /opt/xxc/.env'
```

Parollar uchun: `openssl rand -hex 24`. Kalitlarni chatga yoki gitga yozmang, bu repo ochiq.

**3. CI uchun alohida SSH kalit.**

```bash
ssh-keygen -t ed25519 -N '' -C github-actions-xxc -f ~/.ssh/github-actions-xxc
ssh-copy-id -f -i ~/.ssh/github-actions-xxc.pub deploy@SERVER_IP
pbcopy < ~/.ssh/github-actions-xxc
```

GitHub → `xxc` repo → Settings → Secrets and variables → Actions → **New repository secret**: nomi `SERVER_SSH_KEY`,
qiymati — buferdagi private kalit. Bekor qilish uchun serverdagi `~/.ssh/authorized_keys` dan
`github-actions-xxc` qatorini o'chiring.

**4. `qalam-ai` ning yangi versiyasi.** Undagi `docker-compose.yml` `edge` tarmog'ini yaratadi, Caddyfile esa
`xxceramics.uz` ni shu yerga uzatadi. Uni bizdan oldin deploy qiling, aks holda bu yerdagi deploy to'xtaydi.

**5. Deploy.** `master`'ga push qiling va GitHub → Actions'da kuzating. Baza bo'sh bo'lsa, jadvallar va
boshlang'ich katalog o'zi yaratiladi. Lokal bazadagi ma'lumot serverga o'tmaydi.

**6. Zaxira (cron).**

```bash
ssh deploy@SERVER_IP '(crontab -l 2>/dev/null; echo "45 3 * * * mkdir -p /opt/xxc/deploy/backups && /opt/xxc/deploy/backup.sh >> /opt/xxc/deploy/backups/backup.log 2>&1") | crontab -'
```

Har kuni 03:45 da olinadi, 14 kun saqlanadi. Vaqti-vaqti bilan serverdan tashqariga ham ko'chirib turing.
Yuklangan suratlar va mijoz fayllari `deploy/backups/media` ga qo'shilib boradi.

## Orqaga qaytarish

Yangi versiya ishga tushmasa, `deploy.sh` oldingisini o'zi qaytaradi va Actions'dagi job qizil bo'ladi. Qo'lda:

```bash
ssh deploy@SERVER_IP /opt/xxc/deploy/deploy.sh          # serverdagi oxirgi 5 versiya
ssh deploy@SERVER_IP /opt/xxc/deploy/deploy.sh <sha>    # shu versiyaga o'tish
```

Undan eskisi uchun: Actions → CI/CD → Run workflow → `tag` = to'liq commit SHA. Baza migratsiyalari orqaga
qaytmaydi, shuning uchun migratsiya oldingi versiyani ham buzmaydigan bo'lishi kerak.

## Kundalik ishlar

| Vazifa | Buyruq |
|---|---|
| Umumiy holat | `ssh deploy@SERVER_IP /opt/xxc/deploy/status.sh` |
| Loglar | `ssh deploy@SERVER_IP 'cd /opt/xxc && docker compose logs -f --tail=200 backend'` |
| `.env` o'zgargandan keyin | `ssh deploy@SERVER_IP 'cd /opt/xxc && docker compose up -d'` |
| Zaxirani tiklash | Serverda: `docker compose stop backend`, `gunzip -c FAYL \| docker compose exec -T db psql -U xxc -d xxc`, `docker compose up -d` |

Fayllarni tiklash, serverda `/opt/xxc` ichida: `tar -C deploy/backups/media -cf - . | docker compose exec -T backend tar -C /data -xf -`.
`docker compose down -v` bazani ham, suratlarni ham o'chiradi: `-v` ni ishlatmang.

**Katalog, yutuqlar va murojaatlar** Telegram bot orqali boshqariladi. **Baza** internetdan yopiq, SSH tunnel orqali ochiladi:

```bash
ssh -N -L 5434:127.0.0.1:5433 deploy@SERVER_IP
```

Baza: `localhost:5434`, nomi va foydalanuvchisi `xxc`.
Tashqariga faqat sayt ishlatadigan manzillar ochiq (`xxc-front/Caddyfile`): katalogni o'qish va murojaat yuborish.

## Muammo bo'lsa

| Belgi | Sabab |
|---|---|
| Sayt 502 | X&X konteynerlari ishlamayapti: `status.sh` |
| Sertifikat xatosi | DNS hali yangilanmagan. Yangilangach: `cd /opt/qalam && docker compose restart caddy` |
| "Bot Telegram'ga ulanmadi" | `BOT_TOKEN` xato yoki bekor qilingan. Sayt ishlayveradi |
| Bot logida 409 Conflict | Shu token bilan boshqa joyda (masalan, kompyuteringizda) ham bot yoqilgan |
| `edge tarmog'i yo'q` | 4-qadam bajarilmagan |

## Boshqa domen

Serverdagi `.env` da `DOMAIN`, `/opt/qalam/.env` da `XXC_DOMAIN`, `xxc-front/Dockerfile` va `vite.config.js` da `SITE_URL`.
