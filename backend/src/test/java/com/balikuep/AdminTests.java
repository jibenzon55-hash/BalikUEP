package com.balikuep;

import com.balikuep.auth.TokenService;
import com.balikuep.category.Category;
import com.balikuep.category.CategoryRepository;
import com.balikuep.claim.Claim;
import com.balikuep.claim.ClaimRepository;
import com.balikuep.claim.ClaimStatus;
import com.balikuep.item.Item;
import com.balikuep.item.ItemRepository;
import com.balikuep.item.ItemRequest;
import com.balikuep.item.ItemStatus;
import com.balikuep.item.ItemType;
import com.balikuep.photo.Photo;
import com.balikuep.user.Role;
import com.balikuep.user.User;
import com.balikuep.user.UserRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Administration (FR-6). Fe posts, Ana claims. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AdminTests {

    @Autowired
    MockMvc mvc;
    @Autowired
    ObjectMapper json;
    @Autowired
    UserRepository users;
    @Autowired
    ItemRepository items;
    @Autowired
    ClaimRepository claims;
    @Autowired
    CategoryRepository categories;
    @Autowired
    TokenService tokens;

    Set<Long> firstCategories;
    User finder;
    User claimant;
    String fe;
    String ana;
    String admin;

    @BeforeEach
    void addUsers() {
        removeItemsAndUsers();
        firstCategories = new HashSet<>(categories.findAll().stream().map(Category::getId).toList());
        finder = users.save(new User("Fe Finder", "fe@example.com", "0917 000 0001", "hash", Role.USER));
        claimant = users.save(new User("Ana Owner", "ana@example.com", "0917 000 0002", "hash", Role.USER));
        fe = tokens.createToken(finder);
        ana = tokens.createToken(claimant);
        admin = tokens.createToken(users.findByEmail("admin@example.com").orElseThrow());
    }

    @AfterEach
    void clean() {
        removeItemsAndUsers();
        categories.deleteAll(categories.findAll().stream()
                .filter(category -> !firstCategories.contains(category.getId())).toList());
    }

    private void removeItemsAndUsers() {
        items.deleteAll();
        users.deleteAll(users.findAll().stream().filter(user -> user.getRole() == Role.USER).toList());
    }

    @Test
    void everythingIsOnlyForAdministrators() throws Exception {
        long item = addItem("Wallet", ItemStatus.OPEN, false).getId();
        long category = category("Keys").getId();
        for (String token : new String[] {null, fe}) {
            int expected = token == null ? 401 : 403;
            List<MockHttpServletRequestBuilder> requests = List.of(
                    get("/api/admin/stats"), get("/api/admin/items"), get("/api/admin/claims"),
                    body(patch("/api/admin/items/" + item + "/visibility"), Map.of("hidden", true)),
                    body(post("/api/admin/categories"), Map.of("name", "Toys")),
                    body(put("/api/admin/categories/" + category), Map.of("name", "Toys")),
                    delete("/api/admin/categories/" + category));
            for (MockHttpServletRequestBuilder request : requests) {
                send(request, token).andExpect(status().is(expected));
            }
        }
        assertThat(items.findById(item).orElseThrow().isHidden()).isFalse();
        assertThat(category("Keys").getId()).isEqualTo(category);
    }

    // Dashboard (FR-6.4)

    @Test
    void theDashboardCountsOpenPostsPendingClaimsAndReturnedItems() throws Exception {
        Item open = addItem("Open", ItemStatus.OPEN, false);
        Item hidden = addItem("Hidden", ItemStatus.OPEN, true);
        addItem("Reserved", ItemStatus.RESERVED, false);
        addItem("Resolved", ItemStatus.RESOLVED, false);
        addItem("Returned", ItemStatus.RETURNED, false);
        addItem("Returned and hidden", ItemStatus.RETURNED, true);
        addClaim(open, ClaimStatus.PENDING);
        addClaim(hidden, ClaimStatus.PENDING);
        addClaim(open, ClaimStatus.REJECTED);

        asAdmin(get("/api/admin/stats")).andExpect(status().isOk())
                .andExpect(jsonPath("$.openPosts").value(1))
                .andExpect(jsonPath("$.pendingClaims").value(2))
                .andExpect(jsonPath("$.returnedItems").value(2));
    }

    // Posts (FR-6.1 and FR-6.2)

    @Test
    void theListHasEveryPostWithItsOwner() throws Exception {
        addItem("Open", ItemStatus.OPEN, false);
        addItem("Returned", ItemStatus.RETURNED, false);
        addItem("Hidden", ItemStatus.OPEN, true);
        asAdmin(get("/api/admin/items")).andExpect(status().isOk())
                .andExpect(jsonPath("$.items[*].item.title", contains("Hidden", "Returned", "Open")))
                .andExpect(jsonPath("$.items[0].item.hidden").value(true))
                .andExpect(jsonPath("$.items[0].ownerName").value("Fe Finder"))
                .andExpect(jsonPath("$.items[0].ownerEmail").value("fe@example.com"))
                .andExpect(jsonPath("$.items[0].passwordHash").doesNotExist())
                .andExpect(jsonPath("$.totalItems").value(3));
    }

    @Test
    void theListCanBeFiltered() throws Exception {
        addItem("Black wallet", ItemStatus.OPEN, false);
        addItem("Red wallet", ItemStatus.RETURNED, false);
        addItem("Black bag", ItemStatus.OPEN, true);
        assertTitles("?q=black", "Black bag", "Black wallet");
        assertTitles("?q=WALLET black", "Black wallet");
        assertTitles("?hidden=true", "Black bag");
        assertTitles("?hidden=false&status=OPEN", "Black wallet");
        assertTitles("?status=RETURNED", "Red wallet");
        assertTitles("?type=LOST");
        asAdmin(get("/api/admin/items?status=LATER")).andExpect(status().isBadRequest());
    }

    @Test
    void theListHasTwelvePostsPerPage() throws Exception {
        for (int i = 0; i < 13; i++) {
            addItem("Post " + i, ItemStatus.OPEN, false);
        }
        asAdmin(get("/api/admin/items")).andExpect(jsonPath("$.items.length()").value(12))
                .andExpect(jsonPath("$.totalPages").value(2));
        asAdmin(get("/api/admin/items?page=2")).andExpect(jsonPath("$.items[*].item.title", contains("Post 0")))
                .andExpect(jsonPath("$.page").value(2));
        asAdmin(get("/api/admin/items?page=-5")).andExpect(jsonPath("$.page").value(1));
        asAdmin(get("/api/admin/items?page=2147483647")).andExpect(status().isOk())
                .andExpect(jsonPath("$.items").isEmpty());
    }

    @Test
    void aHiddenPostDisappearsForOthersUntilItIsRestored() throws Exception {
        long item = addItem("Wallet", ItemStatus.OPEN, false).getId();
        setHidden(item, true).andExpect(status().isOk()).andExpect(jsonPath("$.item.hidden").value(true));
        mvc.perform(get("/api/items")).andExpect(jsonPath("$.items").isEmpty());
        mvc.perform(get("/api/items/" + item)).andExpect(status().isNotFound());
        send(get("/api/items/" + item), ana).andExpect(status().isNotFound());
        send(get("/api/items/" + item), fe).andExpect(status().isOk()).andExpect(jsonPath("$.hidden").value(true));
        asAdmin(get("/api/items/" + item)).andExpect(status().isOk());
        // Hiding it twice is fine
        setHidden(item, true).andExpect(status().isOk());

        setHidden(item, false).andExpect(status().isOk()).andExpect(jsonPath("$.item.hidden").value(false));
        mvc.perform(get("/api/items")).andExpect(jsonPath("$.items.length()").value(1));
        send(get("/api/items/" + item), ana).andExpect(status().isOk());
    }

    @Test
    void anyStatusCanBeHiddenAndKeepsItsStatusAndClaims() throws Exception {
        for (ItemStatus status : ItemStatus.values()) {
            Item item = addItem("Post", status, false);
            addClaim(item, ClaimStatus.PENDING);
            setHidden(item.getId(), true).andExpect(jsonPath("$.item.status").value(status.name()));
            setHidden(item.getId(), false).andExpect(jsonPath("$.item.status").value(status.name()));
            assertThat(claims.findByItemIdAndStatus(item.getId(), ClaimStatus.PENDING)).hasSize(1);
        }
    }

    @Test
    void visibilityNeedsAValueAndAnExistingPost() throws Exception {
        long item = addItem("Wallet", ItemStatus.OPEN, false).getId();
        asAdmin(body(patch("/api/admin/items/" + item + "/visibility"), Map.of()))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.fields.hidden").exists());
        setHidden(999999, true).andExpect(status().isNotFound());
    }

    // Claims (FR-6.1)

    @Test
    void theClaimListHasEveryClaimAndBothPeople() throws Exception {
        Item visible = addItem("Visible", ItemStatus.OPEN, false);
        Item hidden = addItem("Hidden", ItemStatus.OPEN, true);
        addClaim(visible, ClaimStatus.REJECTED);
        addClaim(hidden, ClaimStatus.PENDING);

        asAdmin(get("/api/admin/claims")).andExpect(status().isOk())
                .andExpect(jsonPath("$.items[*].item.title", contains("Hidden", "Visible")))
                .andExpect(jsonPath("$.items[0].finder.email").value("fe@example.com"))
                .andExpect(jsonPath("$.items[0].claimant.email").value("ana@example.com"))
                .andExpect(jsonPath("$.items[0].answer").value("A red star"));
        asAdmin(get("/api/admin/claims?status=PENDING"))
                .andExpect(jsonPath("$.items[*].item.title", contains("Hidden")))
                .andExpect(jsonPath("$.totalItems").value(1));
        asAdmin(get("/api/admin/claims?status=COMPLETED")).andExpect(jsonPath("$.items").isEmpty());
        asAdmin(get("/api/admin/claims?status=LATER")).andExpect(status().isBadRequest());
    }

    @Test
    void theClaimListHasTwelveClaimsPerPage() throws Exception {
        for (int i = 0; i < 13; i++) {
            addClaim(addItem("Post " + i, ItemStatus.OPEN, false), ClaimStatus.PENDING);
        }
        for (String path : new String[] {"/api/admin/claims?page=2", "/api/admin/claims?status=PENDING&page=2"}) {
            asAdmin(get(path)).andExpect(jsonPath("$.items[*].item.title", contains("Post 0")))
                    .andExpect(jsonPath("$.totalPages").value(2)).andExpect(jsonPath("$.totalItems").value(13));
        }
    }

    // Categories (FR-6.3)

    @Test
    void aCategoryCanBeAddedRenamedAndDeleted() throws Exception {
        String reply = asAdmin(body(post("/api/admin/categories"), Map.of("name", "  Musical instruments ")))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.name").value("Musical instruments"))
                .andReturn().getResponse().getContentAsString();
        long id = json.readTree(reply).get("id").asLong();
        mvc.perform(get("/api/categories")).andExpect(jsonPath("$[*].name", hasItem("Musical instruments")));

        rename(id, "Instruments").andExpect(status().isOk()).andExpect(jsonPath("$.name").value("Instruments"));
        rename(id, "INSTRUMENTS").andExpect(status().isOk());
        asAdmin(delete("/api/admin/categories/" + id)).andExpect(status().isNoContent());
        mvc.perform(get("/api/categories")).andExpect(jsonPath("$[*].name", not(hasItem("INSTRUMENTS"))));

        asAdmin(delete("/api/admin/categories/" + id)).andExpect(status().isNotFound());
        rename(id, "Back again").andExpect(status().isNotFound());
        assertThat(categories.count()).isEqualTo(firstCategories.size());
    }

    @Test
    void aCategoryNeedsANewNameThatFits() throws Exception {
        for (String name : new String[] {" ", "x".repeat(61), "keys"}) {
            asAdmin(body(post("/api/admin/categories"), Map.of("name", name)))
                    .andExpect(status().isBadRequest()).andExpect(jsonPath("$.fields.name").exists());
            rename(category("Bags").getId(), name)
                    .andExpect(status().isBadRequest()).andExpect(jsonPath("$.fields.name").exists());
        }
        asAdmin(body(post("/api/admin/categories"), Map.of())).andExpect(status().isBadRequest());
        assertThat(category("Bags")).isNotNull();
        assertThat(categories.count()).isEqualTo(firstCategories.size());
    }

    @Test
    void aCategoryInUseCannotBeDeletedEvenWhenThePostIsHidden() throws Exception {
        Item item = addItem("Wallet", ItemStatus.RETURNED, true);
        long id = item.getCategory().getId();
        asAdmin(delete("/api/admin/categories/" + id)).andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", startsWith("This category can't be deleted, because 1 post uses it.")));
        assertThat(categories.existsById(id)).isTrue();
        rename(id, "Renamed").andExpect(status().isOk());
        asAdmin(get("/api/items/" + item.getId())).andExpect(jsonPath("$.category").value("Renamed"));
    }

    private Item addItem(String title, ItemStatus status, boolean hidden) {
        ItemRequest details = new ItemRequest(ItemType.FOUND, title, "Leather", null, "Library",
                LocalDate.of(2026, 12, 14), "What sticker is on the back?");
        Category category = categories.findAll().stream()
                .filter(one -> one.getName().equals("In use")).findFirst()
                .orElseGet(() -> categories.save(new Category("In use")));
        Item item = new Item(finder, details, category, new Photo("https://photos.test/1.jpg", "photo-1"));
        item.setStatus(status);
        item.setHidden(hidden);
        return items.save(item);
    }

    private void addClaim(Item item, ClaimStatus status) {
        Claim claim = new Claim(item, claimant, "A red star");
        if (status != ClaimStatus.PENDING) {
            claim.decide(status, finder, null);
        }
        claims.save(claim);
    }

    private Category category(String name) {
        return categories.findAll().stream().filter(one -> one.getName().equals(name)).findFirst().orElse(null);
    }

    private void assertTitles(String query, String... titles) throws Exception {
        asAdmin(get("/api/admin/items" + query)).andExpect(status().isOk())
                .andExpect(titles.length == 0 ? jsonPath("$.items").isEmpty()
                        : jsonPath("$.items[*].item.title", contains(titles)));
    }

    private ResultActions setHidden(long id, boolean hidden) throws Exception {
        return asAdmin(body(patch("/api/admin/items/" + id + "/visibility"), Map.of("hidden", hidden)));
    }

    private ResultActions rename(long id, String name) throws Exception {
        return asAdmin(body(put("/api/admin/categories/" + id), Map.of("name", name)));
    }

    private MockHttpServletRequestBuilder body(MockHttpServletRequestBuilder request, Object body) throws Exception {
        return request.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body));
    }

    private ResultActions asAdmin(MockHttpServletRequestBuilder request) throws Exception {
        return send(request, admin);
    }

    private ResultActions send(MockHttpServletRequestBuilder request, String token) throws Exception {
        return mvc.perform(token == null ? request : request.header("Authorization", "Bearer " + token));
    }
}
