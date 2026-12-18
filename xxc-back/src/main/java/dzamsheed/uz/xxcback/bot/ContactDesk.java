package dzamsheed.uz.xxcback.bot;

import dzamsheed.uz.xxcback.domain.entity.Contact;
import dzamsheed.uz.xxcback.domain.entity.ContactAttachment;
import dzamsheed.uz.xxcback.domain.enums.ContactStatus;
import dzamsheed.uz.xxcback.domain.enums.ContactType;
import dzamsheed.uz.xxcback.repository.ContactRepository;
import dzamsheed.uz.xxcback.service.MediaStorage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Limit;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.InlineKeyboardButton;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.InlineKeyboardRow;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static dzamsheed.uz.xxcback.bot.BotSender.*;

/** Saytdan kelgan murojaatlar: yangisi haqida xabar, ro'yxat va holatini o'zgartirish. */
@Component
@RequiredArgsConstructor
@Slf4j
public class ContactDesk {

    /** Telegram xabari 4096 belgi, saytdagi matn esa 5000 belgigacha. */
    private static final int MESSAGE_PART = 3000;
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm").withZone(ZoneId.of("Asia/Tashkent"));
    private static final Map<ContactType, String> TYPES = Map.of(ContactType.ORDER, "Buyurtma", ContactType.PURCHASE, "Sotib olish",
            ContactType.PARTNERSHIP, "Hamkorlik", ContactType.OTHER, "Boshqa");
    private static final Map<ContactStatus, String> STATUSES = Map.of(ContactStatus.NEW, "🆕 Yangi", ContactStatus.VIEWED, "👀 Ko'rildi",
            ContactStatus.PROCESSING, "⏳ Jarayonda", ContactStatus.COMPLETED, "🏁 Yakunlandi", ContactStatus.CANCELLED, "🚫 Bekor qilindi");

    private final BotProperties properties;
    private final ContactRepository contacts;
    private final BotSender sender;
    private final MediaStorage media;

    /** Murojaat bazada turadi, shuning uchun Telegram ishlamay qolsa xabar yo'qolmaydi, keyingi safar yuboriladi. */
    @Scheduled(fixedDelayString = "${bot.contact-poll-interval-ms:15000}", initialDelay = 10_000)
    public void notifyPending() {
        if (!properties.enabled()) return;
        for (UUID id : contacts.findPendingIds(Limit.of(20))) {
            contacts.findWithAttachmentsById(id).ifPresent(c -> {
                boolean delivered = false;
                for (long admin : properties.adminChatIds()) {
                    if (show(admin, c, "🔔 <b>Yangi murojaat</b>")) { delivered = true; sendFiles(admin, c); }
                }
                if (delivered) contacts.markNotified(id);
            });
        }
    }

    void list(long chatId, boolean onlyNew, int page, int size) {
        PageRequest request = PageRequest.of(page, size);
        Page<Contact> found = onlyNew ? contacts.findByStatusOrderByCreatedAtDesc(ContactStatus.NEW, request)
                : contacts.findAllByOrderByCreatedAtDesc(request);
        List<InlineKeyboardRow> rows = new ArrayList<>();
        for (Contact c : found) {
            rows.add(row(button(STATUSES.get(c.getStatus()).split(" ")[0] + " " + c.getName() + " · " + DATE.format(c.getCreatedAt()), "contact:" + c.getId())));
        }
        String filter = onlyNew ? "new" : "all";
        List<InlineKeyboardButton> nav = new ArrayList<>();
        if (page > 0) nav.add(button("⬅", "inbox:" + filter + ":" + (page - 1)));
        if (found.hasNext()) nav.add(button("➡", "inbox:" + filter + ":" + (page + 1)));
        if (!nav.isEmpty()) rows.add(new InlineKeyboardRow(nav));
        rows.add(row(onlyNew ? button("📚 Hammasi", "inbox:all:0") : button("🆕 Faqat yangilari", "inbox:new:0")));
        sender.send(chatId, (onlyNew ? "📨 <b>Yangi murojaatlar</b>: " : "📨 <b>Barcha murojaatlar</b>: ") + found.getTotalElements(), inline(rows));
    }

    void show(long chatId, UUID id) {
        contacts.findWithAttachmentsById(id).ifPresentOrElse(
                c -> show(chatId, c, "📨 <b>Murojaat</b> · " + STATUSES.get(c.getStatus())),
                () -> sender.send(chatId, "Murojaat topilmadi."));
    }

    void sendFiles(long chatId, UUID id) { contacts.findWithAttachmentsById(id).ifPresent(c -> sendFiles(chatId, c)); }

    private void sendFiles(long chatId, Contact c) {
        int n = 0;
        for (ContactAttachment a : c.getAttachments()) sender.sendFile(chatId, media.attachment(a.getUrl()), c.getName() + " · " + ++n + "-fayl");
    }

    void setStatus(long chatId, UUID id, ContactStatus status) {
        contacts.updateStatus(id, status);
        sender.send(chatId, "Holati: " + STATUSES.get(status));
    }

    private boolean show(long chatId, Contact c, String header) {
        StringBuilder text = new StringBuilder(header).append("\n\n👤 ").append(esc(c.getName())).append("\n📞 ").append(esc(c.getPhone()));
        if (c.getEmail() != null) text.append("\n📧 ").append(esc(c.getEmail()));
        if (c.getTelegramChatId() != null) {
            text.append("\n✈️ <a href=\"tg://user?id=").append(c.getTelegramChatId()).append("\">Telegram'da yozish</a>");
            if (c.getTelegramUsername() != null) text.append(" @").append(esc(c.getTelegramUsername()));
            text.append(" (bot orqali)");
        }
        text.append("\n📂 ").append(TYPES.get(c.getType())).append("\n🗓 ").append(DATE.format(c.getCreatedAt()));
        int files = c.getAttachments().size();
        if (files > 0) text.append("\n📎 Fayllar: ").append(files);
        String message = c.getMessage() == null ? "" : c.getMessage().strip();
        if (!message.isEmpty()) text.append("\n\n").append(esc(message.substring(0, Math.min(MESSAGE_PART, message.length()))));

        String sid = c.getId().toString();
        List<InlineKeyboardRow> rows = new ArrayList<>(List.of(
                row(status(sid, ContactStatus.VIEWED), status(sid, ContactStatus.PROCESSING)),
                row(status(sid, ContactStatus.COMPLETED), status(sid, ContactStatus.CANCELLED))));
        if (files > 0) rows.add(row(button("📎 Fayllarni yuborish", "files:" + sid)));
        rows.add(row(button("⬅ Ro'yxat", "inbox:new:0")));
        boolean sent = sender.send(chatId, text.toString(), inline(rows));
        if (sent && message.length() > MESSAGE_PART) sender.send(chatId, "(davomi) " + esc(message.substring(MESSAGE_PART)));
        return sent;
    }

    private static InlineKeyboardButton status(String id, ContactStatus status) {
        return button(STATUSES.get(status), "status:" + id + ":" + status);
    }
}
