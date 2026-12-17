package dzamsheed.uz.xxcback.bot;

import dzamsheed.uz.xxcback.domain.entity.CatalogEntry;
import dzamsheed.uz.xxcback.domain.entity.Certificate;
import dzamsheed.uz.xxcback.domain.entity.PortfolioItem;
import dzamsheed.uz.xxcback.domain.entity.Product;
import dzamsheed.uz.xxcback.domain.enums.Availability;
import dzamsheed.uz.xxcback.domain.enums.Category;
import dzamsheed.uz.xxcback.domain.enums.CertificateType;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Function;

/** Botda tahrirlanadigan maydonlar. Yangi maydon qo'shish uchun shu ro'yxatga bitta qator yetarli. */
public enum Field {
    P_NAME_UZ(Section.PRODUCT, "Nomi (UZ)", text(200), true, Product::getNameUz, Product::setNameUz),
    P_NAME_RU(Section.PRODUCT, "Nomi (RU)", text(200), false, Product::getNameRu, Product::setNameRu),
    P_NAME_EN(Section.PRODUCT, "Nomi (EN)", text(200), false, Product::getNameEn, Product::setNameEn),
    P_DESC_UZ(Section.PRODUCT, "Tavsif (UZ)", text(3000), false, Product::getDescriptionUz, Product::setDescriptionUz),
    P_DESC_RU(Section.PRODUCT, "Tavsif (RU)", text(3000), false, Product::getDescriptionRu, Product::setDescriptionRu),
    P_DESC_EN(Section.PRODUCT, "Tavsif (EN)", text(3000), false, Product::getDescriptionEn, Product::setDescriptionEn),
    P_CATEGORY(Section.PRODUCT, "Kategoriya", choice(Labels.CATEGORY), true, Product::getCategory, Product::setCategory),
    P_PRICE(Section.PRODUCT, "Narxi (so'm)", number(0, 2_000_000_000), false, Product::getPrice, Product::setPrice),
    P_STOCK(Section.PRODUCT, "Holati", choice(Labels.AVAILABILITY), true, Product::getAvailability, Product::setAvailability),
    P_CUSTOM(Section.PRODUCT, "Buyurtmaga yasaladi", choice(Labels.YES_NO), true, Product::getIsCustomOrder, Product::setIsCustomOrder),
    P_SIZE(Section.PRODUCT, "O'lchami", text(100), false, Product::getDimensions, Product::setDimensions),
    P_WEIGHT(Section.PRODUCT, "Og'irligi", text(50), false, Product::getWeight, Product::setWeight),
    P_MATERIAL(Section.PRODUCT, "Materiali", text(200), false, Product::getMaterial, Product::setMaterial),

    W_TITLE_UZ(Section.WORK, "Nomi (UZ)", text(200), true, PortfolioItem::getTitleUz, PortfolioItem::setTitleUz),
    W_TITLE_RU(Section.WORK, "Nomi (RU)", text(200), false, PortfolioItem::getTitleRu, PortfolioItem::setTitleRu),
    W_TITLE_EN(Section.WORK, "Nomi (EN)", text(200), false, PortfolioItem::getTitleEn, PortfolioItem::setTitleEn),
    W_DESC_UZ(Section.WORK, "Tavsif (UZ)", text(3000), false, PortfolioItem::getDescriptionUz, PortfolioItem::setDescriptionUz),
    W_DESC_RU(Section.WORK, "Tavsif (RU)", text(3000), false, PortfolioItem::getDescriptionRu, PortfolioItem::setDescriptionRu),
    W_DESC_EN(Section.WORK, "Tavsif (EN)", text(3000), false, PortfolioItem::getDescriptionEn, PortfolioItem::setDescriptionEn),
    W_CATEGORY(Section.WORK, "Kategoriya", choice(Labels.CATEGORY), true, PortfolioItem::getCategory, PortfolioItem::setCategory),
    W_YEAR(Section.WORK, "Yili", number(1900, 2100), false, PortfolioItem::getYear, PortfolioItem::setYear),

    C_TITLE_UZ(Section.CERTIFICATE, "Nomi (UZ)", text(300), true, Certificate::getTitleUz, Certificate::setTitleUz),
    C_TITLE_RU(Section.CERTIFICATE, "Nomi (RU)", text(300), false, Certificate::getTitleRu, Certificate::setTitleRu),
    C_TITLE_EN(Section.CERTIFICATE, "Nomi (EN)", text(300), false, Certificate::getTitleEn, Certificate::setTitleEn),
    C_DESC_UZ(Section.CERTIFICATE, "Tavsif (UZ)", text(3000), false, Certificate::getDescriptionUz, Certificate::setDescriptionUz),
    C_DESC_RU(Section.CERTIFICATE, "Tavsif (RU)", text(3000), false, Certificate::getDescriptionRu, Certificate::setDescriptionRu),
    C_DESC_EN(Section.CERTIFICATE, "Tavsif (EN)", text(3000), false, Certificate::getDescriptionEn, Certificate::setDescriptionEn),
    C_TYPE(Section.CERTIFICATE, "Turi", choice(Labels.CERTIFICATE_TYPE), true, Certificate::getType, Certificate::setType),
    C_YEAR(Section.CERTIFICATE, "Yili", number(1900, 2100), false, Certificate::getYear, Certificate::setYear),
    C_ISSUER(Section.CERTIFICATE, "Kim bergan", text(200), false, Certificate::getIssuedBy, Certificate::setIssuedBy),
    C_ORDER(Section.CERTIFICATE, "Tartib raqami (kichigi oldin)", number(0, 10_000), true, Certificate::getSortOrder, Certificate::setSortOrder);

    final Section section;
    final String label;
    final boolean required;
    private final Input<?> input;
    private final Function<CatalogEntry, Object> getter;
    private final BiConsumer<CatalogEntry, Object> setter;

    @SuppressWarnings("unchecked")
    <E extends CatalogEntry, V> Field(Section section, String label, Input<V> input, boolean required,
                                      Function<E, V> getter, BiConsumer<E, V> setter) {
        this.section = section;
        this.label = label;
        this.input = input;
        this.required = required;
        this.getter = e -> getter.apply((E) e);
        this.setter = (e, v) -> setter.accept((E) e, (V) v);
    }

    /** Admin yozgan matnni tekshirib yozuvga qo'yadi; null qiymatni bo'shatadi. Xato bo'lsa IllegalArgumentException. */
    void apply(CatalogEntry entry, String text) {
        if (text == null) {
            if (required) throw new IllegalArgumentException("Bu maydon majburiy.");
            setter.accept(entry, null);
        } else {
            setter.accept(entry, input.parse.apply(text.trim()));
        }
    }

    /** Odam o'qiydigan qiymat, bo'sh bo'lsa null. */
    String show(CatalogEntry entry) {
        Object value = getter.apply(entry);
        if (value == null || value.toString().isBlank()) return null;
        if (this == P_PRICE) return String.format("%,d", (Integer) value).replace(',', ' ').replace(' ', ' ');
        return input.labels.getOrDefault(value, value.toString());
    }

    /** Tanlanadigan maydon variantlari, erkin matn bo'lsa bo'sh ro'yxat. */
    List<String> options() { return List.copyOf(input.labels.values()); }

    private record Input<V>(Function<String, V> parse, Map<?, String> labels) {
        @SuppressWarnings("unchecked")
        private Input { labels = new LinkedHashMap<>((Map<Object, String>) labels); }
    }

    private static Input<String> text(int max) {
        return new Input<>(s -> {
            if (s.isBlank()) throw new IllegalArgumentException("Matn bo'sh bo'lmasin.");
            if (s.length() > max) throw new IllegalArgumentException("Matn juda uzun: " + s.length() + " belgi, ko'pi bilan " + max + ".");
            return s;
        }, Map.of());
    }

    private static Input<Integer> number(int min, int max) {
        return new Input<>(s -> {
            try {
                int n = Integer.parseInt(s.replaceAll("[\\s\\u00a0]", ""));
                if (n >= min && n <= max) return n;
            } catch (NumberFormatException ignored) { }
            throw new IllegalArgumentException("Faqat raqam kiriting (" + min + " dan " + max + " gacha).");
        }, Map.of());
    }

    private static <V> Input<V> choice(Map<V, String> labels) {
        return new Input<>(s -> labels.entrySet().stream().filter(e -> e.getValue().equals(s)).map(Map.Entry::getKey).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Pastdagi tugmalardan birini tanlang.")), labels);
    }

    /** Saytdagi nomlar bilan bir xil (xxc-front/src/i18n/uz.js). */
    private static final class Labels {
        static final Map<Category, String> CATEGORY = ordered(
                Category.KERAMIKA, "Koshin", Category.LEPKA, "Lepka", Category.TYAGA, "Tyaga",
                Category.KULOLCHILIK, "Kulolchilik", Category.SUVENIR, "Haykalcha va suvenir", Category.BUYURTMA, "Buyurtma asosida");
        static final Map<Availability, String> AVAILABILITY = ordered(
                Availability.AVAILABLE, "Mavjud", Availability.ORDER, "Buyurtma asosida", Availability.SOLD_OUT, "Tugagan");
        static final Map<CertificateType, String> CERTIFICATE_TYPE = ordered(
                CertificateType.AWARD, "Mukofot", CertificateType.ACHIEVEMENT, "Yutuq", CertificateType.CERTIFICATE, "Sertifikat");
        static final Map<Boolean, String> YES_NO = ordered(true, "Ha", false, "Yo'q");

        @SuppressWarnings("unchecked")
        private static <K> Map<K, String> ordered(Object... pairs) {
            Map<K, String> map = new LinkedHashMap<>();
            for (int i = 0; i < pairs.length; i += 2) map.put((K) pairs[i], (String) pairs[i + 1]);
            return map;
        }
    }
}
