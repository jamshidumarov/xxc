package dzamsheed.uz.xxcback;

import io.zonky.test.db.postgres.embedded.EmbeddedPostgres;
import org.junit.jupiter.api.Test;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.jdbc.core.JdbcTemplate;

import javax.sql.DataSource;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Prod'dagi holatni takrorlaydi: baza avval Hibernate (ddl-auto=update) bilan yaratilgan,
 * eski seed localhost URL'lar bilan to'ldirilgan. Yangi versiya Flyway baseline
 * qilib, V2 va V3 ni qo'llashi va Hibernate validate'dan o'tishi kerak.
 */
class LegacyDatabaseMigrationTest {

    @Test
    void existingHibernateDatabaseIsBaselinedAndMigrated() throws Exception {
        try (EmbeddedPostgres pg = EmbeddedPostgres.builder().start()) {
            String url = pg.getJdbcUrl("postgres", "postgres");

            // 1) Eski versiya: Hibernate sxemani o'zi yaratadi, Flyway yo'q
            try (var legacy = app(url, "--spring.jpa.hibernate.ddl-auto=update", "--spring.flyway.enabled=false")) {
                JdbcTemplate jdbc = new JdbcTemplate(legacy.getBean(DataSource.class));
                // Ikkinchi avlod seed: admin narxni o'zgartirgan va o'z rasmini yuklagan
                insertProduct(jdbc, "Shift medal'oni", 700000, "http://localhost:8080/resources/ceiling-medallion.jpg",
                        "https://res.cloudinary.com/demo/image/upload/v1/admin.jpg");
                insertProduct(jdbc, "Tovus figurasi (toza fon)", 125000, "http://localhost:8080/resources/peacock-2.jpg");
                insertProduct(jdbc, "Adminning mahsuloti", 10000, "https://res.cloudinary.com/demo/image/upload/v1/own.jpg");
                insertWork(jdbc, "Zamin mozaika medal'oni", "http://localhost:8080/resources/floor-medallion.jpg");
                jdbc.update("INSERT INTO contacts (id, name, phone, type, status, telegram_notified, created_at, updated_at) " +
                        "VALUES (gen_random_uuid(), 'Old', '+998900000000', 'ORDER', 'NEW', false, now(), now())");
            }

            // 2) Yangi versiya: Flyway + validate
            try (var current = app(url)) {
                JdbcTemplate jdbc = new JdbcTemplate(current.getBean(DataSource.class));
                assertThat(jdbc.queryForObject("SELECT max(version) FROM flyway_schema_history", String.class)).isEqualTo("4");
                assertThat(jdbc.queryForObject("SELECT count(*) FROM product_images WHERE url LIKE 'http://localhost%'", Long.class)).isZero();
                assertThat(jdbc.queryForObject("SELECT count(*) FROM contacts WHERE telegram_notified = false", Long.class)).isZero();
                // V3: seed joyida tuzatiladi, admin ma'lumotlari saqlanadi, o'chirilgan mahsulotlar qaytmaydi
                assertThat(jdbc.queryForList("SELECT name_uz FROM products WHERE is_active", String.class))
                        .containsExactlyInAnyOrder("Shift rozetkasi", "Adminning mahsuloti");
                assertThat(jdbc.queryForMap("SELECT price, category FROM products WHERE name_uz = 'Shift rozetkasi'"))
                        .containsEntry("price", 700000).containsEntry("category", "LEPKA");
                assertThat(jdbc.queryForList("SELECT i.url FROM product_images i JOIN products p ON p.id = i.product_id " +
                        "WHERE p.name_uz = 'Shift rozetkasi' ORDER BY i.sort_order", String.class))
                        .containsExactly("https://res.cloudinary.com/demo/image/upload/v1/admin.jpg",
                                "/resources/ceiling-medallion.jpg", "/resources/ceiling-install.jpg");
                assertThat(jdbc.queryForList("SELECT title_uz FROM portfolio_items WHERE is_active", String.class))
                        .contains("Shift uchun bezakli kompozitsiya", "Islimiy naqshli pannolar", "Qadimiy laganlar izidan")
                        .doesNotContain("Zamin mozaika medal'oni");
            }
        }
    }

    /** Birinchi versiya: hamma narsa picsum.photos'dagi tasodifiy rasmlar va soxta sertifikatlar bilan to'ldirilgan. */
    @Test
    void randomPlaceholderContentIsHiddenAndReplacedWithRealCatalog() throws Exception {
        try (EmbeddedPostgres pg = EmbeddedPostgres.builder().start()) {
            String url = pg.getJdbcUrl("postgres", "postgres");
            try (var legacy = app(url, "--spring.jpa.hibernate.ddl-auto=update", "--spring.flyway.enabled=false")) {
                JdbcTemplate jdbc = new JdbcTemplate(legacy.getBean(DataSource.class));
                insertProduct(jdbc, "Ko'k sirli vaza", 90000, "https://picsum.photos/seed/xxc1/800/600");
                insertWork(jdbc, "Bayram kolleksiyasi 2024", "https://picsum.photos/seed/xxc2/800/600");
                jdbc.update("INSERT INTO certificates (id, title_uz, image_url, type, is_active, sort_order, created_at) " +
                        "VALUES (gen_random_uuid(), 'ISO 9001', 'https://picsum.photos/seed/xxc-cert2/600/800', 'CERTIFICATE', true, 1, now())");
            }
            try (var current = app(url)) {
                JdbcTemplate jdbc = new JdbcTemplate(current.getBean(DataSource.class));
                assertThat(jdbc.queryForObject("SELECT count(*) FROM products WHERE is_active", Long.class)).isEqualTo(14);
                assertThat(jdbc.queryForObject("SELECT count(*) FROM portfolio_items WHERE is_active", Long.class)).isEqualTo(10);
                assertThat(jdbc.queryForObject("SELECT count(*) FROM certificates WHERE is_active", Long.class)).isEqualTo(14);
                assertThat(jdbc.queryForObject("SELECT count(*) FROM certificates WHERE is_active AND image_url IS NOT NULL", Long.class)).isZero();
                assertThat(jdbc.queryForObject("SELECT count(*) FROM products p JOIN product_images i ON i.product_id = p.id " +
                        "WHERE p.is_active AND i.url NOT LIKE '/resources/%'", Long.class)).isZero();
                // Eski yozuv o'chirilmagan, faqat yashirilgan
                assertThat(jdbc.queryForObject("SELECT is_active FROM products WHERE name_uz = 'Ko''k sirli vaza'", Boolean.class)).isFalse();
            }
        }
    }

    private static void insertProduct(JdbcTemplate jdbc, String name, int price, String... urls) {
        var id = java.util.UUID.randomUUID();
        jdbc.update("INSERT INTO products (id, name_uz, category, price, currency, availability, is_custom_order, is_active, created_at, updated_at) " +
                "VALUES (?, ?, 'KERAMIKA', ?, 'UZS', 'AVAILABLE', false, true, now(), now())", id, name, price);
        for (int i = 0; i < urls.length; i++) {
            jdbc.update("INSERT INTO product_images (id, product_id, url, is_primary, sort_order, created_at) " +
                    "VALUES (gen_random_uuid(), ?, ?, ?, ?, now())", id, urls[i], i == 0, i);
        }
    }

    private static void insertWork(JdbcTemplate jdbc, String title, String url) {
        var id = java.util.UUID.randomUUID();
        jdbc.update("INSERT INTO portfolio_items (id, title_uz, category, is_featured, is_active, created_at, updated_at) " +
                "VALUES (?, ?, 'KERAMIKA', true, true, now(), now())", id, title);
        jdbc.update("INSERT INTO portfolio_images (id, portfolio_id, url, is_primary, sort_order) VALUES (gen_random_uuid(), ?, ?, true, 0)", id, url);
    }

    private static org.springframework.context.ConfigurableApplicationContext app(String url, String... extra) {
        String[] base = {
                "--spring.datasource.url=" + url,
                "--spring.datasource.username=postgres",
                "--spring.datasource.password=postgres",
                "--bot.token=", "--app.media.dir=target/test-media",
                "--server.port=0"
        };
        String[] args = new String[base.length + extra.length];
        System.arraycopy(base, 0, args, 0, base.length);
        System.arraycopy(extra, 0, args, base.length, extra.length);
        return new SpringApplicationBuilder(XxcBackApplication.class).run(args);
    }
}
