package dzamsheed.uz.xxcback.service;

import dzamsheed.uz.xxcback.domain.entity.*;
import dzamsheed.uz.xxcback.domain.enums.*;
import dzamsheed.uz.xxcback.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;


@Component
@RequiredArgsConstructor
@Slf4j
public class DataInitializer implements ApplicationRunner {

    private final ContactRepository contactRepository;

    @Value("${app.seed.demo-data:false}")
    private boolean seedDemoData;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        // Katalog (mahsulot, portfolio, yutuqlar) Flyway V3 migratsiyasida. Bu yerda faqat soxta
        // murojaatlar, ular ham aniq so'ralganda (lokal sinov) qo'shiladi.
        if (seedDemoData && contactRepository.count() == 0) seedContacts();
    }

    private void save(Contact c) { contactRepository.save(c); }

    // ─── Contacts ─────────────────────────────────────────────────────────────

    private void seedContacts() {
        log.info("Murojaatlar seed qilinmoqda...");

        save(Contact.builder()
                .name("Alisher Toshmatov").phone("+998901234567").email("alisher@example.com")
                .type(ContactType.ORDER).status(ContactStatus.NEW)
                .message("Assalomu alaykum! To'yimiz uchun 50 ta piyola va 10 ta kosa buyurtma bermoqchimiz. Ular ustiga familiyamizni yozib berishingiz mumkinmi?")
                .build());

        save(Contact.builder()
                .name("Malika Yusupova").phone("+998935678901").email("malika.y@gmail.com")
                .type(ContactType.PURCHASE).status(ContactStatus.VIEWED)
                .message("Ko'k sirli vazalardan birini sotib olmoqchiman. Narxi qancha?")
                .build());

        save(Contact.builder()
                .name("Bobur Karimov").phone("+998971112233")
                .type(ContactType.ORDER).status(ContactStatus.PROCESSING)
                .message("Restoran uchun 100 ta idish kerak. Har bir idishga logotipimizni tushirib bera olasizmi? Termini 2 oy.")
                .build());

        save(Contact.builder()
                .name("Dilnoza Xasanova").phone("+998909876543").email("dilnoza@xasanova.uz")
                .type(ContactType.PARTNERSHIP).status(ContactStatus.COMPLETED)
                .message("Biz xalqaro savdo kompaniyasimiz. Mahsulotlaringizni Dubayga eksport qilish haqida gaplashmoqchimiz.")
                .build());

        save(Contact.builder()
                .name("Sardor Mirzayev").phone("+998885551122")
                .type(ContactType.PURCHASE).status(ContactStatus.NEW)
                .message("Ona kuniga sovg'a uchun chiroyli idish izlayapman. Narx diapazoni 100-200 ming so'm orasida.")
                .build());

        save(Contact.builder()
                .name("Gulnora Rahimova").phone("+998914443355").email("gulnora.r@mail.ru")
                .type(ContactType.OTHER).status(ContactStatus.NEW)
                .message("Master-klass o'tkazishingiz mumkinmi? Do'stlarim bilan kulolchilik o'rganmoqchimiz.")
                .build());

        log.info("Murojaatlar seed qilindi.");
    }
}
