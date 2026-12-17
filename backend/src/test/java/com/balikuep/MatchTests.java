package com.balikuep;

import com.balikuep.auth.TokenService;
import com.balikuep.category.CategoryRepository;
import com.balikuep.item.ItemRepository;
import com.balikuep.match.MatchRepository;
import com.balikuep.match.MatchScorer;
import com.balikuep.match.MatchScorer.Score;
import com.balikuep.match.Post;
import com.balikuep.photo.Photo;
import com.balikuep.photo.PhotoStorage;
import com.balikuep.user.Role;
import com.balikuep.user.User;
import com.balikuep.user.UserRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockMultipartHttpServletRequestBuilder;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** AI matching from the request to the database. Only Gemini itself is replaced. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class MatchTests {

    @Autowired
    MockMvc mvc;
    @Autowired
    ObjectMapper json;
    @Autowired
    UserRepository users;
    @Autowired
    ItemRepository items;
    @Autowired
    MatchRepository matches;
    @Autowired
    CategoryRepository categories;
    @Autowired
    TokenService tokens;
    @Autowired
    JdbcTemplate sql;
    @MockitoBean
    PhotoStorage photos;
    /** Stands in for Gemini. Gives every candidate the same score unless a test changes it. */
    @MockitoBean
    MatchScorer scorer;

    String ana;
    String ben;
    String cora;
    volatile int score = 85;

    @BeforeEach
    void setUp() {
        clean();
        ana = addUser("Ana Owner", "ana@example.com");
        ben = addUser("Ben Finder", "ben@example.com");
        cora = addUser("Cora Other", "cora@example.com");
        when(photos.upload(any())).thenReturn(new Photo("https://photos.test/1.jpg", "photo-1"));
        when(scorer.isAvailable()).thenReturn(true);
        doAnswer(call -> scoreAll(call.getArgument(1))).when(scorer).score(any(), any());
    }

    @AfterEach
    void clean() {
        items.deleteAll();
        users.deleteAll(users.findAll().stream().filter(user -> user.getRole() == Role.USER).toList());
    }

    // Choosing candidates (FR-5.1)

    @Test
    void candidatesAreOpenPostsOfTheOtherTypeThatFitTheCategoryAndDate() throws Exception {
        long fits = found(ben, Map.of());
        long laterFits = found(ben, Map.of("date", "2026-12-16"));
        found(ben, Map.of("date", "2026-12-13"));
        found(ben, Map.of("categoryId", category("Keys")));
        lost(ben, Map.of());
        found(ana, Map.of());
        setStatus(found(ben, Map.of()), "RESERVED");
        sql.update("update items set hidden = true where id = ?", found(ben, Map.of()));

        assertThat(candidatesOf(lost(ana, Map.of()))).extracting(Post::id).containsExactly(fits, laterFits);
    }

    @Test
    void aFoundPostLooksForItemsLostOnOrBeforeThatDay() throws Exception {
        long older = lost(ana, Map.of("date", "2026-12-01"));
        long sameDay = lost(ana, Map.of());
        lost(ana, Map.of("date", "2026-12-15"));
        assertThat(candidatesOf(found(ben, Map.of()))).extracting(Post::id).containsExactly(sameDay, older);
    }

    @Test
    void atMostTenCandidatesAreSentWithTheClosestDates() throws Exception {
        long far = found(ben, Map.of("date", "2026-12-16"));
        for (int i = 0; i < 10; i++) {
            found(ben, Map.of());
        }
        assertThat(candidatesOf(lost(ana, Map.of()))).hasSize(10).extracting(Post::id).doesNotContain(far);
    }

    @Test
    void theAiGetsNoPersonalDetailsOrQuestions() throws Exception {
        found(ben, Map.of());
        long id = lost(ana, Map.of());
        String sent = json.writeValueAsString(candidatesOf(id));
        assertThat(sent).contains("Black wallet", "Library", "2026-12-14")
                .doesNotContain("Ben", "ben@example.com", "0917", "sticker");
    }

    @Test
    void withoutCandidatesTheAiIsNotAsked() throws Exception {
        long id = lost(ana, Map.of());
        awaitStatus(id, ana, "DONE").andExpect(jsonPath("$.matches").isEmpty())
                .andExpect(jsonPath("$.similar").isEmpty());
        verify(scorer, never()).score(any(), any());
    }

    // Results (FR-5.4)

    @Test
    void bothOwnersSeeTheMatchButNobodyElse() throws Exception {
        long lost = lost(ana, Map.of());
        long found = found(ben, Map.of());
        awaitStatus(found, ben, "DONE").andExpect(jsonPath("$.matches.length()").value(1))
                .andExpect(jsonPath("$.matches[0].score").value(85))
                .andExpect(jsonPath("$.matches[0].reason").value("Looks the same."))
                .andExpect(jsonPath("$.matches[0].item.id").value(lost));
        String seenByAna = view(lost, ana).andExpect(status().isOk())
                .andExpect(jsonPath("$.matches[0].item.id").value(found))
                .andReturn().getResponse().getContentAsString();
        assertThat(seenByAna).doesNotContain("sticker", "Ben", "0917");

        view(lost, cora).andExpect(status().isForbidden());
        view(lost, ben).andExpect(status().isForbidden());
        view(lost, tokens.createToken(users.findByEmail("admin@example.com").orElseThrow()))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/items/" + lost + "/matches")).andExpect(status().isUnauthorized());
        view(999999, ana).andExpect(status().isNotFound());
        sql.update("update items set hidden = true where id = ?", lost);
        view(lost, cora).andExpect(status().isNotFound());
        view(lost, ana).andExpect(status().isOk()).andExpect(jsonPath("$.matches").isEmpty());
    }

    @Test
    void onlyScoresFrom60CountAndTheHighestComesFirst() throws Exception {
        long low = found(ben, Map.of());
        long just = found(ben, Map.of());
        long best = found(ben, Map.of());
        Map<Long, Integer> scores = Map.of(low, 59, just, 60, best, 97);
        doAnswer(call -> call.<List<Post>>getArgument(1).stream()
                .map(post -> new Score(post.id(), scores.get(post.id()), "Reason")).toList())
                .when(scorer).score(any(), any());

        long id = lost(ana, Map.of());
        awaitStatus(id, ana, "DONE").andExpect(jsonPath("$.matches.length()").value(2))
                .andExpect(jsonPath("$.matches[0].item.id").value(best))
                .andExpect(jsonPath("$.matches[1].item.id").value(just));
        mvc.perform(get("/api/items/mine").header("Authorization", "Bearer " + ana))
                .andExpect(jsonPath("$[0].matches.length()").value(2))
                .andExpect(jsonPath("$[0].matches[0].score").value(97))
                .andExpect(jsonPath("$[0].matches[0].reason").value("Reason"));
    }

    @Test
    void publicPostsDoNotShowMatches() throws Exception {
        long id = lost(ana, Map.of());
        awaitStatus(found(ben, Map.of()), ben, "DONE");
        mvc.perform(get("/api/items/" + id)).andExpect(jsonPath("$.matches").doesNotExist());
        mvc.perform(get("/api/items")).andExpect(jsonPath("$.items[0].matches").doesNotExist());
    }

    @Test
    void finishedAndHiddenPostsLeaveTheList() throws Exception {
        long lost = lost(ana, Map.of());
        long found = found(ben, Map.of());
        awaitStatus(found, ben, "DONE");

        setStatus(found, "RESERVED");
        view(lost, ana).andExpect(jsonPath("$.matches.length()").value(1));
        view(found, ben).andExpect(jsonPath("$.matches").isEmpty());
        setStatus(found, "RETURNED");
        view(lost, ana).andExpect(jsonPath("$.matches").isEmpty());
        setStatus(found, "OPEN");
        sql.update("update items set hidden = true where id = ?", found);
        view(lost, ana).andExpect(jsonPath("$.matches").isEmpty());
        sql.update("update items set hidden = false where id = ?", found);
        mvc.perform(patch("/api/items/" + lost + "/resolve").header("Authorization", "Bearer " + ana))
                .andExpect(status().isOk());
        view(found, ben).andExpect(jsonPath("$.matches").isEmpty());
    }

    @Test
    void deletingAPostDeletesItsMatches() throws Exception {
        long lost = lost(ana, Map.of());
        awaitStatus(found(ben, Map.of()), ben, "DONE");
        mvc.perform(delete("/api/items/" + lost).header("Authorization", "Bearer " + ana))
                .andExpect(status().isNoContent());
        assertThat(matches.count()).isZero();
    }

    // Editing, and changes while the AI is busy

    @Test
    void anEditOfTheTextChecksAgainButOtherEditsDoNot() throws Exception {
        long found = found(ben, Map.of());
        long lost = lost(ana, Map.of());
        awaitStatus(lost, ana, "DONE");
        clearInvocations(scorer);

        edit(ana, lost, lostForm(Map.of()));
        edit(ben, found, foundForm(Map.of("verificationQuestion", "Another question?")));
        view(lost, ana).andExpect(jsonPath("$.status").value("DONE"))
                .andExpect(jsonPath("$.matches.length()").value(1));
        verify(scorer, never()).score(any(), any());

        score = 20;
        edit(ana, lost, lostForm(Map.of("title", "Red umbrella")));
        awaitStatus(lost, ana, "DONE").andExpect(jsonPath("$.matches").isEmpty());
        verify(scorer, times(1)).score(any(), any());
        assertThat(matches.count()).isZero();
    }

    @Test
    void savingNeverWaitsAndAnOldResultIsIgnored() throws Exception {
        found(ben, Map.of());
        CountDownLatch release = new CountDownLatch(1);
        doAnswer(call -> {
            boolean old = call.<Post>getArgument(0).title().equals("Black wallet");
            if (old) {
                release.await(20, TimeUnit.SECONDS);
            }
            return call.<List<Post>>getArgument(1).stream()
                    .map(post -> new Score(post.id(), 80, old ? "Old" : "New")).toList();
        }).when(scorer).score(any(), any());

        long lost = lost(ana, Map.of());
        verify(scorer, timeout(5000)).score(any(), any());
        view(lost, ana).andExpect(jsonPath("$.status").value("CHECKING"))
                .andExpect(jsonPath("$.similar.length()").value(1));
        edit(ana, lost, lostForm(Map.of("title", "Blue wallet")));
        release.countDown();
        awaitStatus(lost, ana, "DONE").andExpect(jsonPath("$.matches.length()").value(1))
                .andExpect(jsonPath("$.matches[0].reason").value("New"));
    }

    @Test
    void aCandidateThatChangedOrDisappearedMeanwhileIsSkipped() throws Exception {
        long changed = found(ben, Map.of());
        long deleted = found(ben, Map.of());
        long same = found(ben, Map.of());
        doAnswer(call -> {
            sql.update("update items set title = 'Pink wallet' where id = ?", changed);
            sql.update("delete from items where id = ?", deleted);
            return scoreAll(call.getArgument(1));
        }).when(scorer).score(any(), any());
        awaitStatus(lost(ana, Map.of()), ana, "DONE").andExpect(jsonPath("$.matches.length()").value(1))
                .andExpect(jsonPath("$.matches[0].item.id").value(same));
    }

    @Test
    void aPostDeletedMeanwhileIsNoProblem() throws Exception {
        found(ben, Map.of());
        CountDownLatch done = new CountDownLatch(1);
        doAnswer(call -> {
            sql.update("delete from items where id = ?", call.<Post>getArgument(0).id());
            done.countDown();
            return scoreAll(call.getArgument(1));
        }).when(scorer).score(any(), any());
        lost(ana, Map.of());
        assertThat(done.await(5, TimeUnit.SECONDS)).isTrue();
        // The next check still works
        doAnswer(call -> scoreAll(call.getArgument(1))).when(scorer).score(any(), any());
        awaitStatus(lost(ana, Map.of()), ana, "DONE").andExpect(jsonPath("$.matches.length()").value(1));
    }

    // Hiding and restoring (FR-6.2)

    @Test
    void aRestoredPostIsComparedWithPostsMadeWhileItWasHidden() throws Exception {
        long before = found(ben, Map.of());
        long lost = lost(ana, Map.of());
        awaitStatus(lost, ana, "DONE");
        setHidden(lost, true);
        view(lost, ana).andExpect(jsonPath("$.matches").isEmpty());
        long during = found(ben, Map.of("date", "2026-12-15"));
        awaitStatus(during, ben, "DONE").andExpect(jsonPath("$.matches").isEmpty());

        setHidden(lost, false);
        awaitStatus(lost, ana, "DONE").andExpect(jsonPath("$.matches.length()").value(2));
        view(before, ben).andExpect(jsonPath("$.matches[0].item.id").value(lost));
        view(during, ben).andExpect(jsonPath("$.matches[0].item.id").value(lost));

        // Restoring a visible post changes nothing
        clearInvocations(scorer);
        setHidden(lost, false);
        view(lost, ana).andExpect(jsonPath("$.status").value("DONE"));
        verify(scorer, never()).score(any(), any());
    }

    @Test
    void aRestoredPostKeepsItsMatchesWhenTheAiFails() throws Exception {
        found(ben, Map.of());
        long lost = lost(ana, Map.of());
        awaitStatus(lost, ana, "DONE");
        doThrow(new IllegalStateException("Gemini is down")).when(scorer).score(any(), any());
        setHidden(lost, true);
        setHidden(lost, false);
        awaitStatus(lost, ana, "UNAVAILABLE").andExpect(jsonPath("$.matches.length()").value(1));
    }

    // Fallback (FR-5.5)

    @Test
    void whenTheAiFailsTheSameCategoryIsShownAndALaterVisitTriesAgain() throws Exception {
        long found = found(ben, Map.of());
        found(ben, Map.of("categoryId", category("Keys")));
        doThrow(new IllegalStateException("Gemini is down")).when(scorer).score(any(), any());

        long lost = lost(ana, Map.of());
        awaitStatus(lost, ana, "UNAVAILABLE").andExpect(jsonPath("$.matches").isEmpty())
                .andExpect(jsonPath("$.similar.length()").value(1))
                .andExpect(jsonPath("$.similar[0].item.id").value(found))
                .andExpect(jsonPath("$.similar[0].score").doesNotExist());
        view(lost, ana);
        verify(scorer, times(1)).score(any(), any());

        doAnswer(call -> scoreAll(call.getArgument(1))).when(scorer).score(any(), any());
        startedMinutesAgo(lost, 2);
        view(lost, ana).andExpect(jsonPath("$.status").value("CHECKING"));
        awaitStatus(lost, ana, "DONE").andExpect(jsonPath("$.matches.length()").value(1));
    }

    @Test
    void aMissingAnswerKeepsTheOthersAndCountsAsAFailure() throws Exception {
        found(ben, Map.of());
        found(ben, Map.of());
        doAnswer(call -> scoreAll(call.getArgument(1)).subList(0, 1)).when(scorer).score(any(), any());
        awaitStatus(lost(ana, Map.of()), ana, "UNAVAILABLE").andExpect(jsonPath("$.matches.length()").value(1));
    }

    @Test
    void aCheckCutOffByARestartStartsAgain() throws Exception {
        found(ben, Map.of());
        long lost = lost(ana, Map.of());
        awaitStatus(lost, ana, "DONE");
        sql.update("update match_checks set status = 'RUNNING' where item_id = ?", lost);
        startedMinutesAgo(lost, 4);
        view(lost, ana);
        awaitStatus(lost, ana, "DONE");
        verify(scorer, times(2)).score(any(), any());
    }

    @Test
    void withoutAKeyPostsStillWorkAndOldPostsAreCheckedOnceThereIsOne() throws Exception {
        when(scorer.isAvailable()).thenReturn(false);
        found(ben, Map.of());
        long lost = lost(ana, Map.of());
        edit(ana, lost, lostForm(Map.of("title", "Wallet")));
        view(lost, ana).andExpect(jsonPath("$.status").value("UNAVAILABLE"))
                .andExpect(jsonPath("$.similar.length()").value(1));
        verify(scorer, never()).score(any(), any());

        // The same as a post from before AI matching was added
        sql.update("delete from match_checks");
        when(scorer.isAvailable()).thenReturn(true);
        view(lost, ana).andExpect(jsonPath("$.status").value("CHECKING"));
        awaitStatus(lost, ana, "DONE").andExpect(jsonPath("$.matches.length()").value(1));
    }

    private List<Score> scoreAll(List<Post> candidates) {
        return candidates.stream().map(post -> new Score(post.id(), score, "Looks the same.")).toList();
    }

    /** What the AI got for this post. */
    @SuppressWarnings("unchecked")
    private List<Post> candidatesOf(long id) {
        ArgumentCaptor<Post> posts = ArgumentCaptor.forClass(Post.class);
        ArgumentCaptor<List<Post>> candidates = ArgumentCaptor.forClass(List.class);
        await().atMost(5, TimeUnit.SECONDS).untilAsserted(() -> {
            verify(scorer, atLeastOnce()).score(posts.capture(), candidates.capture());
            assertThat(posts.getValue().id()).isEqualTo(id);
        });
        return candidates.getValue();
    }

    private ResultActions awaitStatus(long id, String token, String expected) throws Exception {
        await().atMost(5, TimeUnit.SECONDS).untilAsserted(
                () -> view(id, token).andExpect(jsonPath("$.status").value(expected)));
        return view(id, token);
    }

    private ResultActions view(long id, String token) throws Exception {
        return mvc.perform(get("/api/items/" + id + "/matches").header("Authorization", "Bearer " + token));
    }

    private long lost(String token, Map<String, String> changes) throws Exception {
        return create(token, lostForm(changes));
    }

    private long found(String token, Map<String, String> changes) throws Exception {
        return create(token, foundForm(changes));
    }

    private Map<String, String> lostForm(Map<String, String> changes) {
        Map<String, String> form = new HashMap<>(Map.of("type", "LOST", "title", "Black wallet",
                "description", "Leather, with a school ID", "categoryId", category("Wallets and purses"),
                "location", "Library", "date", "2026-12-14"));
        form.putAll(changes);
        return form;
    }

    private Map<String, String> foundForm(Map<String, String> changes) {
        Map<String, String> form = lostForm(Map.of("type", "FOUND", "verificationQuestion", "What sticker is inside?"));
        form.putAll(changes);
        return form;
    }

    /** Waits for earlier checks first. Otherwise they could still find the new post. */
    private long create(String token, Map<String, String> form) throws Exception {
        await().atMost(5, TimeUnit.SECONDS).until(() -> sql.queryForObject(
                "select count(*) from match_checks where status = 'RUNNING'", Integer.class) == 0);
        JsonNode item = json.readTree(send(multipart("/api/items"), token, form)
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString());
        return item.get("id").asLong();
    }

    private void edit(String token, long id, Map<String, String> form) throws Exception {
        send(multipart(HttpMethod.PUT, "/api/items/" + id), token, form).andExpect(status().isOk());
    }

    private ResultActions send(MockMultipartHttpServletRequestBuilder request, String token,
                               Map<String, String> form) throws Exception {
        form.forEach(request::param);
        request.file(new MockMultipartFile("photo", "photo.jpg", "image/jpeg", new byte[] {1}));
        return mvc.perform(request.header("Authorization", "Bearer " + token));
    }

    private void setHidden(long id, boolean hidden) throws Exception {
        String admin = tokens.createToken(users.findByEmail("admin@example.com").orElseThrow());
        mvc.perform(patch("/api/admin/items/" + id + "/visibility").header("Authorization", "Bearer " + admin)
                .contentType(MediaType.APPLICATION_JSON).content("{\"hidden\": " + hidden + "}"))
                .andExpect(status().isOk());
    }

    private void setStatus(long id, String status) {
        sql.update("update items set status = ? where id = ?", status, id);
    }

    private void startedMinutesAgo(long id, int minutes) {
        sql.update("update match_checks set started_at = dateadd('MINUTE', ?, started_at) where item_id = ?",
                -minutes, id);
    }

    private String category(String name) {
        return categories.findAll().stream().filter(category -> category.getName().equals(name))
                .findFirst().orElseThrow().getId().toString();
    }

    private String addUser(String name, String email) {
        return tokens.createToken(users.save(new User(name, email, "0917 000 0001", "x", Role.USER)));
    }
}
