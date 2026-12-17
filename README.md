# X&X Ceramics

![X&X Ceramics](xxc-front/public/og.jpg)

Namanganlik egizak ustalar Xasanboy va Xusanboyning ustaxonasi uchun sayt: masjid va uylar uchun koshin, gips lepka va karnizlar, kulolchilik buyumlari.

- **Sayt** — ishlar galereyasi, narxli mahsulotlar katalogi, yutuqlar, buyurtma formasi. O'zbek, rus va ingliz tillarida.
- **REST API** — katalogni o'qish va buyurtma formasi.
- **Telegram bot** — saytning boshqaruv paneli: mahsulot, ish va yutuqlarni tahrirlash, murojaatlar. Backend ichida ishlaydi.

## Tuzilishi

```
xxc-back/        Spring Boot 4, Java 21, PostgreSQL, Flyway, TelegramBots
xxc-front/       React 19, Vite 8, Tailwind CSS 4
deploy/          server skriptlari
```

Bot orqali yuklangan rasmlar serverning o'zida (`MEDIA_DIR`) saqlanadi, boshlang'ich katalog suratlari esa `xxc-front/public/resources` da.

## Lokal ishga tushirish

Kerak bo'ladi: Java 21, Node.js 20.19+, PostgreSQL 14+.

**1. Baza**

```bash
createdb xxc
```

**2. Backend va bot** (http://localhost:8080)

```bash
cd xxc-back
cp .env.example .env      # DB_PASSWORD majburiy
./mvnw spring-boot:run
```

Birinchi ishga tushishda Flyway jadvallarni yaratadi va boshlang'ich katalogni yozadi.
Bot faqat `.env` da `BOT_TOKEN` bo'lsa yoqiladi. Serverdagi tokenni lokal ishlatmang, sinov uchun alohida bot oching.

**3. Sayt** (http://localhost:5173)

```bash
cd xxc-front
npm install
npm run dev
```

## Sozlamalar

`.env.example` fayllarida to'liq ro'yxat bor. Asosiylari:

| O'zgaruvchi | Qayerda | Izoh |
|---|---|---|
| `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` | backend | PostgreSQL ulanishi |
| `MEDIA_DIR` | backend | Yuklangan fayllar papkasi, berilmasa `xxc-back/media` |
| `CORS_ORIGINS` | backend | Sayt domeni |
| `BOT_TOKEN`, `BOT_ADMIN_CHAT_IDS` | backend | Token @BotFather'dan; admin ID'lar vergul bilan |
| `VITE_API_URL` | sayt | Berilmasa `/api/v1` |
| `SITE_URL` | sayt (build) | Havola rasmi (og:image) uchun domen |

Telefon, Telegram va Instagram manzillari `xxc-front/src/config/site.js` da.

## Tekshirish

```bash
cd xxc-back && ./mvnw test
cd xxc-front && npm run lint && npm run build
```

Testlar uchun alohida baza kerak emas: PostgreSQL test ichida vaqtincha ishga tushadi.

## Surat qo'shish

Mahsulot va ish suratlari bot orqali yuklanadi. Saytning o'ziga tegishli surat uchun `.jpg` faylni
`xxc-front/public/resources` ga qo'yib, WebP nusxalarini yarating (`cwebp` kerak: `brew install webp`):

```bash
cd xxc-front && npm run images
```

## API

| Metod | Manzil | Izoh |
|---|---|---|
| GET | `/api/v1/products`, `/products/{id}` | ochiq |
| GET | `/api/v1/portfolio`, `/portfolio/featured`, `/portfolio/{id}` | ochiq |
| GET | `/api/v1/certificates` | ochiq |
| POST | `/api/v1/contacts` | ochiq, bitta IP'dan 10 daqiqada 5 ta |

Boshqa manzil yo'q: katalog va murojaatlar Telegram bot orqali boshqariladi.

## Serverga joylash

`master`'ga push qilinganda GitHub Actions testlarni o'tkazadi, Docker image'larni yig'adi va serverga o'rnatadi.
Sozlash, orqaga qaytarish va zaxira: [DEPLOY.md](DEPLOY.md).
