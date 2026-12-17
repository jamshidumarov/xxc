package dzamsheed.uz.xxcback.repository;

import dzamsheed.uz.xxcback.domain.entity.Contact;
import dzamsheed.uz.xxcback.domain.enums.ContactStatus;
import org.springframework.data.domain.Limit;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ContactRepository extends JpaRepository<Contact, UUID> {

    Page<Contact> findAllByOrderByCreatedAtDesc(Pageable pageable);

    Page<Contact> findByStatusOrderByCreatedAtDesc(ContactStatus status, Pageable pageable);

    long countByStatus(ContactStatus status);

    long countByTelegramNotifiedFalse();

    /** Hali Telegram'ga yuborilmagan murojaatlar, eskisidan boshlab. */
    @Query("SELECT c.id FROM Contact c WHERE c.telegramNotified = false ORDER BY c.createdAt")
    List<UUID> findPendingIds(Limit limit);

    @EntityGraph(attributePaths = "attachments")
    Optional<Contact> findWithAttachmentsById(UUID id);

    @Transactional
    @Modifying
    @Query("UPDATE Contact c SET c.telegramNotified = true WHERE c.id = :id")
    void markNotified(@Param("id") UUID id);

    @Transactional
    @Modifying
    @Query("UPDATE Contact c SET c.status = :status, c.updatedAt = CURRENT_TIMESTAMP WHERE c.id = :id")
    int updateStatus(@Param("id") UUID id, @Param("status") ContactStatus status);
}
