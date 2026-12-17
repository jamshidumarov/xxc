package dzamsheed.uz.xxcback;

import dzamsheed.uz.xxcback.domain.entity.Product;
import dzamsheed.uz.xxcback.repository.ContactRepository;
import dzamsheed.uz.xxcback.repository.ProductRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
class XxcBackApplicationTests extends PostgresTestSupport {

    @Autowired WebApplicationContext context;
    @Autowired ProductRepository productRepository;
    @Autowired ContactRepository contactRepository;
    @Autowired dzamsheed.uz.xxcback.service.MediaStorage media;

    MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context).build();
    }

    private static RequestPostProcessor ip(String addr) {
        return req -> { req.setRemoteAddr(addr); return req; };
    }

    private static MockMultipartFile json(String body) {
        return new MockMultipartFile("data", "", MediaType.APPLICATION_JSON_VALUE, body.getBytes());
    }

    @Test
    void flywaySchemaMatchesEntitiesAndSeedUsesRelativeUrls() throws Exception {
        assertThat(productRepository.count()).isPositive();
        mvc.perform(get("/api/v1/products"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].images[*].url", everyItem(startsWith("/resources/"))));
    }

    /** Migratsiyadagi har bir /resources rasmi frontend'ning public/ papkasida bo'lishi shart. */
    @Test
    void everyCatalogImageExistsInFrontend() throws Exception {
        var sql = java.nio.file.Files.readString(java.nio.file.Path.of("src/main/resources/db/migration/V3__real_catalog.sql"));
        var names = java.util.regex.Pattern.compile("'\\{([a-z0-9,-]+)}'").matcher(sql).results()
                .flatMap(m -> java.util.Arrays.stream(m.group(1).split(","))).distinct().toList();
        assertThat(names).isNotEmpty().allSatisfy(name ->
                assertThat(java.nio.file.Path.of("../xxc-front/public/resources", name + ".jpg")).exists());
    }

    @Test
    void healthEndpointIsPublic() throws Exception {
        mvc.perform(get("/actuator/health")).andExpect(status().isOk());
    }

    /** Boshqaruv faqat bot orqali: yozish va admin manzillari umuman yo'q. */
    @Test
    void thereIsNoAdminApi() throws Exception {
        mvc.perform(post("/api/v1/auth/login")).andExpect(status().isNotFound());
        mvc.perform(get("/api/v1/stats")).andExpect(status().isNotFound());
        mvc.perform(get("/api/v1/contacts")).andExpect(status().isMethodNotAllowed());
        mvc.perform(post("/api/v1/products")).andExpect(status().isMethodNotAllowed());
        mvc.perform(delete("/api/v1/products/" + java.util.UUID.randomUUID())).andExpect(status().isMethodNotAllowed());
        mvc.perform(post("/api/v1/certificates")).andExpect(status().isMethodNotAllowed());
    }

    @Test
    void otherSitesCannotPostContacts() throws Exception {
        mvc.perform(multipart("/api/v1/contacts").file(json("{\"name\":\"Test\",\"phone\":\"+998901234567\",\"type\":\"ORDER\"}"))
                .header("Origin", "https://evil.example").with(ip("10.0.0.4"))).andExpect(status().isForbidden());
    }

    @Test
    void pageSizeIsCapped() throws Exception {
        mvc.perform(get("/api/v1/products").param("size", "1000000"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.size").value(100));
    }

    @Test
    void badEnumReturns400NotServerError() throws Exception {
        mvc.perform(get("/api/v1/products").param("category", "NOPE"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void inactiveProductIsHiddenFromPublic() throws Exception {
        Product p = productRepository.findAll().getFirst();
        p.setIsActive(false);
        productRepository.save(p);
        try {
            mvc.perform(get("/api/v1/products/" + p.getId())).andExpect(status().isNotFound());
        } finally {
            p.setIsActive(true);
            productRepository.save(p);
        }
    }

    @Test
    void contactIsSavedAndPendingTelegramNotification() throws Exception {
        long before = contactRepository.countByTelegramNotifiedFalse();
        mvc.perform(multipart("/api/v1/contacts").file(json(
                        "{\"name\":\"Test\",\"phone\":\"+998901234567\",\"type\":\"ORDER\",\"email\":\"\"}"))
                        .with(ip("10.0.0.1")))
                .andExpect(status().isCreated());
        assertThat(contactRepository.countByTelegramNotifiedFalse()).isEqualTo(before + 1);
    }

    @Test
    void honeypotSubmissionIsNotSaved() throws Exception {
        long before = contactRepository.count();
        mvc.perform(multipart("/api/v1/contacts").file(json(
                        "{\"name\":\"Bot\",\"phone\":\"+998901234567\",\"type\":\"ORDER\",\"website\":\"spam\"}"))
                        .with(ip("10.0.0.2")))
                .andExpect(status().isCreated());
        assertThat(contactRepository.count()).isEqualTo(before);
    }

    @Test
    void contactRejectsDisallowedFileType() throws Exception {
        mvc.perform(multipart("/api/v1/contacts")
                        .file(json("{\"name\":\"Test\",\"phone\":\"+998901234567\",\"type\":\"ORDER\"}"))
                        .file(new MockMultipartFile("files", "x.exe", "application/octet-stream", new byte[]{1}))
                        .with(ip("10.0.0.3")))
                .andExpect(status().isBadRequest());
    }

    /** Mijoz fayli saqlanadi, lekin saytdan ochilmaydi. */
    @Test
    void attachmentIsStoredPrivately() throws Exception {
        mvc.perform(multipart("/api/v1/contacts")
                        .file(json("{\"name\":\"Fayl\",\"phone\":\"+998901234567\",\"type\":\"ORDER\"}"))
                        .file(new MockMultipartFile("files", "../../x.pdf", "application/pdf", new byte[]{7}))
                        .with(ip("10.0.0.5")))
                .andExpect(status().isCreated());
        var saved = contactRepository.findAll().stream().filter(c -> c.getName().equals("Fayl")).findFirst().orElseThrow();
        String key = contactRepository.findWithAttachmentsById(saved.getId()).orElseThrow().getAttachments().getFirst().getUrl();
        assertThat(java.nio.file.Files.readAllBytes(media.attachment(key))).containsExactly(7);
        mvc.perform(get("/media/" + key)).andExpect(status().isNotFound());
        mvc.perform(get("/media/../private/" + key)).andExpect(status().is4xxClientError());
    }

    @Test
    void contactIsRateLimitedPerIp() throws Exception {
        String body = "{\"name\":\"Bot\",\"phone\":\"+998901234567\",\"type\":\"ORDER\",\"website\":\"x\"}";
        for (int i = 0; i < 3; i++) {
            mvc.perform(multipart("/api/v1/contacts").file(json(body)).with(ip("10.0.0.9")))
                    .andExpect(status().isCreated());
        }
        mvc.perform(multipart("/api/v1/contacts").file(json(body)).with(ip("10.0.0.9")))
                .andExpect(status().isTooManyRequests());
    }
}
