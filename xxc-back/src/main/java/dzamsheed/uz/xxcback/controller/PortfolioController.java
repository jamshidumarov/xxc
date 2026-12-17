package dzamsheed.uz.xxcback.controller;

import dzamsheed.uz.xxcback.domain.enums.Category;
import dzamsheed.uz.xxcback.dto.response.PageResponse;
import dzamsheed.uz.xxcback.dto.response.PortfolioResponse;
import dzamsheed.uz.xxcback.service.PortfolioService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/portfolio")
@RequiredArgsConstructor
public class PortfolioController {

    private final PortfolioService portfolioService;

    @GetMapping
    public ResponseEntity<PageResponse<PortfolioResponse>> getAll(
            @RequestParam(required = false) Category category,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "12") int size
    ) {
        return ResponseEntity.ok(portfolioService.findAll(category, page, size));
    }

    @GetMapping("/featured")
    public ResponseEntity<List<PortfolioResponse>> getFeatured() {
        return ResponseEntity.ok(portfolioService.findFeatured());
    }

    @GetMapping("/{id}")
    public ResponseEntity<PortfolioResponse> getById(@PathVariable UUID id) {
        return ResponseEntity.ok(portfolioService.findById(id));
    }
}
