package ma.digitalhub.catalog.service;

import lombok.RequiredArgsConstructor;
import ma.digitalhub.catalog.Category;
import ma.digitalhub.catalog.dto.CategoryDto;
import ma.digitalhub.catalog.repo.CategoryRepository;
import ma.digitalhub.shared.error.ConflictException;
import ma.digitalhub.shared.error.NotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class CategoryService {

    private final CategoryRepository categories;

    public List<CategoryDto> activeCategories() {
        return categories.findByIsActiveTrueOrderByPositionAsc().stream()
                .map(CategoryDto::from)
                .toList();
    }

    public Category requireBySlug(String slug) {
        return categories.findBySlugIgnoreCase(slug)
                .filter(Category::isActive)
                .orElseThrow(() -> NotFoundException.of("category", slug));
    }

    public Category requireById(UUID id) {
        return categories.findById(id)
                .orElseThrow(() -> NotFoundException.of("category", id));
    }

    @Transactional
    public CategoryDto create(String slug, String name, String description,
                              java.math.BigDecimal commissionRatePct, int position) {
        if (categories.existsBySlugIgnoreCase(slug)) {
            throw new ConflictException("CATEGORY_SLUG_TAKEN", "Category slug already exists");
        }
        Category category = new Category();
        category.setSlug(slug);
        category.setName(name);
        category.setDescription(description);
        if (commissionRatePct != null) {
            category.setCommissionRatePct(commissionRatePct);
        }
        category.setPosition(position);
        return CategoryDto.from(categories.save(category));
    }
}
