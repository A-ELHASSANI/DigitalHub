package ma.digitalhub.catalog.web;

import lombok.RequiredArgsConstructor;
import ma.digitalhub.catalog.dto.CategoryDto;
import ma.digitalhub.catalog.service.CategoryService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/categories")
@RequiredArgsConstructor
public class CategoryController {

    private final CategoryService categoryService;

    @GetMapping
    public List<CategoryDto> list() {
        return categoryService.activeCategories();
    }

    @GetMapping("/{slug}")
    public CategoryDto bySlug(@PathVariable String slug) {
        return CategoryDto.from(categoryService.requireBySlug(slug));
    }
}
