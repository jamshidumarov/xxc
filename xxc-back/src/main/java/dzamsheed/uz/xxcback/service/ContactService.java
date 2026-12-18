package dzamsheed.uz.xxcback.service;

import dzamsheed.uz.xxcback.domain.entity.Contact;
import dzamsheed.uz.xxcback.domain.entity.ContactAttachment;
import dzamsheed.uz.xxcback.domain.enums.ContactType;
import dzamsheed.uz.xxcback.dto.request.ContactRequest;
import dzamsheed.uz.xxcback.repository.ContactRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
@Slf4j
public class ContactService {

    private final ContactRepository contactRepository;
    private final MediaStorage media;

    @Value("${app.contact.max-files:5}")
    private int maxFiles;

    /**
     * Saytdan kelgan murojaatni saqlaydi. Fayllar turi va soni tekshiriladi;
     * honeypot to'ldirilgan bo'lsa (spam-bot) hech narsa saqlanmaydi.
     */
    @Transactional
    public void submit(ContactRequest request, List<MultipartFile> files) {
        if (request.website() != null && !request.website().isBlank()) {
            log.info("Honeypot ishladi — murojaat saqlanmadi");
            return;
        }

        List<MultipartFile> nonEmpty = files == null ? List.of()
                : files.stream().filter(f -> f != null && !f.isEmpty()).toList();
        if (nonEmpty.size() > maxFiles) {
            throw new IllegalArgumentException("Ko'pi bilan " + maxFiles + " ta fayl yuborish mumkin");
        }
        nonEmpty.forEach(ContactService::assertAllowedType);

        Contact contact = Contact.builder()
                .name(request.name().trim())
                .phone(request.phone().trim())
                .email(request.email() == null || request.email().isBlank() ? null : request.email().trim())
                .type(request.type())
                .message(request.message())
                .build();

        for (MultipartFile file : nonEmpty) {
            contact.getAttachments().add(ContactAttachment.builder()
                    .contact(contact)
                    .url(save(file))
                    .build());
        }

        contactRepository.save(contact);
    }

    /** Bot orqali kelgan murojaat. Rasmlar MediaStorage'ga allaqachon yozilgan (kalitlari). */
    @Transactional
    public void submitFromBot(String name, String phone, ContactType type, String message, long chatId, String username, List<String> files) {
        Contact contact = Contact.builder().name(name).phone(phone).type(type).message(message.isBlank() ? null : message)
                .telegramChatId(chatId).telegramUsername(username).build();
        files.forEach(key -> contact.getAttachments().add(ContactAttachment.builder().contact(contact).url(key).build()));
        contactRepository.save(contact);
    }

    private String save(MultipartFile file) {
        try {
            return media.saveAttachment(file.getBytes(), file.getContentType());
        } catch (IOException e) {
            throw new UncheckedIOException("Faylni o'qib bo'lmadi", e);
        }
    }

    private static void assertAllowedType(MultipartFile file) {
        String type = file.getContentType();
        if (type == null || !(type.startsWith("image/") || type.equals("application/pdf"))) {
            throw new IllegalArgumentException("Faqat rasm yoki PDF fayl yuborish mumkin");
        }
    }
}
