package com.balikuep.item;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/** Everyone can search and view posts (see SecurityConfig). The rest needs a signed-in user. */
@RestController
@RequestMapping("/api/items")
public class ItemController {

    private final ItemService items;

    public ItemController(ItemService items) {
        this.items = items;
    }

    @GetMapping
    public ItemPage search(@Valid @ModelAttribute ItemSearch search, @RequestParam(defaultValue = "1") int page,
                           @AuthenticationPrincipal Jwt token) {
        return items.search(search, page, userId(token));
    }

    @GetMapping("/mine")
    public List<ItemResponse> mine(@AuthenticationPrincipal Jwt token) {
        return items.mine(userId(token));
    }

    @GetMapping("/{id}")
    public ItemResponse view(@PathVariable Long id, @AuthenticationPrincipal Jwt token) {
        boolean admin = token != null && "ADMIN".equals(token.getClaimAsString("role"));
        return items.view(id, userId(token), admin);
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public ItemResponse create(@Valid @ModelAttribute ItemRequest request,
                               @RequestParam(required = false) MultipartFile photo,
                               @AuthenticationPrincipal Jwt token) {
        return items.create(request, photo, userId(token));
    }

    @PutMapping(path = "/{id}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ItemResponse edit(@PathVariable Long id, @Valid @ModelAttribute ItemRequest request,
                             @RequestParam(required = false) MultipartFile photo,
                             @RequestParam(defaultValue = "false") boolean removePhoto,
                             @AuthenticationPrincipal Jwt token) {
        return items.edit(id, request, photo, removePhoto, userId(token));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id, @AuthenticationPrincipal Jwt token) {
        items.delete(id, userId(token));
    }

    @PatchMapping("/{id}/resolve")
    public ItemResponse resolve(@PathVariable Long id, @AuthenticationPrincipal Jwt token) {
        return items.resolve(id, userId(token));
    }

    /** Null for a guest. */
    private static Long userId(Jwt token) {
        return token == null ? null : Long.valueOf(token.getSubject());
    }
}
