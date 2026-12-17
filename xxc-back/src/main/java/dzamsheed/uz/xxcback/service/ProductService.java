package dzamsheed.uz.xxcback.service;

import dzamsheed.uz.xxcback.domain.entity.Product;
import dzamsheed.uz.xxcback.domain.enums.Availability;
import dzamsheed.uz.xxcback.domain.enums.Category;
import dzamsheed.uz.xxcback.dto.response.PageResponse;
import dzamsheed.uz.xxcback.dto.response.ProductResponse;
import dzamsheed.uz.xxcback.exception.NotFoundException;
import dzamsheed.uz.xxcback.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import dzamsheed.uz.xxcback.util.Pages;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ProductService {

    private final ProductRepository productRepository;

    public PageResponse<ProductResponse> findAll(Category category, Availability availability,
                                                 int page, int size, String sort) {
        Pageable pageable = buildPageable(page, size, sort);
        Page<Product> result;
        if (category != null && availability != null) {
            result = productRepository.findByCategoryAndAvailabilityAndIsActiveTrue(category, availability, pageable);
        } else if (category != null) {
            result = productRepository.findByCategoryAndIsActiveTrue(category, pageable);
        } else if (availability != null) {
            result = productRepository.findByAvailabilityAndIsActiveTrue(availability, pageable);
        } else {
            result = productRepository.findByIsActiveTrue(pageable);
        }
        return PageResponse.from(result.map(ProductResponse::from));
    }

    public ProductResponse findById(UUID id) {
        return productRepository.findByIdAndIsActiveTrue(id)
                .map(ProductResponse::from)
                .orElseThrow(() -> new NotFoundException("Product not found: " + id));
    }

    private Pageable buildPageable(int page, int size, String sort) {
        Sort sortOrder = switch (sort != null ? sort : "") {
            case "price_asc" -> Sort.by(Sort.Order.asc("price").nullsLast());
            case "price_desc" -> Sort.by(Sort.Order.desc("price").nullsLast());
            default -> Sort.by("createdAt").descending();
        };
        return Pages.of(page, size, sortOrder);
    }
}
