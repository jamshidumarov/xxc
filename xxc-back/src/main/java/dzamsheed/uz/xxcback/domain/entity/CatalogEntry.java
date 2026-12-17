package dzamsheed.uz.xxcback.domain.entity;

import java.util.UUID;

/** Bot orqali boshqariladigan katalog yozuvi: mahsulot, qilingan ish yoki yutuq. */
public interface CatalogEntry {
    UUID getId();
    String title();
    Boolean getIsActive();
    void setIsActive(Boolean active);
}
