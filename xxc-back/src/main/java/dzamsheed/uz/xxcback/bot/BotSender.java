package dzamsheed.uz.xxcback.bot;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.meta.api.methods.send.SendDocument;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.methods.GetFile;
import org.telegram.telegrambots.meta.api.objects.InputFile;
import org.telegram.telegrambots.meta.api.objects.PhotoSize;
import org.telegram.telegrambots.meta.api.objects.message.Message;
import org.telegram.telegrambots.meta.api.objects.LinkPreviewOptions;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.InlineKeyboardMarkup;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.ReplyKeyboard;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.ReplyKeyboardMarkup;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.InlineKeyboardButton;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.InlineKeyboardRow;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.KeyboardRow;
import org.telegram.telegrambots.meta.generics.TelegramClient;

import java.io.InputStream;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.Arrays;
import java.util.List;

/** Xabar va tugmalar. Matn HTML rejimida ketadi: foydalanuvchi kiritgan har bir matn esc() dan o'tsin. */
@Component
@RequiredArgsConstructor
@Slf4j
public class BotSender {

    private final TelegramClient telegram;

    /** @return yuborilgan bo'lsa true */
    boolean send(long chatId, String html, ReplyKeyboard keyboard) {
        try {
            telegram.execute(SendMessage.builder().chatId(chatId).text(html).parseMode("HTML").replyMarkup(keyboard)
                    .linkPreviewOptions(LinkPreviewOptions.builder().isDisabled(true).build()).build());
            return true;
        } catch (Exception e) {
            log.error("Telegram xabari yuborilmadi (chat {}): {}", chatId, e.getMessage());
            return false;
        }
    }

    void sendFile(long chatId, Path file, String caption) {
        try {
            telegram.execute(SendDocument.builder().chatId(chatId).document(new InputFile(file.toFile())).caption(caption).build());
        } catch (Exception e) {
            log.error("Fayl yuborilmadi (chat {}): {}", chatId, e.getMessage());
            send(chatId, "⚠️ Fayl yuborilmadi: " + esc(caption));
        }
    }

    /** Xabardagi rasm (oddiy yoki "fayl sifatida", 10 MB gacha). */
    byte[] downloadImage(Message message) throws Exception {
        String fileId;
        if (message.hasPhoto()) {
            fileId = message.getPhoto().stream().max(Comparator.comparingInt(PhotoSize::getWidth)).orElseThrow().getFileId();
        } else {
            var doc = message.getDocument();
            if (doc == null || doc.getMimeType() == null || !doc.getMimeType().startsWith("image/")) throw new IllegalArgumentException("Faqat rasm yuboring.");
            if (doc.getFileSize() != null && doc.getFileSize() > 10 * 1024 * 1024) throw new IllegalArgumentException("Rasm 10 MB dan oshmasin.");
            fileId = doc.getFileId();
        }
        try (InputStream in = telegram.downloadFileAsStream(telegram.execute(new GetFile(fileId)))) {
            return in.readAllBytes();
        }
    }

    void send(long chatId, String html) { send(chatId, html, null); }

    static String esc(String s) {
        return s == null ? "" : s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    static String cut(String s, int max) { return s.length() <= max ? s : s.substring(0, max - 1) + "…"; }

    static InlineKeyboardButton button(String label, String data) {
        return InlineKeyboardButton.builder().text(cut(label, 60)).callbackData(data).build();
    }

    static InlineKeyboardRow row(InlineKeyboardButton... buttons) { return new InlineKeyboardRow(buttons); }

    static InlineKeyboardMarkup inline(List<InlineKeyboardRow> rows) { return new InlineKeyboardMarkup(rows); }

    static InlineKeyboardMarkup inline(InlineKeyboardRow... rows) { return inline(List.of(rows)); }

    /** Pastki klaviatura, har bir ro'yxat alohida qator. */
    static ReplyKeyboardMarkup keyboard(List<List<String>> rows) {
        return ReplyKeyboardMarkup.builder().resizeKeyboard(true)
                .keyboard(rows.stream().map(r -> new KeyboardRow(r.toArray(String[]::new))).toList()).build();
    }

    @SafeVarargs
    static ReplyKeyboardMarkup keyboard(List<String>... rows) { return keyboard(Arrays.asList(rows)); }
}
