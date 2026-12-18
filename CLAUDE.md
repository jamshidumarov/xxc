# X&X Ceramics

Namanganlik egizak ustalar Xasanboy va Xusanboyning koshin, gips lepka va kulolchilik ustaxonasi uchun sayt.
Foydalanuvchi bilan o'zbekcha gaplashing. Kod izohlari, commit va hujjatlar ham o'zbekcha.

## Tuzilishi

| Papka | Nima | Stack |
|---|---|---|
| `xxc-back` | REST API + Telegram admin bot, baza sxemasi egasi | Spring Boot 4, Java 21, PostgreSQL, Flyway, TelegramBots 7 |
| `xxc-front` | Sayt (uz/ru/en) | React 19, Vite 8, Tailwind v4, React Router 7, react-hook-form + zod |

`XX_Ceramics_TZ.pdf` — texnik topshiriq. `DEPLOY.md` — serverga joylash.

## Buyruqlar

```bash
cd xxc-back && ./mvnw test             # Docker va Postgres kerak emas: zonky embedded Postgres
cd xxc-back && ./mvnw spring-boot:run  # :8080, xxc-back/.env kerak
cd xxc-front && npm run dev            # :5173, /api → :8080 proxy
cd xxc-front && npm run lint && npm run build
cd xxc-front && npm run images         # public/resources/*.jpg o'zgarganda; cwebp kerak
```

`.env` `xxc-back` papkasidan o'qiladi va foydalanuvchining haqiqiy bazasiga ulanadi. Backendni sinov uchun ishga
tushirsangiz `DB_URL` ni boshqa bazaga qarating, aks holda yangi migratsiyalar o'sha bazaga qo'llanadi.

## Baza va kontent

- Sxema faqat `xxc-back/src/main/resources/db/migration` orqali o'zgaradi. Hibernate `validate` rejimida.
  Qo'llangan migratsiyani tahrirlamang, yangi `V4__...sql` yozing va `LegacyDatabaseMigrationTest` ni yangilang.
- Boshlang'ich katalog `V3__real_catalog.sql` da, Java'da emas. `DataInitializer` faqat ixtiyoriy demo murojaatlar uchun.
- Katalog keyin bot orqali o'zgaradi: yashirish `is_active=false`, butunlay o'chirish alohida tasdiq bilan. Migratsiyada admin kiritgan qatorlarga tegmang.
- `cloudinary_id` ustunlari va eski `users` jadvali ishlatilmaydi (admin login olib tashlangan).

### Admin bot (`xxc-back/.../bot`)

- Bitta bot, ikki xil suhbat: `BOT_ADMIN_CHAT_IDS` dagilarga boshqaruv (`AdminBot`), boshqalarga murojaat
  formasi (`CustomerBot`). Saytdagi "Telegram bot orqali" tugmalari `t.me/xxc_admin_bot?start=p_<id>` (mahsulot)
  yoki `w_<id>` (ish) ga olib boradi, bot mavzuni o'zi yozadi.
- Boshqaruv faqat bot orqali. REST'da faqat katalogni o'qish va `POST /contacts` bor; login, JWT, Spring Security yo'q.
- Bot sayt bilan bitta jarayonda: Telegram xatosi API'ni to'xtatmasligi kerak (`BotConnector` fonda qayta ulanadi).
  `BOT_TOKEN` bo'sh bo'lsa bot yoqilmaydi. Testlarda token doim bo'sh qilib qo'yiladi.
- Yangi maydon: `Field` ga bitta qator. Yangi bo'lim: `Section`. Ma'lumotni `CatalogAdminService` o'zgartiradi.
- Tugma ma'lumoti 64 baytdan oshmasin (bitta tugmaga ikkita UUID sig'maydi), foydalanuvchi matni `esc()` dan o'tsin.
- Rasmlarni `MediaStorage` kichraytirib `public/` ga yozadi (`/media/...`), mijoz fayllari `private/` da: ularni faqat bot
  yuboradi, saytga ochmang. Tashqi xizmat yo'q (Cloudinary O'zbekistonda ishlamaydi). Serverda bu `media` volume.
  Nusxa o'lchamlari o'zgarsa `xxc-front/src/lib/images.js` ham yangilanadi.
- Yangi murojaatlar bazadan har 15 soniyada o'qilib adminlarga yuboriladi (`ContactDesk`).

### Faktlar

Ustalar haqidagi faktlar manbai: `xxc-front/src/assets/resources/katalok.x.umarovdocx.pdf` (Xasanboyning 2024-yilgi katalogi).
Raqam, mukofot, mijoz sharhi yoki tajriba yilini o'ylab topmang; manbada yo'q bo'lsa foydalanuvchidan so'rang.
Katalog PDF'ida shaxsiy ma'lumot bor, uni `public/` ga qo'ymang.

Atamalar: **lepka** — gips bezak (rozetka, devor naqshi); **tyaga** — karniz, ramka, hoshiya profili;
`KERAMIKA` kategoriyasi saytda **Koshin** deb chiqadi.

## Deploy

To'liq tartib `DEPLOY.md` da, quvur `.github/workflows/ci-cd.yml` da.

- **`master`'ga push = production deploy.** Push, serverdagi restart va `.env` o'zgarishidan oldin foydalanuvchidan so'rang.
  Serverni o'qish (`deploy/status.sh`, loglar) mumkin, faqat `deploy` foydalanuvchisi bilan.
- Repo ochiq (public): token, parol va shaxsiy hujjat commit qilinmaydi. Serverdagi `.env` ni foydalanuvchi o'zi to'ldiradi.
- Server 4 GB, `qalam-ai` (`/opt/qalam`) bilan umumiy. HTTPS va 80/443 uning Caddy'sida, trafik `edge` tarmog'i orqali
  `xxc-web:8000` ga keladi. `edge` ni o'sha stek yaratadi. Bu yerda 80/443 port ochmang.
- Xotira limitlari: backend (bot bilan) 640, baza 256, sayt 64 MB. Protsessor ustunligi `cpu_shares: 256`:
  server band bo'lganda qalam-ai oldin turadi. Oshirishdan oldin serverdagi bo'sh joyni tekshiring.
- `xxc-front/Caddyfile` faqat sayt ishlatadigan API'ni ochadi. Saytga yangi API so'rovi yoki tashqi manba (shrift, skript,
  surat) qo'shilsa, shu fayldagi ro'yxat yoki CSP ham, `deploy/web-test.sh` ham yangilanadi.
- Migratsiya oldingi versiya bilan ham ishlashi kerak: rollback bazani qaytarmaydi.
- Bitta bot tokeni bilan ikki nusxa ishlamaydi: lokal sinov uchun alohida bot.

## Frontend

- Aloqa ma'lumotlari bitta joyda: `src/config/site.js` (`PHONES`, Telegram kanal, Instagram, `botLink()`).
  Raqamlar botda ham bor (`CustomerBot.PHONES`): o'zgarsa ikkalasi ham yangilanadi. Ish vaqti saytda ko'rsatilmaydi.
- Matnlar: `src/i18n/{uz,ru,en}.js`, uchala tilda kalitlar bir xil. O'zbekchada oddiy `'` yozing,
  `typography.js` uni `o‘`/`’` ga almashtiradi. Bazadagi matn uchun `field(obj, 'name')`.
- O'lcham, og'irlik va material bazada bir tilda. Ularni `spec()` orqali chiqaring (`src/i18n/specs.js` lug'ati).
- Rasm: har doim `<Photo url>`. `/resources/x.jpg` uchun WebP `srcset` `resource-images.json` dan olinadi,
  Bot yuklagan `/media/...-1600x1200.jpg` uchun o'lcham va nusxalar fayl nomidan aniqlanadi.
- Yangi surat: `public/resources/` ga `.jpg` qo'ying → `npm run images` → hosil bo'lgan `webp/` va `resource-images.json` ni ham commit qiling.
- Mahsulot/ish oynasi URL'da turadi: `?item=<id>` (`useSelectedItem`), "orqaga" tugmasi uni yopadi.
- Buyurtma formasi `navigate('/contact', { state: { about, type } })` bilan oldindan to'ladi.
- Regex'da lookbehind (`(?<=`) ishlatmang: iOS 16.4 dan eski Safari butun skriptni o'qiy olmaydi.

### Dizayn

Asosiy g'oya — koshin devor. Suratlar kvadrat plitka kabi yupqa choc bilan teriladi, burchaklar yumaloqlanmaydi.
Yagona egri shakl — bosh sahifadagi ravoq (`HeroArch`, Dombirobod masjidi suratidan qirqilgan).
`.izora` — haqiqiy koshin suratidan takrorlanuvchi tasma, sahifada bir martadan ko'p ishlatilmaydi.

- Ranglar `src/index.css` `@theme` da: `lojuvard` (asosiy), `feruza`, `terrakota` (faqat asosiy tugma va kichik urg'u), `sir` (fon).
  Komponentda yangi rang yozmang. Tugma matni ostida `terrakota-deep`, kontrast uchun.
- Shrift: sarlavha Forum, matn Onest.
- Faqat ustalarning o'z ishlari surati. Stok yoki tasodifiy rasm (picsum, unsplash) qo'yilmaydi.
- Gradient fon, emoji belgi, soyali yumaloq karta va "500+ loyiha" kabi hisoblagichlar yo'q.

Interfeys o'zgarsa 375 px va 1440 px da, uchala tilda brauzerda ko'ring: ruscha matn eng uzuni.
