package dzamsheed.uz.xxcback.service;

import dzamsheed.uz.xxcback.domain.entity.*;
import dzamsheed.uz.xxcback.exception.NotFoundException;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.hibernate.Hibernate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Katalogni o'zgartirish, faqat admin bot chaqiradi. Rasm fayllari diskdan faqat tranzaksiya
 * commit bo'lgandan keyin o'chadi (MediaStorage).
 */
@Service
@RequiredArgsConstructor
@Transactional
public class CatalogAdminService {

    private final EntityManager em;
    private final MediaStorage media;

    @Transactional(readOnly = true)
    public <E extends CatalogEntry> List<E> list(Class<E> type, int page, int size) {
        String order = type == Certificate.class ? "e.sortOrder, e.createdAt DESC" : "e.createdAt DESC";
        return em.createQuery("SELECT e FROM " + type.getSimpleName() + " e ORDER BY " + order + ", e.id", type)
                .setFirstResult(page * size).setMaxResults(size).getResultList();
    }

    @Transactional(readOnly = true)
    public long count(Class<? extends CatalogEntry> type) {
        return em.createQuery("SELECT count(e) FROM " + type.getSimpleName() + " e", Long.class).getSingleResult();
    }

    /** Yozuvni rasmlari bilan beradi. */
    @Transactional(readOnly = true)
    public <E extends CatalogEntry> E get(Class<E> type, UUID id) {
        E entry = find(type, id);
        if (entry instanceof Product p) Hibernate.initialize(p.getImages());
        if (entry instanceof PortfolioItem w) Hibernate.initialize(w.getImages());
        return entry;
    }

    public UUID create(CatalogEntry entry) {
        em.persist(entry);
        return entry.getId();
    }

    public <E extends CatalogEntry> void update(Class<E> type, UUID id, Consumer<? super E> change) {
        change.accept(find(type, id));
    }

    public void delete(Class<? extends CatalogEntry> type, UUID id) {
        CatalogEntry entry = find(type, id);
        switch (entry) {
            case Product p -> p.getImages().forEach(i -> media.deleteAfterCommit(i.getUrl()));
            case PortfolioItem w -> w.getImages().forEach(i -> media.deleteAfterCommit(i.getUrl()));
            case Certificate c -> media.deleteAfterCommit(c.getImageUrl());
            default -> throw new IllegalStateException("Noma'lum tur: " + type);
        }
        em.remove(entry);
    }

    /** Birinchi rasm asosiy bo'ladi. Yutuqda bitta rasm bo'ladi, yangisi eskisini almashtiradi. @return rasmlar soni */
    public int addImage(Class<? extends CatalogEntry> type, UUID id, byte[] image, String folder) {
        CatalogEntry entry = find(type, id);
        String url = media.saveImage(image, folder);
        switch (entry) {
            case Product p -> {
                int order = p.getImages().stream().mapToInt(ProductImage::getSortOrder).max().orElse(-1) + 1;
                p.getImages().add(ProductImage.builder().product(p).url(url)
                        .isPrimary(p.getImages().isEmpty()).sortOrder(order).build());
                return p.getImages().size();
            }
            case PortfolioItem w -> {
                int order = w.getImages().stream().mapToInt(PortfolioImage::getSortOrder).max().orElse(-1) + 1;
                w.getImages().add(PortfolioImage.builder().portfolioItem(w).url(url)
                        .isPrimary(w.getImages().isEmpty()).sortOrder(order).build());
                return w.getImages().size();
            }
            case Certificate c -> {
                media.deleteAfterCommit(c.getImageUrl());
                c.setImageUrl(url);
                return 1;
            }
            default -> throw new IllegalStateException("Noma'lum tur: " + type);
        }
    }

    /** Asosiy rasm o'chsa, qolganlarning birinchisi asosiy bo'ladi. @return rasm egasining id'si */
    public UUID deleteImage(Class<? extends CatalogEntry> type, UUID imageId) {
        if (type == Product.class) {
            ProductImage image = find(ProductImage.class, imageId);
            List<ProductImage> images = image.getProduct().getImages();
            images.removeIf(i -> i.getId().equals(imageId));
            if (image.getIsPrimary() && !images.isEmpty()) images.getFirst().setIsPrimary(true);
            media.deleteAfterCommit(image.getUrl());
            return image.getProduct().getId();
        }
        if (type == PortfolioItem.class) {
            PortfolioImage image = find(PortfolioImage.class, imageId);
            List<PortfolioImage> images = image.getPortfolioItem().getImages();
            images.removeIf(i -> i.getId().equals(imageId));
            if (image.getIsPrimary() && !images.isEmpty()) images.getFirst().setIsPrimary(true);
            media.deleteAfterCommit(image.getUrl());
            return image.getPortfolioItem().getId();
        }
        Certificate c = find(Certificate.class, imageId); // yutuqda rasm yozuvning o'zida
        media.deleteAfterCommit(c.getImageUrl());
        c.setImageUrl(null);
        return c.getId();
    }

    /** @return rasm egasining id'si */
    public UUID makePrimary(Class<? extends CatalogEntry> type, UUID imageId) {
        if (type == Product.class) {
            Product p = find(ProductImage.class, imageId).getProduct();
            p.getImages().forEach(i -> i.setIsPrimary(i.getId().equals(imageId)));
            return p.getId();
        }
        PortfolioItem w = find(PortfolioImage.class, imageId).getPortfolioItem();
        w.getImages().forEach(i -> i.setIsPrimary(i.getId().equals(imageId)));
        return w.getId();
    }

    private <T> T find(Class<T> type, UUID id) {
        T found = em.find(type, id);
        if (found == null) throw new NotFoundException(type.getSimpleName() + " topilmadi: " + id);
        return found;
    }
}
