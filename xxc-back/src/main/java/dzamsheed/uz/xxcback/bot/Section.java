package dzamsheed.uz.xxcback.bot;

import dzamsheed.uz.xxcback.domain.entity.CatalogEntry;
import dzamsheed.uz.xxcback.domain.entity.Certificate;
import dzamsheed.uz.xxcback.domain.entity.PortfolioItem;
import dzamsheed.uz.xxcback.domain.entity.Product;
import lombok.RequiredArgsConstructor;

import java.util.Arrays;
import java.util.List;
import java.util.function.Supplier;

/** Botdagi katalog bo'limlari. Kod (p, w, c) tugma ma'lumotida ishlatiladi. */
@RequiredArgsConstructor
public enum Section {
    PRODUCT("p", "📦 Mahsulotlar", "products", Product.class, () -> Product.builder().build()),
    WORK("w", "🖼 Ishlar", "portfolio", PortfolioItem.class, () -> PortfolioItem.builder().build()),
    CERTIFICATE("c", "🏅 Yutuqlar", "certificates", Certificate.class, () -> Certificate.builder().build());

    final String code;
    final String label;
    /** MediaStorage papkasi */
    final String folder;
    final Class<? extends CatalogEntry> type;
    final Supplier<CatalogEntry> blank;

    /** Yangi yozuv qo'shishda ketma-ket so'raladigan maydonlar. Qolgani keyin tahrirlanadi. */
    List<Field> addSteps() {
        return switch (this) {
            case PRODUCT -> List.of(Field.P_NAME_UZ, Field.P_CATEGORY, Field.P_PRICE, Field.P_STOCK);
            case WORK -> List.of(Field.W_TITLE_UZ, Field.W_CATEGORY, Field.W_YEAR);
            case CERTIFICATE -> List.of(Field.C_TITLE_UZ, Field.C_TYPE, Field.C_YEAR, Field.C_ISSUER);
        };
    }

    List<Field> fields() {
        return Arrays.stream(Field.values()).filter(f -> f.section == this).toList();
    }

    static Section of(String code) {
        return Arrays.stream(values()).filter(s -> s.code.equals(code)).findFirst().orElseThrow();
    }
}
