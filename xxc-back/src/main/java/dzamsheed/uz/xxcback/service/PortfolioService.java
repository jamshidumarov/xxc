package dzamsheed.uz.xxcback.service;

import dzamsheed.uz.xxcback.domain.entity.PortfolioItem;
import dzamsheed.uz.xxcback.domain.enums.Category;
import dzamsheed.uz.xxcback.dto.response.PageResponse;
import dzamsheed.uz.xxcback.dto.response.PortfolioResponse;
import dzamsheed.uz.xxcback.exception.NotFoundException;
import dzamsheed.uz.xxcback.repository.PortfolioItemRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import dzamsheed.uz.xxcback.util.Pages;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PortfolioService {

    private final PortfolioItemRepository portfolioItemRepository;

    public PageResponse<PortfolioResponse> findAll(Category category, int page, int size) {
        Pageable pageable = Pages.of(page, size, Sort.by("createdAt").descending());
        Page<PortfolioItem> result = category != null
                ? portfolioItemRepository.findByCategoryAndIsActiveTrue(category, pageable)
                : portfolioItemRepository.findByIsActiveTrue(pageable);
        return PageResponse.from(result.map(PortfolioResponse::from));
    }

    public List<PortfolioResponse> findFeatured() {
        return portfolioItemRepository.findByIsFeaturedTrueAndIsActiveTrueOrderByCreatedAtDesc()
                .stream().map(PortfolioResponse::from).toList();
    }

    public PortfolioResponse findById(UUID id) {
        return portfolioItemRepository.findByIdAndIsActiveTrue(id)
                .map(PortfolioResponse::from)
                .orElseThrow(() -> new NotFoundException("Portfolio item not found: " + id));
    }
}
