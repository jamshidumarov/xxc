package dzamsheed.uz.xxcback;

import io.zonky.test.db.postgres.embedded.EmbeddedPostgres;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.io.IOException;
import java.io.UncheckedIOException;

/** Testlar uchun haqiqiy (embedded) PostgreSQL — Docker yoki lokal baza shart emas. */
public abstract class PostgresTestSupport {

    private static final EmbeddedPostgres POSTGRES;

    static {
        try {
            POSTGRES = EmbeddedPostgres.builder().start();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            try { POSTGRES.close(); } catch (IOException ignored) { }
        }));
    }

    @DynamicPropertySource
    static void datasource(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", () -> POSTGRES.getJdbcUrl("postgres", "postgres"));
        registry.add("spring.datasource.username", () -> "postgres");
        registry.add("spring.datasource.password", () -> "postgres");
        registry.add("bot.token", () -> ""); // lokal .env dagi haqiqiy bot testda ishga tushmasin
        registry.add("app.media.dir", () -> "target/test-media");
        registry.add("app.media.min-free-mb", () -> "0");
        registry.add("app.contact.rate-limit.max-requests", () -> "3");
    }
}
