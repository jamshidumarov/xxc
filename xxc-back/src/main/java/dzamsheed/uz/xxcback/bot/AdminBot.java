package dzamsheed.uz.xxcback.bot;

import dzamsheed.uz.xxcback.domain.entity.*;
import dzamsheed.uz.xxcback.domain.enums.ContactStatus;
import dzamsheed.uz.xxcback.exception.NotFoundException;
import dzamsheed.uz.xxcback.repository.CertificateRepository;
import dzamsheed.uz.xxcback.repository.ContactRepository;
import dzamsheed.uz.xxcback.repository.PortfolioItemRepository;
import dzamsheed.uz.xxcback.repository.ProductRepository;
import dzamsheed.uz.xxcback.service.CatalogAdminService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.longpolling.interfaces.LongPollingUpdateConsumer;
import org.telegram.telegrambots.meta.api.methods.AnswerCallbackQuery;
import org.telegram.telegrambots.meta.api.methods.GetFile;
import org.telegram.telegrambots.meta.api.objects.PhotoSize;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.api.objects.message.Message;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.ReplyKeyboardMarkup;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.InlineKeyboardButton;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.InlineKeyboardRow;
import org.telegram.telegrambots.meta.generics.TelegramClient;

import java.io.InputStream;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

import static dzamsheed.uz.xxcback.bot.BotSender.*;

/**
 * Saytning yagona boshqaruv paneli. Katalog bo'limlari (mahsulot, ish, yutuq) bir xil ishlaydi,
 * farqi Section va Field ro'yxatlarida.
 *
 * Tugma ma'lumoti: "amal:parametr:parametr", Telegram chegarasi 64 bayt. Shuning uchun bitta tugmaga
 * ikkita UUID sig'maydi.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class AdminBot implements LongPollingUpdateConsumer {

    private static final int PAGE_SIZE = 6;
    private static final String CANCEL = "❌ Bekor qilish";
    private static final String SKIP = "⏭ O'tkazib yuborish";
    private static final String CLEAR = "🧹 Bo'sh qoldirish";
    private static final String DONE = "✅ Tayyor";
    private static final String INBOX = "📨 Murojaatlar";
    private static final String STATS = "📊 Statistika";
    private static final ReplyKeyboardMarkup MENU = keyboard(
            List.of(Section.PRODUCT.label, Section.WORK.label), List.of(Section.CERTIFICATE.label, INBOX), List.of(STATS));

    private final BotProperties properties;
    private final TelegramClient telegram;
    private final BotSender sender;
    private final ContactDesk contactDesk;
    private final CatalogAdminService catalog;
    private final ProductRepository products;
    private final PortfolioItemRepository works;
    private final CertificateRepository certificates;
    private final ContactRepository contacts;

    /** Admin hozir nima kiritayotgani. Ilova qayta ishga tushsa yo'qoladi, admin qaytadan boshlaydi. */
    private sealed interface Step {
        Section section();
        /** Yangi yozuv: qolgan maydonlar navbat bilan so'raladi, oxirida bazaga yoziladi. */
        record Adding(Section section, CatalogEntry draft, Deque<Field> fields) implements Step {}
        record Editing(Section section, UUID id, Field field) implements Step {}
        record Photos(Section section, UUID id) implements Step {}
    }

    private final Map<Long, Step> steps = new ConcurrentHashMap<>();

    @Override
    public void consume(List<Update> updates) { updates.forEach(this::process); }

    void process(Update update) {
        Message message = update.hasMessage() ? update.getMessage() : null;
        var callback = update.getCallbackQuery();
        if (message == null && (callback == null || callback.getMessage() == null)) return;
        long chatId = message != null ? message.getChatId() : callback.getMessage().getChatId();

        if (!properties.adminChatIds().contains(chatId)) {
            if (message != null) sender.send(chatId, "⛔ Ruxsat yo'q.");
            return;
        }
        try {
            if (callback != null) {
                answer(callback.getId());
                onButton(chatId, callback.getData().split(":"));
            } else if (message.hasPhoto() || message.hasDocument()) {
                onPhoto(chatId, message);
            } else if (message.hasText()) {
                onText(chatId, message.getText().trim());
            }
        } catch (IllegalArgumentException e) {
            sender.send(chatId, "⚠️ " + esc(e.getMessage()));
        } catch (NotFoundException e) {
            sender.send(chatId, "Bu yozuv topilmadi, o'chirilgan bo'lishi mumkin.", MENU);
        } catch (Exception e) {
            log.error("Bot so'rovida xato", e);
            sender.send(chatId, "❌ Xatolik yuz berdi, qayta urinib ko'ring.");
        }
    }

    // ─── Matn ────────────────────────────────────────────────────────────────

    private void onText(long chatId, String text) {
        if (text.equals(CANCEL) || text.startsWith("/")) {
            steps.remove(chatId);
            menu(chatId, text.equals(CANCEL) ? "Bekor qilindi." : "🏺 <b>X&amp;X Ceramics</b>");
            return;
        }
        // Menyu tugmasi kiritish o'rtasida bosilsa ham menyu bo'lib qoladi
        for (Section s : Section.values()) {
            if (text.equals(s.label)) { steps.remove(chatId); list(chatId, s, 0); return; }
        }
        if (text.equals(INBOX)) { steps.remove(chatId); contactDesk.list(chatId, true, 0, PAGE_SIZE); return; }
        if (text.equals(STATS)) { steps.remove(chatId); stats(chatId); return; }

        switch (steps.get(chatId)) {
            case null -> menu(chatId, "Bo'limni tanlang.");
            case Step.Adding a -> {
                Field field = a.fields().getFirst();
                field.apply(a.draft(), text.equals(SKIP) ? null : text);
                a.fields().removeFirst();
                if (!a.fields().isEmpty()) { ask(chatId, a.fields().getFirst(), SKIP); return; }
                UUID id = catalog.create(a.draft());
                askPhotos(chatId, a.section(), id, "✅ Qo'shildi. Endi rasmini yuboring.");
            }
            case Step.Editing e -> {
                String value = text.equals(CLEAR) ? null : text;
                catalog.update(e.section().type, e.id(), entry -> e.field().apply(entry, value));
                steps.remove(chatId);
                menu(chatId, "✅ Saqlandi.");
                view(chatId, e.section(), e.id());
            }
            case Step.Photos p -> {
                if (!text.equals(DONE)) { sender.send(chatId, "Rasm yuboring yoki «" + DONE + "» ni bosing."); return; }
                steps.remove(chatId);
                menu(chatId, "✅ Saqlandi.");
                view(chatId, p.section(), p.id());
            }
        }
    }

    private void ask(long chatId, Field field, String emptyButton) {
        List<List<String>> rows = new ArrayList<>();
        field.options().forEach(o -> rows.add(List.of(o)));
        if (!field.required) rows.add(List.of(emptyButton));
        rows.add(List.of(CANCEL));
        sender.send(chatId, "✏️ <b>" + esc(field.label) + "</b>" + (field.options().isEmpty() ? " ni yozing:" : " ni tanlang:"), keyboard(rows));
    }

    private void menu(long chatId, String html) { sender.send(chatId, html, MENU); }

    // ─── Tugmalar ────────────────────────────────────────────────────────────

    private void onButton(long chatId, String[] p) {
        switch (p[0]) {
            case "inbox" -> contactDesk.list(chatId, p[1].equals("new"), Integer.parseInt(p[2]), PAGE_SIZE);
            case "contact" -> contactDesk.show(chatId, UUID.fromString(p[1]));
            case "files" -> contactDesk.sendFiles(chatId, UUID.fromString(p[1]));
            case "status" -> contactDesk.setStatus(chatId, UUID.fromString(p[1]), ContactStatus.valueOf(p[2]));
            case "set" -> {
                Field field = Field.valueOf(p[2]);
                UUID id = UUID.fromString(p[1]);
                String now = field.show(catalog.get(field.section.type, id));
                if (now != null) sender.send(chatId, "Hozir: " + esc(now));
                steps.put(chatId, new Step.Editing(field.section, id, field));
                ask(chatId, field, CLEAR);
            }
            default -> onCatalogButton(chatId, p[0], Section.of(p[1]), p.length > 2 ? p[2] : null);
        }
    }

    private void onCatalogButton(long chatId, String action, Section s, String arg) {
        switch (action) {
            case "list" -> list(chatId, s, Integer.parseInt(arg));
            case "add" -> {
                Deque<Field> fields = new ArrayDeque<>(s.addSteps());
                steps.put(chatId, new Step.Adding(s, s.blank.get(), fields));
                ask(chatId, fields.getFirst(), SKIP);
            }
            case "view" -> view(chatId, s, UUID.fromString(arg));
            case "edit" -> editMenu(chatId, s, UUID.fromString(arg));
            case "onoff" -> {
                catalog.update(s.type, UUID.fromString(arg), e -> e.setIsActive(!e.getIsActive()));
                view(chatId, s, UUID.fromString(arg));
            }
            case "star" -> {
                catalog.update(PortfolioItem.class, UUID.fromString(arg), w -> w.setIsFeatured(!w.getIsFeatured()));
                view(chatId, s, UUID.fromString(arg));
            }
            case "del" -> sender.send(chatId, "🗑 <b>" + esc(catalog.get(s.type, UUID.fromString(arg)).title())
                            + "</b> rasmlari bilan butunlay o'chirilsinmi? Qaytarib bo'lmaydi.",
                    inline(row(button("🗑 Ha, o'chirilsin", key("delok", s, arg)), button("Yo'q", key("view", s, arg)))));
            case "delok" -> {
                catalog.delete(s.type, UUID.fromString(arg));
                steps.remove(chatId);
                sender.send(chatId, "🗑 O'chirildi.");
                list(chatId, s, 0);
            }
            case "imgs" -> images(chatId, s, UUID.fromString(arg));
            case "addimg" -> askPhotos(chatId, s, UUID.fromString(arg), "📸 Rasm yuboring.");
            case "imgdel" -> images(chatId, s, catalog.deleteImage(s.type, UUID.fromString(arg)));
            case "imgtop" -> images(chatId, s, catalog.makePrimary(s.type, UUID.fromString(arg)));
            default -> sender.send(chatId, "Bu tugma eskirgan.", MENU);
        }
    }

    private static String key(String action, Section s, Object arg) { return action + ":" + s.code + ":" + arg; }

    // ─── Katalog ─────────────────────────────────────────────────────────────

    private void list(long chatId, Section s, int page) {
        long total = catalog.count(s.type);
        List<InlineKeyboardRow> rows = new ArrayList<>();
        for (CatalogEntry e : catalog.list(s.type, page, PAGE_SIZE)) {
            rows.add(row(button((e.getIsActive() ? "" : "🙈 ") + e.title(), key("view", s, e.getId()))));
        }
        List<InlineKeyboardButton> nav = new ArrayList<>();
        if (page > 0) nav.add(button("⬅", key("list", s, page - 1)));
        if ((page + 1L) * PAGE_SIZE < total) nav.add(button("➡", key("list", s, page + 1)));
        if (!nav.isEmpty()) rows.add(new InlineKeyboardRow(nav));
        rows.add(row(button("➕ Qo'shish", "add:" + s.code)));
        sender.send(chatId, "<b>" + s.label + "</b>: " + total, inline(rows));
    }

    private void view(long chatId, Section s, UUID id) {
        CatalogEntry entry = catalog.get(s.type, id);
        StringBuilder text = new StringBuilder("<b>").append(esc(entry.title())).append("</b>\n")
                .append(entry.getIsActive() ? "👁 Saytda ko'rinadi" : "🙈 Saytdan yashirilgan");
        if (entry instanceof PortfolioItem w && w.getIsFeatured()) text.append(" · ⭐ Bosh sahifada");
        text.append('\n');
        List<String> empty = new ArrayList<>();
        for (Field f : s.fields()) {
            String value = f.show(entry);
            if (value == null) empty.add(f.label);
            else text.append("\n<b>").append(esc(f.label)).append(":</b> ").append(esc(cut(value, 300)));
        }
        if (!empty.isEmpty()) text.append("\n\n<i>To'ldirilmagan: ").append(esc(String.join(", ", empty))).append("</i>");

        List<InlineKeyboardRow> rows = new ArrayList<>();
        rows.add(row(button("✏️ Tahrirlash", key("edit", s, id)), button("📸 Rasmlar (" + imagesOf(entry).size() + ")", key("imgs", s, id))));
        rows.add(row(button(entry.getIsActive() ? "🙈 Yashirish" : "👁 Ko'rsatish", key("onoff", s, id)), button("🗑 O'chirish", key("del", s, id))));
        if (entry instanceof PortfolioItem w) rows.add(row(button(w.getIsFeatured() ? "Bosh sahifadan olish" : "⭐ Bosh sahifaga", key("star", s, id))));
        rows.add(row(button("⬅ Ro'yxat", key("list", s, 0))));
        sender.send(chatId, text.toString(), inline(rows));
    }

    private void editMenu(long chatId, Section s, UUID id) {
        List<InlineKeyboardRow> rows = new ArrayList<>();
        List<Field> fields = s.fields();
        for (int i = 0; i < fields.size(); i += 2) {
            rows.add(new InlineKeyboardRow(fields.subList(i, Math.min(i + 2, fields.size())).stream()
                    .map(f -> button(f.label, "set:" + id + ":" + f.name())).toList()));
        }
        rows.add(row(button("⬅ Orqaga", key("view", s, id))));
        sender.send(chatId, "✏️ <b>" + esc(catalog.get(s.type, id).title()) + "</b>: nimani o'zgartirasiz?", inline(rows));
    }

    // ─── Rasmlar ─────────────────────────────────────────────────────────────

    private record Image(UUID id, String url, boolean primary) {}

    private static List<Image> imagesOf(CatalogEntry entry) {
        return switch (entry) {
            case Product p -> p.getImages().stream().map(i -> new Image(i.getId(), i.getUrl(), i.getIsPrimary())).toList();
            case PortfolioItem w -> w.getImages().stream().map(i -> new Image(i.getId(), i.getUrl(), i.getIsPrimary())).toList();
            case Certificate c when c.getImageUrl() != null -> List.of(new Image(c.getId(), c.getImageUrl(), true));
            default -> List.of();
        };
    }

    private void images(long chatId, Section s, UUID id) {
        CatalogEntry entry = catalog.get(s.type, id);
        StringBuilder text = new StringBuilder("📸 <b>").append(esc(entry.title())).append("</b>\n");
        List<InlineKeyboardRow> rows = new ArrayList<>();
        int n = 0;
        for (Image image : imagesOf(entry)) {
            n++;
            String name = esc(image.url().substring(image.url().lastIndexOf('/') + 1));
            text.append('\n').append(n).append(". ").append(image.url().startsWith("http") ? "<a href=\"" + esc(image.url()) + "\">" + name + "</a>" : name);
            if (image.primary()) text.append(" ⭐");
            InlineKeyboardButton delete = button("🗑 " + n + "-rasm", key("imgdel", s, image.id()));
            rows.add(image.primary() ? row(delete) : row(button("⭐ " + n + "-rasm asosiy", key("imgtop", s, image.id())), delete));
        }
        if (n == 0) text.append("\nHali rasm yo'q.");
        rows.add(row(button(s == Section.CERTIFICATE && n > 0 ? "🔄 Almashtirish" : "➕ Rasm qo'shish", key("addimg", s, id)),
                button("⬅ Orqaga", key("view", s, id))));
        sender.send(chatId, text.toString(), inline(rows));
    }

    private void askPhotos(long chatId, Section s, UUID id, String text) {
        steps.put(chatId, new Step.Photos(s, id));
        sender.send(chatId, text + (s == Section.CERTIFICATE ? "" : " Bir nechta bo'lishi mumkin.")
                + "\nTugagach «" + DONE + "» ni bosing.", keyboard(List.of(DONE)));
    }

    private void onPhoto(long chatId, Message message) throws Exception {
        if (!(steps.get(chatId) instanceof Step.Photos step)) {
            sender.send(chatId, "Rasm qo'shish uchun avval yozuvni ochib, «📸 Rasmlar» ni bosing.");
            return;
        }
        String fileId;
        if (message.hasPhoto()) {
            fileId = message.getPhoto().stream().max(Comparator.comparingInt(PhotoSize::getWidth)).orElseThrow().getFileId();
        } else { // "fayl sifatida" yuborilgan rasm: sifati yaxshiroq
            var doc = message.getDocument();
            if (doc.getMimeType() == null || !doc.getMimeType().startsWith("image/")) throw new IllegalArgumentException("Faqat rasm yuboring.");
            if (doc.getFileSize() != null && doc.getFileSize() > 10 * 1024 * 1024) throw new IllegalArgumentException("Rasm 10 MB dan oshmasin.");
            fileId = doc.getFileId();
        }
        byte[] bytes;
        try (InputStream in = telegram.downloadFileAsStream(telegram.execute(new GetFile(fileId)))) {
            bytes = in.readAllBytes();
        }
        int count = catalog.addImage(step.section().type, step.id(), bytes, step.section().folder);
        sender.send(chatId, "✅ Rasm saqlandi" + (step.section() == Section.CERTIFICATE ? "." : ". Jami: " + count));
    }

    // ─── Boshqa ──────────────────────────────────────────────────────────────

    private void stats(long chatId) {
        sender.send(chatId, """
                📊 <b>Statistika</b> (saytda ko'rinadigani / jami)

                📦 Mahsulotlar: %d / %d
                🖼 Ishlar: %d / %d
                🏅 Yutuqlar: %d / %d

                📨 Murojaatlar: %d
                🆕 Yangi: %d
                🏁 Yakunlangan: %d""".formatted(
                products.countByIsActiveTrue(), products.count(), works.countByIsActiveTrue(), works.count(),
                certificates.countByIsActiveTrue(), certificates.count(),
                contacts.count(), contacts.countByStatus(ContactStatus.NEW), contacts.countByStatus(ContactStatus.COMPLETED)), MENU);
    }

    /** Tugmadagi "yuklanmoqda" belgisini o'chiradi. */
    private void answer(String callbackId) {
        try { telegram.execute(new AnswerCallbackQuery(callbackId)); } catch (Exception e) { log.debug("Callback javobi ketmadi", e); }
    }
}
