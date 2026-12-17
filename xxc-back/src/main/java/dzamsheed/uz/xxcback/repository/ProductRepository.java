package dzamsheed.uz.xxcback.repository;

import dzamsheed.uz.xxcback.domain.entity.Product;
import dzamsheed.uz.xxcback.domain.enums.Availability;
import dzamsheed.uz.xxcback.domain.enums.Category;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface ProductRepository extends JpaRepository<Product, UUID> {

    Optional<Product> findByIdAndIsActiveTrue(UUID id);

    Page<Product> findByIsActiveTrue(Pageable pageable);

    Page<Product> findByCategoryAndIsActiveTrue(Category category, Pageable pageable);

    Page<Product> findByAvailabilityAndIsActiveTrue(Availability availability, Pageable pageable);

    Page<Product> findByCategoryAndAvailabilityAndIsActiveTrue(Category category, Availability availability, Pageable pageable);

    long countByIsActiveTrue();
}
