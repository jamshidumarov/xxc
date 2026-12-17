package dzamsheed.uz.xxcback.bot;

import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.longpolling.TelegramBotsLongPollingApplication;
import org.telegram.telegrambots.meta.api.methods.GetMe;
import org.telegram.telegrambots.meta.generics.TelegramClient;

/**
 * Botni Telegram'ga ulaydi. Sayt bilan bitta ilovada turgani uchun Telegram ishlamasa yoki token xato bo'lsa,
 * sayt to'xtamaydi: ulanish fonda qayta uriniladi.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class BotConnector {

    private final BotProperties properties;
    private final TelegramClient telegram;
    private final AdminBot bot;

    private TelegramBotsLongPollingApplication polling;
    private boolean warned;

    @Scheduled(fixedDelay = 30_000)
    synchronized void connect() {
        if (polling != null) return;
        if (!properties.enabled()) {
            if (!warned) log.warn("BOT_TOKEN berilmagan, admin bot yoqilmadi");
            warned = true;
            return;
        }
        TelegramBotsLongPollingApplication app = new TelegramBotsLongPollingApplication();
        try {
            String username = telegram.execute(new GetMe()).getUserName(); // token shu yerda tekshiriladi
            app.registerBot(properties.token(), bot);
            polling = app;
            // deploy/deploy.sh shu qatorni kutadi
            log.info("Telegram bot ulandi: @{}", username);
        } catch (Exception e) {
            log.error("Telegram botga ulanib bo'lmadi, 30 soniyadan keyin qayta uriniladi: {}", e.getMessage());
            close(app);
        }
    }

    @PreDestroy
    synchronized void stop() {
        if (polling != null) close(polling);
    }

    private static void close(TelegramBotsLongPollingApplication app) {
        try { app.close(); } catch (Exception e) { log.debug("Bot sessiyasini yopishda xato", e); }
    }
}
