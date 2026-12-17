package com.balikuep.category;

import com.balikuep.common.ApiException;
import com.balikuep.item.ItemRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.function.Supplier;

/** Adds, renames, and deletes categories, for administrators (FR-6.3). */
@Service
public class CategoryService {

    private final CategoryRepository categories;
    private final ItemRepository items;
    private final TransactionTemplate transaction;

    public CategoryService(CategoryRepository categories, ItemRepository items, TransactionTemplate transaction) {
        this.categories = categories;
        this.items = items;
        this.transaction = transaction;
    }

    public CategoryResponse add(CategoryRequest request) {
        return withUniqueName(() -> categories.saveAndFlush(new Category(request.name())));
    }

    /** Posts keep their category, so they show the new name at once. */
    public CategoryResponse rename(Long id, CategoryRequest request) {
        return withUniqueName(() -> transaction.execute(status -> {
            Category category = lock(id);
            category.setName(request.name());
            return categories.saveAndFlush(category);
        }));
    }

    public void delete(Long id) {
        transaction.executeWithoutResult(status -> {
            // A post that is being saved in this category either counts below, or fails in ItemService
            Category category = lock(id);
            long posts = items.countByCategoryId(id);
            if (posts > 0) {
                throw new ApiException(HttpStatus.CONFLICT, "This category can't be deleted, because "
                        + (posts == 1 ? "1 post uses it." : posts + " posts use it.") + " Hidden posts count too.");
            }
            categories.delete(category);
        });
    }

    private Category lock(Long id) {
        return categories.findAndLockById(id).orElseThrow(() ->
                new ApiException(HttpStatus.NOT_FOUND, "This category doesn't exist or was deleted."));
    }

    /** The database compares names without looking at upper and lower case (see schema.sql). */
    private static CategoryResponse withUniqueName(Supplier<Category> save) {
        try {
            return CategoryResponse.from(save.get());
        } catch (DataIntegrityViolationException ex) {
            throw ApiException.field("name", "There is already a category with this name.");
        }
    }
}
