package dzamsheed.uz.xxcback.bot;

import dzamsheed.uz.xxcback.PostgresTestSupport;
import dzamsheed.uz.xxcback.domain.entity.*;
import dzamsheed.uz.xxcback.domain.enums.*;
import dzamsheed.uz.xxcback.repository.*;
import dzamsheed.uz.xxcback.service.CatalogAdminService;
import dzamsheed.uz.xxcback.service.MediaStorage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.telegram.telegrambots.meta.api.methods.GetFile;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.CallbackQuery;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.api.objects.chat.Chat;
import org.telegram.telegrambots.meta.api.objects.message.Message;
import org.telegram.telegrambots.meta.api.objects.PhotoSize;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.InlineKeyboardMarkup;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;
import org.telegram.telegrambots.meta.generics.TelegramClient;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** Admin bilan suhbatni boshidan oxirigacha o'tkazadi: faqat Telegram soxta, baza va fayllar haqiqiy. */
@SpringBootTest(properties = {"bot.admin-chat-ids=1, 2", "bot.contact-poll-interval-ms=3600000"})
class AdminBotTest extends PostgresTestSupport {

    @Autowired AdminBot bot;
    @Autowired BotSender sender;
    @Autowired CatalogAdminService catalog;
    @Autowired ProductRepository products;
    @Autowired CertificateRepository certificates;
    @Autowired ContactRepository contacts;
    @MockitoBean TelegramClient telegram;
    @Autowired MediaStorage media;

    final List<SendMessage> sent = new ArrayList<>();

    @BeforeEach
    void setUp() throws Exception {
        when(telegram.execute(any(SendMessage.class))).thenAnswer(i -> {
            SendMessage m = i.getArgument(0);
            m.validate();
            if (m.getReplyMarkup() instanceof InlineKeyboardMarkup kb) kb.getKeyboard().forEach(r -> r.forEach(b ->
                    assertThat(b.getCallbackData().getBytes(StandardCharsets.UTF_8).length).as(b.getCallbackData()).isLessThanOrEqualTo(64)));
            sent.add(m);
            return null;
        });
        when(telegram.execute(any(GetFile.class))).thenReturn(new org.telegram.telegrambots.meta.api.objects.File());
        when(telegram.downloadFileAsStream(any(org.telegram.telegrambots.meta.api.objects.File.class)))
                .thenAnswer(i -> new ByteArrayInputStream(jpeg()));
    }

    private static byte[] jpeg() throws Exception {
        var out = new java.io.ByteArrayOutputStream();
        javax.imageio.ImageIO.write(new java.awt.image.BufferedImage(1000, 500, java.awt.image.BufferedImage.TYPE_INT_RGB), "jpg", out);
        return out.toByteArray();
    }

    private boolean stored(String url) { return java.nio.file.Files.exists(media.publicDir().resolve(url.substring("/media/".length()))); }

    private void say(long chat, String text) {
        Message m = message(chat);
        m.setText(text);
        update(m);
    }

    private void photo() {
        Message m = message(1);
        m.setPhoto(List.of(new PhotoSize("f", "u", 10, 10, 1, null)));
        update(m);
    }

    private static Message message(long chat) {
        Message m = new Message();
        m.setChat(new Chat(chat, "private"));
        return m;
    }

    private void update(Message m) { Update u = new Update(); u.setMessage(m); bot.consume(List.of(u)); }

    private void press(long chat, String data) {
        CallbackQuery q = new CallbackQuery();
        q.setId("q"); q.setData(data); q.setMessage(message(chat));
        Update u = new Update(); u.setCallbackQuery(q);
        bot.consume(List.of(u));
    }

    private String last() { return sent.getLast().getText(); }

    @Test
    void productIsAddedEditedAndDeletedThroughChat() {
        press(1, "add:p");
        say(1, "Yulduz <koshin> & naqsh");
        say(1, "Yo'q kategoriya");
        assertThat(last()).contains("tugmalardan birini");
        say(1, "Koshin");
        say(1, "arzon");
        assertThat(last()).contains("raqam");
        say(1, "120 000");
        say(1, "Mavjud");
        photo(); photo();
        say(1, "✅ Tayyor");
        assertThat(last()).contains("Yulduz &lt;koshin&gt; &amp; naqsh").contains("120 000");

        UUID id = products.findAll().stream().filter(p -> p.getNameUz().startsWith("Yulduz")).findFirst().orElseThrow().getId();
        Product p = catalog.get(Product.class, id);
        assertThat(p.getCategory()).isEqualTo(Category.KERAMIKA);
        assertThat(p.getPrice()).isEqualTo(120_000);
        assertThat(p.getIsActive()).isTrue();
        assertThat(p.getImages()).extracting(ProductImage::getIsPrimary).containsExactly(true, false);

        List<ProductImage> images = List.copyOf(p.getImages());
        assertThat(images).allMatch(i -> stored(i.getUrl()));

        press(1, "set:" + id + ":P_NAME_RU"); say(1, "Изразец «Звезда»");
        press(1, "set:" + id + ":P_PRICE"); say(1, "🧹 Bo'sh qoldirish");
        press(1, "set:" + id + ":P_NAME_UZ"); say(1, "x".repeat(201));
        assertThat(last()).contains("juda uzun");
        say(1, "❌ Bekor qilish");
        press(1, "onoff:p:" + id);
        press(1, "imgs:p:" + id);
        press(1, "imgdel:p:" + p.getImages().getFirst().getId());
        p = catalog.get(Product.class, id);
        assertThat(p.getNameRu()).isEqualTo("Изразец «Звезда»");
        assertThat(p.getNameUz()).startsWith("Yulduz");
        assertThat(p.getPrice()).isNull();
        assertThat(p.getIsActive()).isFalse();
        assertThat(p.getImages()).hasSize(1).allMatch(ProductImage::getIsPrimary);
        String first = images.getFirst().getUrl(), second = images.getLast().getUrl();
        assertThat(stored(first)).isFalse();
        assertThat(stored(second)).isTrue();

        press(1, "del:p:" + id);
        assertThat(products.existsById(id)).isTrue();
        press(1, "delok:p:" + id);
        assertThat(products.existsById(id)).isFalse();
        assertThat(stored(second)).isFalse();
        press(1, "view:p:" + id);
        assertThat(last()).contains("topilmadi");
    }

    @Test
    void workCanBeFeaturedAndPrimaryImageChanged() {
        UUID id = catalog.create(PortfolioItem.builder().titleUz("Masjid").category(Category.LEPKA).build());
        press(1, "addimg:w:" + id); photo(); photo();
        say(1, "✅ Tayyor");
        press(1, "star:w:" + id);
        press(1, "imgtop:w:" + catalog.get(PortfolioItem.class, id).getImages().get(1).getId());
        PortfolioItem w = catalog.get(PortfolioItem.class, id);
        assertThat(w.getIsFeatured()).isTrue();
        assertThat(w.getImages()).extracting(PortfolioImage::getIsPrimary).containsExactly(false, true);
        catalog.delete(PortfolioItem.class, id);
    }

    @Test
    void certificateIsManagedWithSingleImage() {
        press(1, "add:c");
        say(1, "Sinov mukofoti"); say(1, "Mukofot"); say(1, "2025"); say(1, "⏭ O'tkazib yuborish");
        photo(); photo();
        say(1, "✅ Tayyor");
        Certificate c = certificates.findAll().stream().filter(x -> x.getTitleUz().equals("Sinov mukofoti")).findFirst().orElseThrow();
        assertThat(c.getType()).isEqualTo(CertificateType.AWARD);
        assertThat(c.getYear()).isEqualTo(2025);
        assertThat(c.getImageUrl()).matches("/media/certificates/.*-1000x500\\.jpg");
        assertThat(stored(c.getImageUrl())).isTrue();
        press(1, "imgdel:c:" + c.getId());
        assertThat(certificates.findById(c.getId()).orElseThrow().getImageUrl()).isNull();
        press(1, "delok:c:" + c.getId());
        assertThat(certificates.existsById(c.getId())).isFalse();
    }

    /** Har bir menyu, sahifa va maydon tugmasi ochiladi; 64 bayt chegarasi setUp'da tekshiriladi. */
    @Test
    void everyScreenOpens() {
        for (String menu : List.of("/start", "📨 Murojaatlar", "📊 Statistika")) say(1, menu);
        for (Section s : Section.values()) {
            say(1, s.label);
            press(1, "list:" + s.code + ":1");
            UUID id = catalog.list(s.type, 0, 1).getFirst().getId();
            for (String screen : List.of("view", "edit", "imgs", "del")) press(1, screen + ":" + s.code + ":" + id);
            for (Field f : s.fields()) press(1, "set:" + id + ":" + f);
        }
        press(1, "inbox:all:0");
        assertThat(sent).noneMatch(m -> m.getText().contains("Xatolik") || m.getText().contains("eskirgan"));
    }

    @Test
    void strangersCannotManageCatalog() {
        UUID id = products.findAll().getFirst().getId();
        press(99, "delok:p:" + id);
        assertThat(sent).isEmpty();
        say(99, "📦 Mahsulotlar");
        assertThat(last()).doesNotContain("Mahsulotlar:");
        assertThat(products.existsById(id)).isTrue();
    }

    /** Saytdagi mahsulotdan botga o'tgan mijoz: mavzu o'zi to'ladi, rasm bilan murojaat adminga yetadi. */
    @Test
    void customerLeavesRequestThroughBot() throws Exception {
        contacts.deleteAll();
        Product p = products.findAll().stream().filter(Product::getIsActive).findFirst().orElseThrow();
        var user = org.telegram.telegrambots.meta.api.objects.User.builder().id(77L).firstName("Ali").isBot(false).userName("ali_n").build();
        java.util.function.Consumer<Message> from = m -> { m.setFrom(user); update(m); };

        Message start = message(77); start.setText("/start p_" + p.getId()); from.accept(start);
        assertThat(sent.get(sent.size() - 2).getText()).contains(p.title());
        assertThat(last()).isEqualTo("Ismingiz?");
        Message name = message(77); name.setText("Ali"); from.accept(name);
        Message bad = message(77); bad.setText("123"); from.accept(bad);
        assertThat(last()).contains("to'liq yozing");
        Message phone = message(77);
        phone.setContact(org.telegram.telegrambots.meta.api.objects.Contact.builder().phoneNumber("998901234567").firstName("Ali").build());
        from.accept(phone);
        Message text = message(77); text.setText("Ikkita kerak, <b>tez</b>"); from.accept(text);
        Message pic = message(77); pic.setPhoto(List.of(new PhotoSize("f", "u", 10, 10, 1, null))); from.accept(pic);
        Message send = message(77); send.setText(CustomerBot.SEND); from.accept(send);
        assertThat(last()).contains("Rahmat");

        Contact c = contacts.findAll().getFirst();
        assertThat(c.getPhone()).isEqualTo("+998901234567");
        assertThat(c.getType()).isEqualTo(ContactType.PURCHASE);
        assertThat(c.getMessage()).startsWith("Mavzu: " + p.title()).endsWith("Ikkita kerak, <b>tez</b>");
        assertThat(c.getTelegramChatId()).isEqualTo(77L);

        new ContactDesk(new BotProperties("t", java.util.Set.of(1L)), contacts, sender, media).notifyPending();
        assertThat(last()).contains("tg://user?id=77").contains("@ali_n").contains("Fayllar: 1").contains("&lt;b&gt;tez");
        verify(telegram, times(1)).execute(any(org.telegram.telegrambots.meta.api.methods.send.SendDocument.class));
    }

    @Test
    void cancelledRequestLeavesNoFiles() throws Exception {
        say(78, "/start");
        say(78, "🛠 Buyurtma berish"); say(78, "Vali"); say(78, "+998 90 111 22 33");
        Message pic = message(78); pic.setPhoto(List.of(new PhotoSize("f", "u", 10, 10, 1, null))); update(pic);
        long before = contacts.count();
        say(78, CustomerBot.CANCEL);
        assertThat(contacts.count()).isEqualTo(before);
        try (var files = java.nio.file.Files.list(media.attachment("contacts/00000000-0000-0000-0000-000000000000.jpeg").getParent())) {
            assertThat(files.filter(f -> f.toString().endsWith(".jpeg"))).isEmpty();
        }
    }

    @Test
    void contactIsSentWithFilesUntilDeliveredAndOnlyOnce() throws Exception {
        contacts.deleteAll();
        Contact c = Contact.builder().name("Ali <b>").phone("+998900000000").type(ContactType.ORDER).message("m".repeat(5000)).build();
        c.getAttachments().add(ContactAttachment.builder().contact(c).url(media.saveAttachment(new byte[]{1}, "application/pdf")).build());
        contacts.save(c);
        ContactDesk desk = new ContactDesk(new BotProperties("t", java.util.Set.of(1L)), contacts, sender, media);

        doThrow(new TelegramApiException("offline")).when(telegram).execute(any(SendMessage.class));
        desk.notifyPending();
        assertThat(contacts.countByTelegramNotifiedFalse()).isEqualTo(1);

        reset(telegram); setUp();
        desk.notifyPending();
        desk.notifyPending();
        assertThat(sent).hasSize(2); // uzun matn ikki qismda, takror yuborilmagan
        assertThat(sent.getFirst().getText()).contains("Ali &lt;b&gt;").contains("Fayllar: 1");
        verify(telegram, times(1)).execute(any(org.telegram.telegrambots.meta.api.methods.send.SendDocument.class));
        assertThat(sent).allMatch(m -> m.getText().length() <= 4096);

        press(1, "status:" + c.getId() + ":PROCESSING");
        assertThat(contacts.findById(c.getId()).orElseThrow().getStatus()).isEqualTo(ContactStatus.PROCESSING);
        press(1, "contact:" + c.getId());
        assertThat(last()).contains("davomi");
    }
}
