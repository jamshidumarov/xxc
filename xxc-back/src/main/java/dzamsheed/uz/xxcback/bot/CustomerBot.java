package dzamsheed.uz.xxcback.bot;

import dzamsheed.uz.xxcback.domain.entity.CatalogEntry;
import dzamsheed.uz.xxcback.domain.enums.ContactType;
import dzamsheed.uz.xxcback.repository.PortfolioItemRepository;
import dzamsheed.uz.xxcback.repository.ProductRepository;
import dzamsheed.uz.xxcback.service.ContactRateLimiter;
import dzamsheed.uz.xxcback.service.ContactService;
import dzamsheed.uz.xxcback.service.MediaStorage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.meta.api.objects.message.Message;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.ReplyKeyboardMarkup;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.KeyboardButton;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.KeyboardRow;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

import static dzamsheed.uz.xxcback.bot.BotSender.*;

/**
 * Admin bo'lmaganlar uchun: saytdagi forma kabi murojaat qoldirish. Murojaat bazaga yoziladi,
 * adminlarga ContactDesk saytdan kelganlari bilan bir xil yuboradi.
 *
 * Saytdan kirish: t.me/bot?start=p_{uuid} (mahsulot) yoki w_{uuid} (ish), shunda mavzu oldindan to'ladi.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class CustomerBot {

    static final String NEW = "📝 Murojaat qoldirish";
    static final String CANCEL = "❌ Bekor qilish";
    static final String SEND = "✅ Yuborish";
    private static final Map<String, ContactType> TYPES = new LinkedHashMap<>();
    static {
        TYPES.put("🛠 Buyurtma berish", ContactType.ORDER);
        TYPES.put("🛒 Tayyor mahsulot sotib olish", ContactType.PURCHASE);
        TYPES.put("🤝 Hamkorlik", ContactType.PARTNERSHIP);
        TYPES.put("💬 Savol", ContactType.OTHER);
    }
    /** Saytdagi formadagi bilan bir xil (ContactRequest). */
    private static final Pattern PHONE = Pattern.compile("^\\+?[0-9\\s\\-()]{9,20}$");
    private static final Pattern START = Pattern.compile("/start(?:@\\w+)?(?:\\s+([pw])_([0-9a-f-]{36}))?.*", Pattern.DOTALL);
    private static final int MAX_PHOTOS = 5;
    private static final int MAX_TEXT = 4000;
    /** xxc-front/src/config/site.js dagi PHONES bilan bir xil. */
    private static final String PHONES = "+998 94 611 76 06\n+998 94 174 76 62";

    private enum Stage { TYPE, NAME, PHONE, MESSAGE }

    private static final class Draft {
        Stage stage = Stage.TYPE;
        ContactType type;
        String about;
        String name;
        String phone;
        final StringBuilder text = new StringBuilder();
        final List<String> files = new ArrayList<>();
    }

    private final BotSender sender;
    private final ContactService contactService;
    private final ContactRateLimiter rateLimiter;
    private final MediaStorage media;
    private final ProductRepository products;
    private final PortfolioItemRepository works;

    /** Ilova qayta ishga tushsa yo'qoladi: mijoz qaytadan boshlaydi. */
    private final Map<Long, Draft> drafts = new ConcurrentHashMap<>();

    void process(Message m) {
        if (m == null || !m.isUserMessage()) return; // guruh va kanallarda jim turadi
        long chatId = m.getChatId();
        try {
            String text = m.hasText() ? m.getText().trim() : null;
            if (text != null && (text.startsWith("/start") || text.equals(NEW))) { start(chatId, text); return; }
            if (text != null && (text.equals(CANCEL) || text.startsWith("/"))) { cancel(chatId); return; }

            Draft d = drafts.get(chatId);
            if (d == null) { idle(chatId, "Murojaat qoldirish uchun pastdagi tugmani bosing."); return; }
            switch (d.stage) {
                case TYPE -> {
                    if (text == null || !TYPES.containsKey(text)) { askType(chatId); return; }
                    d.type = TYPES.get(text);
                    askName(chatId, m, d);
                }
                case NAME -> {
                    if (text == null || text.length() < 2 || text.length() > 100) { sender.send(chatId, "Ismingizni yozing (2–100 harf)."); return; }
                    d.name = text;
                    askPhone(chatId, d);
                }
                case PHONE -> {
                    String phone = m.hasContact() ? m.getContact().getPhoneNumber() : text;
                    if (phone != null && m.hasContact() && !phone.startsWith("+")) phone = "+" + phone;
                    if (phone == null || !PHONE.matcher(phone).matches()) {
                        sender.send(chatId, "Raqamni to'liq yozing, masalan <b>+998 90 123 45 67</b>, yoki «📱 Raqamimni yuborish» ni bosing.");
                        return;
                    }
                    d.phone = phone;
                    askMessage(chatId, d);
                }
                case MESSAGE -> onMessage(chatId, m, d, text);
            }
        } catch (IllegalArgumentException e) {
            sender.send(chatId, "⚠️ " + esc(e.getMessage()));
        } catch (Exception e) {
            log.error("Mijoz bilan suhbatda xato", e);
            sender.send(chatId, "❌ Xatolik yuz berdi. Qayta urinib ko'ring yoki qo'ng'iroq qiling:\n" + PHONES);
        }
    }

    private void start(long chatId, String text) {
        discard(drafts.remove(chatId));
        Draft d = new Draft();
        var match = START.matcher(text);
        if (match.matches() && match.group(1) != null) {
            UUID id = UUID.fromString(match.group(2));
            Optional<? extends CatalogEntry> entry = match.group(1).equals("p") ? products.findById(id) : works.findById(id);
            d.about = entry.filter(CatalogEntry::getIsActive).map(CatalogEntry::title).orElse(null);
            if (d.about != null) d.type = match.group(1).equals("p") ? ContactType.PURCHASE : ContactType.ORDER;
        }
        drafts.put(chatId, d);
        StringBuilder hello = new StringBuilder("""
                Assalomu alaykum! Bu <b>X&amp;X Ceramics</b> ustaxonasi.
                Koshin, gips lepka, tyaga va kulolchilik buyumlari.

                Bir nechta savolga javob bering, ustalar o'zlari siz bilan bog'lanadi.""");
        if (d.about != null) hello.append("\n\nMavzu: <b>").append(esc(d.about)).append("</b>");
        sender.send(chatId, hello.toString());
        if (d.type == null) askType(chatId); else askName(chatId, null, d);
    }

    private void askType(long chatId) {
        List<List<String>> rows = new ArrayList<>();
        TYPES.keySet().forEach(t -> rows.add(List.of(t)));
        rows.add(List.of(CANCEL));
        sender.send(chatId, "Qanday murojaat?", keyboard(rows));
    }

    private void askName(long chatId, Message m, Draft d) {
        d.stage = Stage.NAME;
        List<List<String>> rows = new ArrayList<>();
        var user = m == null ? null : m.getFrom();
        if (user != null && user.getFirstName() != null) {
            String full = (user.getFirstName() + " " + Objects.toString(user.getLastName(), "")).trim();
            if (full.length() >= 2 && full.length() <= 60) rows.add(List.of(full));
        }
        rows.add(List.of(CANCEL));
        sender.send(chatId, "Ismingiz?", keyboard(rows));
    }

    private void askPhone(long chatId, Draft d) {
        d.stage = Stage.PHONE;
        ReplyKeyboardMarkup kb = ReplyKeyboardMarkup.builder().resizeKeyboard(true).keyboard(List.of(
                new KeyboardRow(KeyboardButton.builder().text("📱 Raqamimni yuborish").requestContact(true).build()),
                new KeyboardRow(CANCEL))).build();
        sender.send(chatId, "Telefon raqamingiz? Pastdagi tugmani bosing yoki yozing: +998 90 123 45 67", kb);
    }

    private void askMessage(long chatId, Draft d) {
        d.stage = Stage.MESSAGE;
        sender.send(chatId, """
                Nima kerakligini yozing: buyum yoki ish turi, o'lchami, joyi, muddati.
                Namuna yoki joyning suratini ham yuborishingiz mumkin (%d tagacha).

                Tugagach «%s» ni bosing.""".formatted(MAX_PHOTOS, SEND), keyboard(List.of(SEND), List.of(CANCEL)));
    }

    private void onMessage(long chatId, Message m, Draft d, String text) throws Exception {
        if (SEND.equals(text)) { submit(chatId, m, d); return; }
        if (m.hasPhoto() || m.hasDocument()) {
            if (d.files.size() >= MAX_PHOTOS) throw new IllegalArgumentException("Ko'pi bilan " + MAX_PHOTOS + " ta rasm yuborish mumkin.");
            d.files.add(media.saveAttachment(sender.downloadImage(m), "image/jpeg"));
            if (m.getCaption() != null) append(d, m.getCaption());
            sender.send(chatId, "📎 Rasm qo'shildi (" + d.files.size() + "/" + MAX_PHOTOS + "). Yana yozing yoki «" + SEND + "» ni bosing.");
            return;
        }
        if (text == null) { sender.send(chatId, "Matn yoki rasm yuboring."); return; }
        append(d, text);
        sender.send(chatId, "Yozib oldim. Qo'shimcha bo'lsa yozing, bo'lmasa «" + SEND + "» ni bosing.");
    }

    private static void append(Draft d, String text) {
        if (d.text.length() + text.length() > MAX_TEXT) throw new IllegalArgumentException("Matn juda uzun, qisqaroq yozing.");
        if (!d.text.isEmpty()) d.text.append("\n\n");
        d.text.append(text.strip());
    }

    private void submit(long chatId, Message m, Draft d) {
        if (d.text.isEmpty() && d.files.isEmpty() && d.about == null) {
            sender.send(chatId, "Avval nima kerakligini yozing yoki rasm yuboring.");
            return;
        }
        if (!rateLimiter.tryAcquire("tg:" + chatId)) {
            sender.send(chatId, "Juda ko'p murojaat yubordingiz. Birozdan keyin urinib ko'ring yoki qo'ng'iroq qiling:\n" + PHONES);
            return;
        }
        String message = (d.about == null ? "" : "Mavzu: " + d.about + (d.text.isEmpty() ? "" : "\n\n")) + d.text;
        String username = m.getFrom() == null ? null : m.getFrom().getUserName();
        contactService.submitFromBot(d.name, d.phone, d.type, message, chatId, username, d.files);
        drafts.remove(chatId);
        idle(chatId, "✅ <b>Rahmat!</b> Murojaatingiz ustalarga yuborildi, tez orada bog'lanamiz.\n\nShoshilinch bo'lsa qo'ng'iroq qiling:\n" + PHONES);
    }

    private void cancel(long chatId) {
        boolean had = drafts.containsKey(chatId);
        discard(drafts.remove(chatId));
        idle(chatId, had ? "Bekor qilindi." : "Murojaat qoldirish uchun pastdagi tugmani bosing.");
    }

    private void idle(long chatId, String html) { sender.send(chatId, html, keyboard(List.of(NEW))); }

    /** Yuborilmagan murojaatning rasmlari diskda qolmasin. */
    private void discard(Draft d) {
        if (d != null) d.files.forEach(media::deleteAttachment);
    }
}
