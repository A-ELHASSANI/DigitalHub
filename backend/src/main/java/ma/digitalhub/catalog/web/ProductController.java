package ma.digitalhub.catalog.web;

import lombok.RequiredArgsConstructor;
import ma.digitalhub.catalog.dto.ProductDetailDto;
import ma.digitalhub.catalog.dto.ProductSummaryDto;
import ma.digitalhub.catalog.service.ProductService;
import org.springframework.data.domain.Page;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/products")
@RequiredArgsConstructor
public class ProductController {

    private final ProductService productService;

    @GetMapping
    public Page<ProductSummaryDto> search(
            @RequestParam(name = "category", required = false) String category,
            @RequestParam(name = "q", required = false) String q,
            @RequestParam(name = "minPrice", required = false) BigDecimal minPrice,
            @RequestParam(name = "maxPrice", required = false) BigDecimal maxPrice,
            @RequestParam(name = "sort", defaultValue = "NEWEST") String sort,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "12") int size) {
        return productService.search(category, q, minPrice, maxPrice, sort, page, size);
    }

    @GetMapping("/{id}")
    public ProductDetailDto detail(@PathVariable UUID id) {
        return productService.publicDetail(id);
    }
}
