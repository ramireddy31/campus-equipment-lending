package edu.sst.campusequipmentlending;

import edu.sst.campusequipmentlending.entity.EquipmentItem;
import edu.sst.campusequipmentlending.entity.LendingDeskProfile;
import edu.sst.campusequipmentlending.repository.EquipmentItemRepository;
import edu.sst.campusequipmentlending.repository.LendingDeskProfileRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

import static org.hamcrest.Matchers.aMapWithSize;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.notNullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Lab 03: field rules, paging of the five collection routes, and the error body. */
@SpringBootTest
@AutoConfigureMockMvc
class ValidationAndPagingTests {

    private static final String PROFILES = "/api/profiles";
    private static final String LISTINGS = "/api/listings";

    @Autowired
    private MockMvc mvc;
    @Autowired
    private EquipmentItemRepository itemRepository;
    @Autowired
    private LendingDeskProfileRepository profileRepository;

    private LendingDeskProfile desk;
    private EquipmentItem item;

    @BeforeEach
    void storeOneOfEach() {
        itemRepository.deleteAll();
        profileRepository.deleteAll();
        desk = saveDesk("desk@example.test", "media");
        item = saveItem(desk, "camera");
    }

    // ---------- Field rules. Each invalid value is tried with POST, PUT and PATCH. ----------

    /** Field, invalid JSON value, and the name expected in "errors". */
    static Stream<List<String>> invalidProfileFields() {
        return Stream.of(
                List.of("name", "null", "name"),
                List.of("name", "\"   \"", "name"),
                List.of("name", "\" a \"", "name"),
                List.of("name", text(101), "name"),
                List.of("email", "null", "email"),
                List.of("email", "\"\"", "email"),
                List.of("email", "\"not-an-email\"", "email"),
                List.of("email", "\"a@" + ("b".repeat(60) + ".").repeat(5) + "test\"", "email"),
                List.of("equipmentSummary", "null", "equipmentSummary"),
                List.of("equipmentSummary", "\"  four  \"", "equipmentSummary"),
                List.of("equipmentSummary", text(1001), "equipmentSummary"),
                List.of("supportedCategories", "null", "supportedCategories"),
                List.of("supportedCategories", tags(11), "supportedCategories"),
                List.of("supportedCategories", "[\"ok\", \" \"]", "supportedCategories[1]"),
                List.of("supportedCategories", "[null]", "supportedCategories[0]"),
                List.of("supportedCategories", "[" + text(41) + "]", "supportedCategories[0]"));
    }

    static Stream<List<String>> invalidListingFields() {
        return Stream.of(
                List.of("assetName", "null", "assetName"),
                List.of("assetName", "\" a \"", "assetName"),
                List.of("assetName", text(101), "assetName"),
                List.of("description", "null", "description"),
                List.of("description", "\"  four  \"", "description"),
                List.of("description", text(1001), "description"),
                List.of("equipmentCategories", "null", "equipmentCategories"),
                List.of("equipmentCategories", tags(11), "equipmentCategories"),
                List.of("equipmentCategories", "[\"\"]", "equipmentCategories[0]"),
                List.of("ownerId", "null", "ownerId"),
                List.of("ownerId", "0", "ownerId"),
                List.of("ownerId", "-1", "ownerId"));
    }

    @ParameterizedTest
    @MethodSource("invalidProfileFields")
    void invalidProfileFieldIsRejectedAndNothingChanges(List<String> example) throws Exception {
        rejectEverywhere(PROFILES, desk.getId(), profile(example.get(0), example.get(1)), example);
    }

    @ParameterizedTest
    @MethodSource("invalidListingFields")
    void invalidListingFieldIsRejectedAndNothingChanges(List<String> example) throws Exception {
        rejectEverywhere(LISTINGS, item.getId(), listing(example.get(0), example.get(1)), example);
    }

    private void rejectEverywhere(String path, Long id, String fullBody, List<String> example) throws Exception {
        String record = path + "/" + id;
        String before = mvc.perform(get(record)).andReturn().getResponse().getContentAsString();
        String patch = "{\"%s\": %s}".formatted(example.get(0), example.get(1));

        expectFieldError(send(HttpMethod.POST, path, fullBody), path, example.get(2));
        expectFieldError(send(HttpMethod.PUT, record, fullBody), record, example.get(2));
        expectFieldError(send(HttpMethod.PATCH, record, patch), record, example.get(2));

        mvc.perform(get(record)).andExpect(content().json(before));
        mvc.perform(get(path)).andExpect(jsonPath("$.totalElements").value(1));
    }

    @Test
    void missingFieldsAreAllReported() throws Exception {
        send(HttpMethod.POST, PROFILES, "{}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.keys()", containsInAnyOrder(
                        "name", "email", "equipmentSummary", "supportedCategories")));
        send(HttpMethod.PUT, LISTINGS + "/" + item.getId(), "{}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.keys()", containsInAnyOrder(
                        "assetName", "description", "equipmentCategories", "ownerId")));
    }

    @Test
    void valuesAtTheLimitsAreAcceptedAndTrimmed() throws Exception {
        send(HttpMethod.POST, PROFILES, """
                {"name": "  ab  ", "email": " New@Example.test ", "equipmentSummary": " 12345 ",
                 "supportedCategories": []}""")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("ab"))
                .andExpect(jsonPath("$.email").value("new@example.test"))
                .andExpect(jsonPath("$.equipmentSummary").value("12345"))
                .andExpect(jsonPath("$.supportedCategories", hasSize(0)));
        send(HttpMethod.POST, LISTINGS, """
                {"assetName": %s, "description": %s, "equipmentCategories": %s, "ownerId": %d}"""
                .formatted(text(100), text(1000), tags(10), desk.getId()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.equipmentCategories", hasSize(10)));
        send(HttpMethod.PATCH, LISTINGS + "/" + item.getId(), "{\"equipmentCategories\": [\"  %s  \"]}"
                .formatted("t".repeat(40)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.equipmentCategories", contains("t".repeat(40))));
    }

    // ---------- IDs and query parameters ----------

    @ParameterizedTest
    @ValueSource(strings = {"0", "-5"})
    void idsMustBePositive(String id) throws Exception {
        for (String path : List.of(PROFILES + "/" + id, LISTINGS + "/" + id)) {
            expectFieldError(mvc.perform(get(path)), path, "id");
            expectFieldError(send(HttpMethod.PATCH, path, "{}"), path, "id");
        }
        expectFieldError(send(HttpMethod.PUT, PROFILES + "/" + id, profile("name", "\"Desk\"")), PROFILES + "/" + id, "id");
        expectFieldError(send(HttpMethod.PUT, LISTINGS + "/" + id, listing("assetName", "\"Unit\"")), LISTINGS + "/" + id, "id");
        String byOwner = LISTINGS + "/by-owner/" + id;
        expectFieldError(mvc.perform(get(byOwner)), byOwner, "ownerId");
    }

    @Test
    void invalidIdAndInvalidBodyAreReportedTogether() throws Exception {
        send(HttpMethod.PUT, PROFILES + "/0", profile("name", "\"\""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.keys()", containsInAnyOrder("id", "name")));
    }

    @ParameterizedTest
    @CsvSource({"page,-1", "page,abc", "page,99999999999", "size,0", "size,-1", "size,101", "size,ten"})
    void invalidPagingIsRejectedOnEveryCollectionRoute(String parameter, String value) throws Exception {
        for (String path : collectionRoutes()) {
            expectFieldError(mvc.perform(get(path).param("tag", "media").param(parameter, value)), path, parameter);
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {PROFILES + "/search", LISTINGS + "/search"})
    void searchNeedsATagOf1To40Characters(String path) throws Exception {
        expectFieldError(mvc.perform(get(path)), path, "tag");
        expectFieldError(mvc.perform(get(path).param("tag", "")), path, "tag");
        expectFieldError(mvc.perform(get(path).param("tag", "   ")), path, "tag");
        expectFieldError(mvc.perform(get(path).param("tag", "t".repeat(41))), path, "tag");
        mvc.perform(get(path).param("tag", "  " + "t".repeat(40) + "  ")).andExpect(status().isOk());
    }

    // ---------- Paging ----------

    @Test
    void everyCollectionRouteReturnsOrderedPages() throws Exception {
        List<Long> deskIds = new ArrayList<>(List.of(desk.getId()));
        List<Long> itemIds = new ArrayList<>(List.of(item.getId()));
        for (int i = 1; i <= 11; i++) {
            deskIds.add(saveDesk("desk" + i + "@example.test", "media", "audio").getId());
            itemIds.add(saveItem(desk, "Camera", "video").getId());
        }
        LendingDeskProfile other = saveDesk("other@example.test", "tools");
        saveItem(other, "tools");

        expectPages(PROFILES + "/search?tag=MEDIA", deskIds);
        expectPages(LISTINGS + "/search?tag=camera", itemIds);
        expectPages(LISTINGS + "/by-owner/" + desk.getId() + "?", itemIds);
        mvc.perform(get(PROFILES)).andExpect(jsonPath("$.totalElements").value(13));
        mvc.perform(get(LISTINGS)).andExpect(jsonPath("$.totalElements").value(13));
    }

    /** 12 matching records: a default page of 10, a last page of 2, then pages after the end. */
    private void expectPages(String path, List<Long> ids) throws Exception {
        Integer[] expected = ids.stream().map(Long::intValue).toArray(Integer[]::new);

        mvc.perform(get(path))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.keys()", containsInAnyOrder(
                        "content", "page", "size", "totalElements", "totalPages", "first", "last")))
                .andExpect(jsonPath("$.content[*].id", contains(List.of(expected).subList(0, 10).toArray())));
        expectPage(path, 0, 10, 10, 12, 2, true, false);
        expectPage(path, 1, 10, 2, 12, 2, false, true);
        expectPage(path, 1, 5, 5, 12, 3, false, false);
        expectPage(path, 0, 100, 12, 12, 1, true, true);
        expectPage(path, 7, 10, 0, 12, 2, false, true);
        expectPage(path, Integer.MAX_VALUE, 100, 0, 12, 1, false, true);
    }

    @Test
    void noMatchesIsBothFirstAndLast() throws Exception {
        itemRepository.deleteAll();

        for (String path : List.of(PROFILES + "/search?tag=none", LISTINGS + "?", LISTINGS + "/search?tag=none",
                LISTINGS + "/by-owner/" + desk.getId() + "?")) {
            expectPage(path, 0, 10, 0, 0, 0, true, true);
            expectPage(path, 3, 10, 0, 0, 0, true, true);
        }
    }

    private void expectPage(String path, int page, int size, int records, int total, int pages,
            boolean first, boolean last) throws Exception {
        mvc.perform(get(path).param("page", "" + page).param("size", "" + size))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(records)))
                .andExpect(jsonPath("$.page").value(page))
                .andExpect(jsonPath("$.size").value(size))
                .andExpect(jsonPath("$.totalElements").value(total))
                .andExpect(jsonPath("$.totalPages").value(pages))
                .andExpect(jsonPath("$.first").value(first))
                .andExpect(jsonPath("$.last").value(last));
    }

    // ---------- Error body ----------

    @Test
    void missingRecordsAndDuplicateEmailUseTheErrorBody() throws Exception {
        saveDesk("taken@example.test", "media");

        expectError(mvc.perform(get(PROFILES + "/999999")), 404, PROFILES + "/999999");
        expectError(mvc.perform(get(LISTINGS + "/999999")), 404, LISTINGS + "/999999");
        expectError(mvc.perform(get(LISTINGS + "/by-owner/999999")), 404, LISTINGS + "/by-owner/999999");
        expectError(send(HttpMethod.POST, LISTINGS, listing("ownerId", "999999")), 404, LISTINGS);
        expectError(send(HttpMethod.POST, PROFILES, profile("email", "\"TAKEN@example.test\"")), 409, PROFILES);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "not json", "{\"name\": ", "[]", "null", "{\"name\": {}}", "{\"supportedCategories\": \"media\"}"})
    void malformedBodyIsRejected(String body) throws Exception {
        String record = PROFILES + "/" + desk.getId();
        expectError(send(HttpMethod.POST, PROFILES, body), 400, PROFILES);
        expectError(send(HttpMethod.PUT, record, body), 400, record);
        expectError(send(HttpMethod.PATCH, record, body), 400, record);
    }

    @ParameterizedTest
    @ValueSource(strings = {"\"abc\"", "1.9", "true", "99999999999999999999"})
    void ownerIdMustBeAWholeNumber(String value) throws Exception {
        expectError(send(HttpMethod.POST, LISTINGS, listing("ownerId", value)), 400, LISTINGS);
        String record = LISTINGS + "/" + item.getId();
        expectError(send(HttpMethod.PATCH, record, "{\"ownerId\": " + value + "}"), 400, record);
    }

    @Test
    void nonNumericIdIsRejected() throws Exception {
        expectFieldError(mvc.perform(get(PROFILES + "/abc")), PROFILES + "/abc", "id");
        expectFieldError(mvc.perform(get(LISTINGS + "/by-owner/abc")), LISTINGS + "/by-owner/abc", "ownerId");
    }

    @Test
    void frameworkErrorsKeepTheirStatus() throws Exception {
        expectError(mvc.perform(request(HttpMethod.DELETE, PROFILES)), 405, PROFILES)
                .andExpect(header().string("Allow", notNullValue()));
        expectError(mvc.perform(request(HttpMethod.POST, PROFILES).contentType(MediaType.TEXT_PLAIN).content("x")),
                415, PROFILES);
        expectError(mvc.perform(get(PROFILES).accept(MediaType.APPLICATION_XML)), 406, PROFILES);
        expectError(mvc.perform(get("/api/unknown")), 404, "/api/unknown");
    }

    private static ResultActions expectError(ResultActions result, int status, String path) throws Exception {
        return result.andExpect(status().is(status))
                .andExpect(jsonPath("$.keys()", containsInAnyOrder("status", "message", "path", "errors")))
                .andExpect(jsonPath("$.status").value(status))
                .andExpect(jsonPath("$.message").isNotEmpty())
                .andExpect(jsonPath("$.path").value(path))
                .andExpect(jsonPath("$.errors", aMapWithSize(0)));
    }

    private static void expectFieldError(ResultActions result, String path, String field) throws Exception {
        result.andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.path").value(path))
                .andExpect(jsonPath("$.errors.keys()", contains(field)));
    }

    // ---------- Helpers ----------

    private List<String> collectionRoutes() {
        return List.of(PROFILES, PROFILES + "/search", LISTINGS, LISTINGS + "/search",
                LISTINGS + "/by-owner/" + desk.getId());
    }

    private ResultActions send(HttpMethod method, String path, String body) throws Exception {
        return mvc.perform(request(method, path).contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private LendingDeskProfile saveDesk(String email, String... tags) {
        LendingDeskProfile profile = new LendingDeskProfile();
        profile.setName("Desk");
        profile.setEmail(email);
        profile.setEquipmentSummary("Summary");
        profile.setSupportedCategories(Set.of(tags));
        return profileRepository.save(profile);
    }

    private EquipmentItem saveItem(LendingDeskProfile owner, String... tags) {
        EquipmentItem unit = new EquipmentItem();
        unit.setAssetName("Unit");
        unit.setDescription("Description");
        unit.setOwner(owner);
        unit.setEquipmentCategories(Set.of(tags));
        return itemRepository.save(unit);
    }

    /** A valid profile body with one field replaced by the given JSON value. */
    private static String profile(String field, String json) {
        return body(List.of("name", "\"New desk\"", "email", "\"new@example.test\"",
                "equipmentSummary", "\"New summary\"", "supportedCategories", "[\"tools\"]"), field, json);
    }

    private String listing(String field, String json) {
        return body(List.of("assetName", "\"New unit\"", "description", "\"New description\"",
                "equipmentCategories", "[\"tools\"]", "ownerId", "" + desk.getId()), field, json);
    }

    private static String body(List<String> valid, String field, String json) {
        List<String> parts = new ArrayList<>();
        for (int i = 0; i < valid.size(); i += 2) {
            String name = valid.get(i);
            parts.add("\"%s\": %s".formatted(name, name.equals(field) ? json : valid.get(i + 1)));
        }
        return "{" + String.join(", ", parts) + "}";
    }

    private static String text(int length) {
        return "\"" + "x".repeat(length) + "\"";
    }

    private static String tags(int count) {
        List<String> tags = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            tags.add("\"tag" + i + "\"");
        }
        return "[" + String.join(", ", tags) + "]";
    }
}
