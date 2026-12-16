package com.balikuep;

import com.balikuep.auth.TokenService;
import com.balikuep.category.CategoryRepository;
import com.balikuep.item.Item;
import com.balikuep.item.ItemRepository;
import com.balikuep.item.ItemRequest;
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
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.time.LocalDate;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Fe found an item. Ana and Ben claim it. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ClaimTests {

    private static final String QUESTION = "What sticker is on the back?";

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

    User finder;
    String fe;
    String ana;
    String ben;
    String admin;
    long item;

    @BeforeEach
    void addUsersAndAFoundItem() {
        clean();
        finder = addUser("Fe Finder", "fe@example.com", "0917 000 0001");
        fe = tokens.createToken(finder);
        ana = tokens.createToken(addUser("Ana Owner", "ana@example.com", "0917 000 0002"));
        ben = tokens.createToken(addUser("Ben Other", "ben@example.com", "0917 000 0003"));
        admin = tokens.createToken(users.findByEmail("admin@example.com").orElseThrow());
        item = addItem(ItemType.FOUND);
    }

    @AfterEach
    void clean() {
        items.deleteAll();
        users.deleteAll(users.findAll().stream().filter(user -> user.getRole() == Role.USER).toList());
    }

    // Submitting (FR-4.1 and FR-4.2)

    @Test
    void theQuestionIsOnlyForSomeoneWhoCanClaim() throws Exception {
        question(item, ana).andExpect(status().isOk()).andExpect(jsonPath("$.question").value(QUESTION));
        mvc.perform(get("/api/items/" + item + "/question")).andExpect(status().isUnauthorized());
        question(item, fe).andExpect(status().isConflict());
        question(addItem(ItemType.LOST), ana).andExpect(status().isConflict());
        question(999999, ana).andExpect(status().isNotFound());

        claim(ana);
        question(item, ana).andExpect(status().isConflict());
    }

    @Test
    void aClaimNeedsAnAnswer() throws Exception {
        submit(item, ana, "  ").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.answer").value("Answer the question."));
        submit(item, ana, "x".repeat(501)).andExpect(status().isBadRequest());
        submit(item, ana, " A red star ").andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.answer").value("A red star"))
                .andExpect(jsonPath("$.mine").value(true));
        expectItemStatus("OPEN");
    }

    @Test
    void someItemsCannotBeClaimed() throws Exception {
        submit(item, fe, "Mine").andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("You can't claim your own post."));
        submit(addItem(ItemType.LOST), ana, "Mine").andExpect(status().isConflict());
        submit(999999, ana, "Mine").andExpect(status().isNotFound());

        hideItem();
        submit(item, ana, "Mine").andExpect(status().isNotFound());
        question(item, ana).andExpect(status().isNotFound());
    }

    @Test
    void aPersonHasOneActiveClaimPerItem() throws Exception {
        long first = claim(ana);
        submit(item, ana, "Again").andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("You already have an active claim on this item."));
        claim(ben);

        approve(first, fe).andExpect(status().isOk());
        submit(item, ana, "Again").andExpect(status().isConflict());
        decide("cancel", first, fe).andExpect(status().isOk());
        long second = claim(ana);
        reject(second, fe, "Wrong sticker").andExpect(status().isOk());
        claim(ana);
    }

    // Who can see and decide (FR-4.2 and FR-4.3)

    @Test
    void guestsHaveNoAccessToClaims() throws Exception {
        long id = claim(ana);
        mvc.perform(get("/api/claims/mine")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/items/" + item + "/claims")).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/items/" + item + "/claims")).andExpect(status().isUnauthorized());
        for (String action : new String[] {"approve", "reject", "cancel", "complete"}) {
            mvc.perform(patch("/api/claims/" + id + "/" + action)).andExpect(status().isUnauthorized());
        }
    }

    @Test
    void onlyTheFinderAndAdministratorsSeeTheAnswers() throws Exception {
        claim(ana);
        received(fe).andExpect(status().isOk()).andExpect(jsonPath("$[0].answer").value("A red star"));
        received(admin).andExpect(status().isOk()).andExpect(jsonPath("$[0].answer").value("A red star"));
        received(ben).andExpect(status().isForbidden());
        received(ana).andExpect(status().isForbidden());
        send(get("/api/claims/mine"), ben).andExpect(jsonPath("$").isEmpty());

        // Administrators need the question too, to compare it with the answers
        send(get("/api/items/" + item), admin).andExpect(jsonPath("$.verificationQuestion").value(QUESTION))
                .andExpect(jsonPath("$.mine").value(false));
        send(get("/api/items/" + item), ana).andExpect(jsonPath("$.verificationQuestion").doesNotExist());
    }

    @Test
    void onlyTheFinderAndAdministratorsDecide() throws Exception {
        long id = claim(ana);
        for (String other : new String[] {ana, ben}) {
            approve(id, other).andExpect(status().isForbidden());
            reject(id, other, "No").andExpect(status().isForbidden());
        }
        approve(id, fe).andExpect(status().isOk());
        for (String other : new String[] {ana, ben}) {
            decide("cancel", id, other).andExpect(status().isForbidden());
            decide("complete", id, other).andExpect(status().isForbidden());
        }
        decide("cancel", id, admin).andExpect(status().isOk());
        long next = claim(ana);
        approve(next, admin).andExpect(status().isOk());
        decide("complete", next, admin).andExpect(status().isOk());
        expectItemStatus("RETURNED");
        approve(999999, fe).andExpect(status().isNotFound());
    }

    @Test
    void anAdministratorCannotDecideTheirOwnClaim() throws Exception {
        long id = claim(admin);
        approve(id, admin).andExpect(status().isForbidden());
        reject(id, admin, "No").andExpect(status().isForbidden());
        approve(id, fe).andExpect(status().isOk());
        decide("complete", id, admin).andExpect(status().isForbidden());
    }

    @Test
    void aRejectionNeedsAReason() throws Exception {
        long id = claim(ana);
        reject(id, fe, " ").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.reason").value("Enter a short reason."));
        reject(id, fe, "x".repeat(256)).andExpect(status().isBadRequest());
        decide("reject", id, fe).andExpect(status().isBadRequest());

        reject(id, fe, "The sticker is not red").andExpect(status().isOk());
        send(get("/api/claims/mine"), ana).andExpect(jsonPath("$[0].status").value("REJECTED"))
                .andExpect(jsonPath("$[0].reason").value("The sticker is not red"))
                .andExpect(jsonPath("$[0].decidedAt").exists());
        expectItemStatus("OPEN");
    }

    // Approval, handover, and cancelling (FR-4.4 to FR-4.6)

    @Test
    void contactsAreSharedOnlyAfterApproval() throws Exception {
        long id = claim(ana);
        claim(ben);
        assertNoContacts(received(fe));
        assertNoContacts(send(get("/api/claims/mine"), ana));

        approve(id, fe).andExpect(jsonPath("$.claimant.fullName").value("Ana Owner"))
                .andExpect(jsonPath("$.claimant.email").value("ana@example.com"))
                .andExpect(jsonPath("$.claimant.contactNumber").value("0917 000 0002"));
        expectItemStatus("RESERVED");
        send(get("/api/claims/mine"), ana).andExpect(jsonPath("$[0].finder.contactNumber").value("0917 000 0001"));
        // Ben's claim is on hold, and nobody sees his details or shows him theirs
        received(fe).andExpect(jsonPath("$[0].status").value("PENDING"))
                .andExpect(jsonPath("$[0].claimant").doesNotExist());
        assertNoContacts(send(get("/api/claims/mine"), ben));

        decide("cancel", id, fe).andExpect(status().isOk());
        assertNoContacts(received(fe));
        assertNoContacts(send(get("/api/claims/mine"), ana));
    }

    @Test
    void administratorsAlwaysSeeBothContacts() throws Exception {
        claim(ana);
        received(admin).andExpect(jsonPath("$[0].finder.email").value("fe@example.com"))
                .andExpect(jsonPath("$[0].claimant.email").value("ana@example.com"));
    }

    @Test
    void onlyOneClaimIsApprovedAtATime() throws Exception {
        long first = claim(ana);
        long second = claim(ben);
        approve(first, fe).andExpect(status().isOk());
        approve(second, fe).andExpect(status().isConflict());
        approve(first, fe).andExpect(status().isConflict());
        submit(item, admin, "Late").andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("This item is reserved for someone else."));

        decide("cancel", first, fe).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("CANCELLED"));
        expectItemStatus("OPEN");
        approve(second, fe).andExpect(status().isOk());
    }

    @Test
    void returningTheItemRejectsTheRemainingClaims() throws Exception {
        long first = claim(ana);
        claim(ben);
        decide("complete", first, fe).andExpect(status().isConflict());
        approve(first, fe);
        decide("complete", first, fe).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("COMPLETED"));

        expectItemStatus("RETURNED");
        send(get("/api/claims/mine"), ben).andExpect(jsonPath("$[0].status").value("REJECTED"))
                .andExpect(jsonPath("$[0].reason").value("The item was returned to someone else."));
        decide("cancel", first, fe).andExpect(status().isConflict());
        submit(item, ben, "Mine").andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("This item was already returned."));
        send(delete("/api/items/" + item), fe).andExpect(status().isConflict());
    }

    // Lists (FR-4.7 and My Posts)

    @Test
    void myClaimsListsOnlyMyClaimsNewestFirst() throws Exception {
        long second = addItem(ItemType.FOUND);
        claim(ana);
        submit(second, ana, "Mine").andExpect(status().isCreated());
        claim(ben);
        send(get("/api/claims/mine"), ana).andExpect(jsonPath("$[*].item.id", contains((int) second, (int) item)))
                .andExpect(jsonPath("$[0].item.title").value("Black wallet"));

        hideItem();
        send(get("/api/claims/mine"), ana).andExpect(jsonPath("$[1].item.hidden").value(true))
                .andExpect(jsonPath("$[1].item.photoUrl").doesNotExist());
    }

    @Test
    void myPostsCountsPendingClaims() throws Exception {
        long id = claim(ana);
        claim(ben);
        addItem(ItemType.FOUND);
        send(get("/api/items/mine"), fe).andExpect(jsonPath("$[*].pendingClaims", contains(0, 2)));
        reject(id, fe, "No");
        send(get("/api/items/mine"), fe).andExpect(jsonPath("$[*].pendingClaims", contains(0, 1)));
        mvc.perform(get("/api/items")).andExpect(jsonPath("$.items[0].pendingClaims").doesNotExist());
    }

    // Changes to a post with claims

    @Test
    void theQuestionStaysTheSameWhileAClaimIsActive() throws Exception {
        long id = claim(ana);
        editQuestion("Another question?").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.verificationQuestion").exists());
        editQuestion(QUESTION).andExpect(status().isOk());
        reject(id, fe, "No");
        editQuestion("Another question?").andExpect(status().isOk());
    }

    @Test
    void deletingAnOpenPostDeletesItsClaims() throws Exception {
        claim(ana);
        send(delete("/api/items/" + item), fe).andExpect(status().isNoContent());
        send(get("/api/claims/mine"), ana).andExpect(jsonPath("$").isEmpty());
    }

    private User addUser(String name, String email, String number) {
        return users.save(new User(name, email, number, "hash", Role.USER));
    }

    private long addItem(ItemType type) {
        ItemRequest details = new ItemRequest(type, "Black wallet", "Leather", null, "Library",
                LocalDate.of(2026, 12, 14), QUESTION);
        return items.save(new Item(finder, details, categories.findAll().getFirst(),
                new Photo("https://photos.test/1.jpg", "photo-1"))).getId();
    }

    private void hideItem() {
        sql.update("update items set hidden = true where id = ?", item);
    }

    private long claim(String token) throws Exception {
        String body = submit(item, token, "A red star").andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return json.readTree(body).get("id").asLong();
    }

    private ResultActions submit(long itemId, String token, String answer) throws Exception {
        return send(body(post("/api/items/" + itemId + "/claims"), Map.of("answer", answer)), token);
    }

    private ResultActions question(long itemId, String token) throws Exception {
        return send(get("/api/items/" + itemId + "/question"), token);
    }

    private ResultActions received(String token) throws Exception {
        return send(get("/api/items/" + item + "/claims"), token);
    }

    private ResultActions approve(long id, String token) throws Exception {
        return decide("approve", id, token);
    }

    private ResultActions reject(long id, String token, String reason) throws Exception {
        return send(body(patch("/api/claims/" + id + "/reject"), Map.of("reason", reason)), token);
    }

    private ResultActions decide(String action, long id, String token) throws Exception {
        return send(patch("/api/claims/" + id + "/" + action), token);
    }

    private ResultActions editQuestion(String question) throws Exception {
        return mvc.perform(multipart(HttpMethod.PUT, "/api/items/" + item)
                .param("type", "FOUND").param("title", "Black wallet").param("description", "Leather")
                .param("categoryId", categories.findAll().getFirst().getId().toString())
                .param("location", "Library").param("date", "2026-12-14").param("verificationQuestion", question)
                .header("Authorization", "Bearer " + fe));
    }

    private void expectItemStatus(String expected) throws Exception {
        mvc.perform(get("/api/items/" + item)).andExpect(jsonPath("$.status").value(expected));
    }

    private static void assertNoContacts(ResultActions result) throws Exception {
        assertThat(result.andExpect(status().isOk()).andReturn().getResponse().getContentAsString())
                .contains("answer").doesNotContain("0917", "@example.com", "Owner", "Finder", "Other");
    }

    private MockHttpServletRequestBuilder body(MockHttpServletRequestBuilder request, Object body) throws Exception {
        return request.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body));
    }

    private ResultActions send(MockHttpServletRequestBuilder request, String token) throws Exception {
        return mvc.perform(request.header("Authorization", "Bearer " + token));
    }
}
