package com.balikuep.admin;

import com.balikuep.category.CategoryRequest;
import com.balikuep.category.CategoryResponse;
import com.balikuep.category.CategoryService;
import com.balikuep.claim.ClaimRepository;
import com.balikuep.claim.ClaimResponse;
import com.balikuep.claim.ClaimService;
import com.balikuep.claim.ClaimStatus;
import com.balikuep.common.PageResponse;
import com.balikuep.item.AdminItemResponse;
import com.balikuep.item.AdminItemSearch;
import com.balikuep.item.ItemRepository;
import com.balikuep.item.ItemService;
import com.balikuep.item.ItemStatus;
import com.balikuep.item.VisibilityRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Administration (FR-6). SecurityConfig lets only administrators reach /api/admin. */
@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final ItemService items;
    private final ClaimService claims;
    private final CategoryService categories;
    private final ItemRepository itemRepository;
    private final ClaimRepository claimRepository;

    public AdminController(ItemService items, ClaimService claims, CategoryService categories,
                           ItemRepository itemRepository, ClaimRepository claimRepository) {
        this.items = items;
        this.claims = claims;
        this.categories = categories;
        this.itemRepository = itemRepository;
        this.claimRepository = claimRepository;
    }

    @GetMapping("/stats")
    public Stats stats() {
        return new Stats(
                itemRepository.countByStatusAndHiddenFalse(ItemStatus.OPEN),
                claimRepository.countByStatus(ClaimStatus.PENDING),
                itemRepository.countByStatus(ItemStatus.RETURNED));
    }

    @GetMapping("/items")
    public PageResponse<AdminItemResponse> items(@Valid @ModelAttribute AdminItemSearch search,
                                                 @RequestParam(defaultValue = "1") int page,
                                                 @AuthenticationPrincipal Jwt token) {
        return items.searchAll(search, page, userId(token));
    }

    @PatchMapping("/items/{id}/visibility")
    public AdminItemResponse setVisibility(@PathVariable Long id, @Valid @RequestBody VisibilityRequest request,
                                           @AuthenticationPrincipal Jwt token) {
        return items.setHidden(id, request.hidden(), userId(token));
    }

    /** Without a status, this lists every claim. */
    @GetMapping("/claims")
    public PageResponse<ClaimResponse> claims(@RequestParam(required = false) ClaimStatus status,
                                              @RequestParam(defaultValue = "1") int page,
                                              @AuthenticationPrincipal Jwt token) {
        return claims.all(status, page, userId(token));
    }

    @PostMapping("/categories")
    @ResponseStatus(HttpStatus.CREATED)
    public CategoryResponse addCategory(@Valid @RequestBody CategoryRequest request) {
        return categories.add(request);
    }

    @PutMapping("/categories/{id}")
    public CategoryResponse renameCategory(@PathVariable Long id, @Valid @RequestBody CategoryRequest request) {
        return categories.rename(id, request);
    }

    @DeleteMapping("/categories/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteCategory(@PathVariable Long id) {
        categories.delete(id);
    }

    private static Long userId(Jwt token) {
        return Long.valueOf(token.getSubject());
    }
}
