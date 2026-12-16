package com.balikuep;

import com.balikuep.auth.TokenService;
import com.balikuep.category.CategoryRepository;
import com.balikuep.common.ApiException;
import com.balikuep.item.ItemRepository;
import com.balikuep.photo.Photo;
import com.balikuep.photo.PhotoStorage;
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
import org.springframework.http.HttpMethod;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.ResultMatcher;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.MockMultipartHttpServletRequestBuilder;

import java.net.URI;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ItemTests {

    private static final MockMultipartFile PHOTO =
            new MockMultipartFile("photo", "photo.jpg", "image/jpeg", new byte[] {1});

    @Autowired
    MockMvc mvc;
    @Autowired
    ObjectMapper json;
    @Autowired
    UserRepository users;
    @Autowired
    ItemRepository items;
    @Autowired
    CategoryRepository categories;
    @Autowired
    TokenService tokens;
    @Autowired
    JdbcTemplate sql;
    /** Stands in for Cloudinary. */
    @MockitoBean
    PhotoStorage photos;

    String ana;
    String ben;
    String admin;

    @BeforeEach
    void addUsers() {
        clean();
        ana = addUser("ana@example.com");
        ben = addUser("ben@example.com");
        admin = tokens.createToken(users.findByEmail("admin@example.com").orElseThrow());
        when(photos.upload(any())).thenReturn(new Photo("https://photos.test/1.jpg", "photo-1"));
    }

    @AfterEach
    void clean() {
        items.deleteAll();
        users.deleteAll(users.findAll().stream().filter(user -> user.getRole() == Role.USER).toList());
    }

    // Creating posts (FR-2.1 to FR-2.3)

    @Test
    void aLostPostNeedsNoPhotoOrQuestion() throws Exception {
        create(ana, lost(Map.of()), null).andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("OPEN"))
                .andExpect(jsonPath("$.category").value("Bags"))
                .andExpect(jsonPath("$.date").value("2026-12-14"))
                .andExpect(jsonPath("$.photoUrl").doesNotExist());
        verify(photos, never()).upload(any());
    }

    @Test
    void aFoundPostNeedsAPhotoAndAQuestion() throws Exception {
        create(ana, found(Map.of()), null).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.photo").value("Add a photo of the item you found."));
        create(ana, found(Map.of("verificationQuestion", "  ")), PHOTO).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.verificationQuestion").exists());
        verify(photos, never()).upload(any());

        create(ana, found(Map.of()), PHOTO).andExpect(status().isCreated())
                .andExpect(jsonPath("$.photoUrl").value("https://photos.test/1.jpg"));
    }

    @Test
    void badInputIsRejected() throws Exception {
        create(ana, Map.of(), null).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.type").value("Choose lost or found."))
                .andExpect(jsonPath("$.fields.title").value("Enter a title."))
                .andExpect(jsonPath("$.fields.description").exists())
                .andExpect(jsonPath("$.fields.categoryId").exists())
                .andExpect(jsonPath("$.fields.location").exists())
                .andExpect(jsonPath("$.fields.date").value("Enter the date."));
        create(ana, lost(Map.of("type", "STOLEN", "date", "soon")), null).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.type").value("Enter a valid value."))
                .andExpect(jsonPath("$.fields.date").value("Enter a valid value."));
        create(ana, lost(Map.of("title", "x".repeat(121))), null).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.title").exists());
        create(ana, lost(Map.of("categoryId", "999999")), null).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.categoryId").value("Choose a category from the list."));
    }

    @Test
    void theDateCanBeTodayOnCampusButNotLater() throws Exception {
        LocalDate today = LocalDate.now(ZoneId.of("Asia/Manila"));
        create(ana, lost(Map.of("date", today.toString())), null).andExpect(status().isCreated());
        create(ana, lost(Map.of("date", today.plusDays(1).toString())), null).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.date").value("The date can't be in the future."));
    }

    @Test
    void lineBreaksCountOnceInTheLengthLimit() throws Exception {
        create(ana, lost(Map.of("description", "a\r\n".repeat(999) + "ab")), null).andExpect(status().isCreated());
    }

    @Test
    void aPhotoProblemIsShownNextToThePhoto() throws Exception {
        when(photos.upload(any())).thenThrow(ApiException.field("photo", "Use a JPG, PNG, or WebP photo."));
        create(ana, lost(Map.of()), PHOTO).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.photo").value("Use a JPG, PNG, or WebP photo."));
        assertThat(items.count()).isZero();
    }

    // Who can see what

    @Test
    void guestsSeePostsWithoutPrivateDetails() throws Exception {
        long id = id(create(ana, found(Map.of()), PHOTO));
        String post = mvc.perform(get("/api/items/" + id)).andExpect(status().isOk())
                .andExpect(jsonPath("$.mine").value(false))
                .andReturn().getResponse().getContentAsString();
        String list = search("").andReturn().getResponse().getContentAsString();
        assertThat(post + list).doesNotContain("sticker", "verificationQuestion", "0917", "ana@", "Test User");

        send(get("/api/items/" + id), ben).andExpect(jsonPath("$.verificationQuestion").doesNotExist());
        send(get("/api/items/" + id), ana).andExpect(jsonPath("$.mine").value(true))
                .andExpect(jsonPath("$.verificationQuestion").value("What sticker is on the back?"));
    }

    @Test
    void aHiddenPostIsOnlyForItsOwnerAndAdministrators() throws Exception {
        long id = id(create(ana, lost(Map.of()), null));
        sql.update("update items set hidden = true where id = ?", id);

        search("").andExpect(jsonPath("$.totalItems").value(0));
        mvc.perform(get("/api/items/" + id)).andExpect(status().isNotFound());
        send(get("/api/items/" + id), ben).andExpect(status().isNotFound());
        send(delete("/api/items/" + id), ben).andExpect(status().isNotFound());
        send(get("/api/items/" + id), ana).andExpect(jsonPath("$.hidden").value(true));
        send(get("/api/items/" + id), admin).andExpect(status().isOk());
    }

    @Test
    void guestsCannotChangeAnything() throws Exception {
        long id = id(create(ana, lost(Map.of()), null));
        mvc.perform(get("/api/items/mine")).andExpect(status().isUnauthorized());
        mvc.perform(multipart("/api/items")).andExpect(status().isUnauthorized());
        mvc.perform(multipart(HttpMethod.PUT, "/api/items/" + id)).andExpect(status().isUnauthorized());
        mvc.perform(delete("/api/items/" + id)).andExpect(status().isUnauthorized());
        mvc.perform(patch("/api/items/" + id + "/resolve")).andExpect(status().isUnauthorized());
        // Part of claims, which must never open up to guests
        mvc.perform(get("/api/items/" + id + "/question")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/items/" + id + "/claims")).andExpect(status().isUnauthorized());
    }

    // Managing posts (FR-2.4 to FR-2.6)

    @Test
    void onlyTheOwnerCanChangeAPost() throws Exception {
        long id = id(create(ana, lost(Map.of()), null));
        for (String other : new String[] {ben, admin}) {
            edit(other, id, lost(Map.of("title", "Taken over")), null).andExpect(status().isForbidden());
            send(delete("/api/items/" + id), other).andExpect(status().isForbidden());
            send(patch("/api/items/" + id + "/resolve"), other).andExpect(status().isForbidden());
        }
        send(get("/api/items/" + id), ana).andExpect(jsonPath("$.title").value("Black bag"))
                .andExpect(jsonPath("$.status").value("OPEN"));
    }

    @Test
    void editingKeepsThePhotoUnlessANewOneIsSent() throws Exception {
        long id = id(create(ana, found(Map.of()), PHOTO));
        edit(ana, id, found(Map.of("title", "Blue bag")), null).andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Blue bag"))
                .andExpect(jsonPath("$.photoUrl").value("https://photos.test/1.jpg"));
        verify(photos, never()).delete("photo-1");

        when(photos.upload(any())).thenReturn(new Photo("https://photos.test/2.jpg", "photo-2"));
        edit(ana, id, found(Map.of()), PHOTO).andExpect(jsonPath("$.photoUrl").value("https://photos.test/2.jpg"));
        verify(photos).delete("photo-1");
    }

    @Test
    void onlyALostPostCanLoseItsPhoto() throws Exception {
        long lostId = id(create(ana, lost(Map.of()), PHOTO));
        Map<String, String> remove = Map.of("removePhoto", "true");
        edit(ana, lostId, lost(remove), null).andExpect(status().isOk())
                .andExpect(jsonPath("$.photoUrl").doesNotExist());
        verify(photos).delete("photo-1");

        long foundId = id(create(ana, found(Map.of()), PHOTO));
        edit(ana, foundId, found(remove), null).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.photo").exists());
    }

    @Test
    void aPostKeepsItsType() throws Exception {
        long id = id(create(ana, lost(Map.of()), null));
        edit(ana, id, found(Map.of()), PHOTO).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.type").exists());
    }

    @Test
    void deletingAPostDeletesItsPhoto() throws Exception {
        long id = id(create(ana, found(Map.of()), PHOTO));
        send(delete("/api/items/" + id), ana).andExpect(status().isNoContent());
        verify(photos).delete("photo-1");
        send(get("/api/items/" + id), ana).andExpect(status().isNotFound());
    }

    @Test
    void aPostWithAnApprovedClaimCannotBeDeleted() throws Exception {
        long id = id(create(ana, found(Map.of()), PHOTO));
        for (String itemStatus : new String[] {"RESERVED", "RETURNED"}) {
            sql.update("update items set status = ? where id = ?", itemStatus, id);
            send(delete("/api/items/" + id), ana).andExpect(status().isConflict());
        }
        verify(photos, never()).delete(any());
    }

    @Test
    void onlyALostPostCanBeResolved() throws Exception {
        long lostId = id(create(ana, lost(Map.of()), null));
        long foundId = id(create(ana, found(Map.of()), PHOTO));
        send(patch("/api/items/" + lostId + "/resolve"), ana).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("RESOLVED"));
        send(patch("/api/items/" + foundId + "/resolve"), ana).andExpect(status().isConflict());
    }

    @Test
    void myPostsListsOnlyMyPostsWithTheirStatus() throws Exception {
        long first = id(create(ana, lost(Map.of("title", "First")), null));
        create(ana, lost(Map.of("title", "Second")), null);
        create(ben, lost(Map.of("title", "Not mine")), null);
        send(patch("/api/items/" + first + "/resolve"), ana);

        send(get("/api/items/mine"), ana).andExpect(status().isOk())
                .andExpect(jsonPath("$[*].title", contains("Second", "First")))
                .andExpect(jsonPath("$[1].status").value("RESOLVED"));
    }

    // Search (FR-3)

    @Test
    void keywordsMatchTitlesAndDescriptionsInAnyCase() throws Exception {
        create(ana, lost(Map.of("title", "Black wallet", "description", "Has a UEP ID")), null);
        create(ana, lost(Map.of("title", "Umbrella", "description", "Sold 100% cotton, size_L")), null);

        search("q=WALLET").andExpect(jsonPath("$.items[*].title", contains("Black wallet")));
        search("q=uep wallet").andExpect(jsonPath("$.items[*].title", contains("Black wallet")));
        search("q=wallet umbrella").andExpect(jsonPath("$.totalItems").value(0));
        // Characters with a special meaning in SQL are normal text here
        search("q=100%25").andExpect(jsonPath("$.items[*].title", contains("Umbrella")));
        search("q=size_").andExpect(jsonPath("$.items[*].title", contains("Umbrella")));
        search("q=%25").andExpect(jsonPath("$.totalItems").value(1));
        search("q=!").andExpect(jsonPath("$.totalItems").value(0));
        search("q=' OR 1=1 --").andExpect(jsonPath("$.totalItems").value(0));
    }

    @Test
    void filtersWorkAloneAndTogether() throws Exception {
        create(ana, lost(Map.of("title", "A", "location", "Main Library", "date", "2026-12-01")), null);
        create(ana, lost(Map.of("title", "B", "categoryId", category("Keys"), "date", "2026-12-05")), null);
        create(ana, found(Map.of("title", "C", "location", "library steps", "date", "2026-12-10")), PHOTO);

        search("type=FOUND").andExpect(titles("C"));
        search("category=" + category("Keys")).andExpect(titles("B"));
        search("location=LIBRARY").andExpect(titles("C", "A"));
        search("from=2026-12-05").andExpect(titles("C", "B"));
        search("to=2026-12-05").andExpect(titles("B", "A"));
        search("from=2026-12-05&to=2026-12-05").andExpect(titles("B"));
        search("type=LOST&location=library&to=2026-12-31").andExpect(titles("A"));
        // An empty filter is the same as no filter
        search("q=&type=&category=&location=&from=&to=").andExpect(titles("C", "B", "A"));
        search("from=2026-12-10&to=2026-12-01").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.to").exists());
    }

    @Test
    void resultsAreNewestFirstWith12PerPage() throws Exception {
        for (int i = 1; i <= 13; i++) {
            create(ana, lost(Map.of("title", "Item " + i)), null);
        }
        search("").andExpect(jsonPath("$.items.length()").value(12))
                .andExpect(jsonPath("$.items[0].title").value("Item 13"))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.totalItems").value(13));
        search("page=2").andExpect(titles("Item 1")).andExpect(jsonPath("$.page").value(2));
        search("page=-5").andExpect(jsonPath("$.page").value(1));
        search("page=2147483647").andExpect(status().isOk()).andExpect(jsonPath("$.items").isEmpty());
    }

    @Test
    void finishedPostsLeaveTheBoardButKeepTheirPage() throws Exception {
        long id = id(create(ana, lost(Map.of()), null));
        send(patch("/api/items/" + id + "/resolve"), ana);
        search("").andExpect(jsonPath("$.totalItems").value(0));
        mvc.perform(get("/api/items/" + id)).andExpect(status().isOk());
    }

    private static ResultMatcher titles(String... titles) {
        return jsonPath("$.items[*].title", contains(titles));
    }

    private Map<String, String> lost(Map<String, String> changes) {
        Map<String, String> fields = new HashMap<>(Map.of(
                "type", "LOST", "title", "Black bag", "description", "A small black bag",
                "categoryId", category("Bags"), "location", "Canteen", "date", "2026-12-14"));
        fields.putAll(changes);
        return fields;
    }

    private Map<String, String> found(Map<String, String> changes) {
        Map<String, String> fields = lost(Map.of(
                "type", "FOUND", "verificationQuestion", "What sticker is on the back?"));
        fields.putAll(changes);
        return fields;
    }

    private String category(String name) {
        return categories.findAll().stream().filter(category -> category.getName().equals(name))
                .findFirst().orElseThrow().getId().toString();
    }

    private String addUser(String email) {
        return tokens.createToken(users.save(new User("Test User", email, "0917 123 4567", "hash", Role.USER)));
    }

    private ResultActions create(String token, Map<String, String> fields, MockMultipartFile photo) throws Exception {
        return sendForm(multipart("/api/items"), token, fields, photo);
    }

    private ResultActions edit(String token, long id, Map<String, String> fields, MockMultipartFile photo)
            throws Exception {
        return sendForm(multipart(HttpMethod.PUT, "/api/items/" + id), token, fields, photo);
    }

    private ResultActions sendForm(MockMultipartHttpServletRequestBuilder request, String token,
                                   Map<String, String> fields, MockMultipartFile photo) throws Exception {
        fields.forEach(request::param);
        if (photo != null) {
            request.file(photo);
        }
        return mvc.perform(request.header("Authorization", "Bearer " + token));
    }

    private ResultActions send(MockHttpServletRequestBuilder request, String token) throws Exception {
        return mvc.perform(request.header("Authorization", "Bearer " + token));
    }

    private ResultActions search(String query) throws Exception {
        return mvc.perform(get(URI.create("/api/items?" + query.replace(" ", "%20"))));
    }

    private long id(ResultActions result) throws Exception {
        return json.readTree(result.andReturn().getResponse().getContentAsString()).get("id").asLong();
    }
}
