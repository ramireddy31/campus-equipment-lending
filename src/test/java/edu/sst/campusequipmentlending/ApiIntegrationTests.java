package edu.sst.campusequipmentlending;

import com.jayway.jsonpath.JsonPath;
import edu.sst.campusequipmentlending.repository.EquipmentItemRepository;
import edu.sst.campusequipmentlending.repository.LendingDeskProfileRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class ApiIntegrationTests {

    private static final String PROFILES = "/api/profiles";
    private static final String LISTINGS = "/api/listings";

    @Autowired
    private MockMvc mvc;
    @Autowired
    private EquipmentItemRepository itemRepository;
    @Autowired
    private LendingDeskProfileRepository profileRepository;

    @BeforeEach
    void clearDatabase() {
        itemRepository.deleteAll();
        profileRepository.deleteAll();
    }

    // ---------- Sample from the assignment ----------

    @Test
    void sampleWalkThrough() throws Exception {
        int desk = createProfile("Media Lab Lending Desk", "media-desk@example.test", "media");
        int camera = createListing("Camera CAM-014", desk, "camera");

        mvc.perform(get(PROFILES + "/search").param("tag", "media"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].id", contains(desk)));
        mvc.perform(get(LISTINGS + "/search").param("tag", "camera"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].id", contains(camera)));
        mvc.perform(get(LISTINGS + "/by-owner/" + desk))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].assetName").value("Camera CAM-014"))
                .andExpect(jsonPath("$.content[0].ownerId").value(desk));
    }

    // ---------- Profiles ----------

    @Test
    void profileResponsesContainOnlyDtoFields() throws Exception {
        int id = createProfile("Desk", "desk@example.test", "media", "audio");

        mvc.perform(get(PROFILES + "/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.keys()", containsInAnyOrder(
                        "id", "name", "email", "equipmentSummary", "supportedCategories")))
                .andExpect(jsonPath("$.supportedCategories", contains("audio", "media")));
        mvc.perform(get(PROFILES))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].id", contains(id)));
    }

    @Test
    void replaceProfileOverwritesEverythingButKeepsTheId() throws Exception {
        int id = createProfile("Desk", "desk@example.test", "media");

        send(HttpMethod.PUT, PROFILES + "/" + id, """
                {"id": 999, "name": "New name", "email": "new@example.test",
                 "equipmentSummary": "New summary", "supportedCategories": ["tools"]}""")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id));
        mvc.perform(get(PROFILES + "/" + id))
                .andExpect(jsonPath("$.name").value("New name"))
                .andExpect(jsonPath("$.email").value("new@example.test"))
                .andExpect(jsonPath("$.equipmentSummary").value("New summary"))
                .andExpect(jsonPath("$.supportedCategories", contains("tools")));
    }

    @Test
    void replaceProfileNeedsTheFullState() throws Exception {
        int id = createProfile("Desk", "desk@example.test", "media");

        send(HttpMethod.PUT, PROFILES + "/" + id, """
                {"name": "Only a name"}""").andExpect(status().isBadRequest());
        mvc.perform(get(PROFILES + "/" + id)).andExpect(jsonPath("$.name").value("Desk"));
    }

    @Test
    void patchProfileChangesOnlySuppliedFields() throws Exception {
        int id = createProfile("Desk", "desk@example.test", "media");

        send(HttpMethod.PATCH, PROFILES + "/" + id, """
                {"name": "  Renamed  "}""").andExpect(status().isOk());
        send(HttpMethod.PATCH, PROFILES + "/" + id, "{}").andExpect(status().isOk());
        mvc.perform(get(PROFILES + "/" + id))
                .andExpect(jsonPath("$.name").value("Renamed"))
                .andExpect(jsonPath("$.email").value("desk@example.test"))
                .andExpect(jsonPath("$.equipmentSummary").value("Summary"))
                .andExpect(jsonPath("$.supportedCategories", contains("media")));

        send(HttpMethod.PATCH, PROFILES + "/" + id, """
                {"supportedCategories": []}""")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Renamed"))
                .andExpect(jsonPath("$.supportedCategories", hasSize(0)));
    }

    @Test
    void duplicateEmailIsAConflictInAnyLetterCase() throws Exception {
        createProfile("First", "first@example.test", "media");
        int second = createProfile("Second", "second@example.test", "media");

        send(HttpMethod.POST, PROFILES, profile("Third", "FIRST@Example.Test", "media"))
                .andExpect(status().isConflict());
        send(HttpMethod.PUT, PROFILES + "/" + second, profile("Second", "First@example.test", "media"))
                .andExpect(status().isConflict());
        send(HttpMethod.PATCH, PROFILES + "/" + second, """
                {"email": "first@example.test"}""").andExpect(status().isConflict());
        mvc.perform(get(PROFILES + "/" + second)).andExpect(jsonPath("$.email").value("second@example.test"));
    }

    @Test
    void profileMayKeepItsOwnEmail() throws Exception {
        int id = createProfile("Desk", "desk@example.test", "media");

        send(HttpMethod.PUT, PROFILES + "/" + id, profile("Desk", "DESK@example.test", "media"))
                .andExpect(status().isOk());
        send(HttpMethod.PATCH, PROFILES + "/" + id, """
                {"email": "desk@example.test"}""").andExpect(status().isOk());
    }

    // ---------- Listings ----------

    @Test
    void replaceListingCanMoveItToAnotherExistingOwner() throws Exception {
        int first = createProfile("First", "first@example.test", "media");
        int second = createProfile("Second", "second@example.test", "tools");
        int item = createListing("Camera", first, "camera");

        send(HttpMethod.PUT, LISTINGS + "/" + item, listing("Drill", second, "tools"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.keys()", containsInAnyOrder(
                        "id", "assetName", "description", "equipmentCategories", "ownerId")))
                .andExpect(jsonPath("$.id").value(item))
                .andExpect(jsonPath("$.assetName").value("Drill"))
                .andExpect(jsonPath("$.equipmentCategories", contains("tools")))
                .andExpect(jsonPath("$.ownerId").value(second));
        mvc.perform(get(LISTINGS + "/by-owner/" + first)).andExpect(jsonPath("$.content", hasSize(0)));
        send(HttpMethod.PUT, LISTINGS + "/" + item, """
                {"assetName": "Only a name"}""").andExpect(status().isBadRequest());
    }

    @Test
    void patchListingChangesOnlySuppliedFields() throws Exception {
        int desk = createProfile("Desk", "desk@example.test", "media");
        int item = createListing("Camera", desk, "camera", "video");

        send(HttpMethod.PATCH, LISTINGS + "/" + item, """
                {"description": "Lens replaced"}""").andExpect(status().isOk());
        send(HttpMethod.PATCH, LISTINGS + "/" + item, "{}").andExpect(status().isOk());
        mvc.perform(get(LISTINGS + "/" + item))
                .andExpect(jsonPath("$.description").value("Lens replaced"))
                .andExpect(jsonPath("$.assetName").value("Camera"))
                .andExpect(jsonPath("$.equipmentCategories", contains("camera", "video")))
                .andExpect(jsonPath("$.ownerId").value(desk));

        send(HttpMethod.PATCH, LISTINGS + "/" + item, """
                {"equipmentCategories": []}""")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.equipmentCategories", hasSize(0)));
    }

    @Test
    void unknownOwnerIsNotFound() throws Exception {
        int desk = createProfile("Desk", "desk@example.test", "media");
        int item = createListing("Camera", desk, "camera");

        send(HttpMethod.POST, LISTINGS, listing("Camera", 999_999, "camera")).andExpect(status().isNotFound());
        send(HttpMethod.PUT, LISTINGS + "/" + item, listing("Camera", 999_999, "camera"))
                .andExpect(status().isNotFound());
        send(HttpMethod.PATCH, LISTINGS + "/" + item, """
                {"assetName": "Changed", "ownerId": 999999}""").andExpect(status().isNotFound());
        mvc.perform(get(LISTINGS + "/by-owner/999999")).andExpect(status().isNotFound());
        mvc.perform(get(LISTINGS + "/" + item)).andExpect(jsonPath("$.assetName").value("Camera"));
    }

    @Test
    void ownerWithoutListingsReturnsAnEmptyPage() throws Exception {
        int desk = createProfile("Desk", "desk@example.test", "media");
        mvc.perform(get(LISTINGS + "/by-owner/" + desk))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(0)));
    }

    // ---------- Rules shared by both modules ----------

    @ParameterizedTest
    @ValueSource(strings = {PROFILES, LISTINGS})
    void emptyListsAndMissingRecords(String path) throws Exception {
        int desk = createProfile("Desk", "desk@example.test", "media");
        String body = path.equals(PROFILES) ? profile("New", "new@example.test", "tag") : listing("New", desk, "tag");

        mvc.perform(get(path + "/search").param("tag", "nothing-has-this"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content", hasSize(0)));
        mvc.perform(get(path + "/999999")).andExpect(status().isNotFound());
        send(HttpMethod.PUT, path + "/999999", body).andExpect(status().isNotFound());
        send(HttpMethod.PATCH, path + "/999999", "{}").andExpect(status().isNotFound());
    }

    @Test
    void tagSearchIgnoresCaseMatchesWholeTagsAndReturnsEachRecordOnce() throws Exception {
        int desk = createProfile("Desk", "desk@example.test", "Media", "MEDIA", " Audio Gear ");
        int item = createListing("Camera", desk, "Camera", "camera", "video");
        createListing("Camera bag", desk, "camera-bag");

        mvc.perform(get(PROFILES + "/search").param("tag", "mEdIa"))
                .andExpect(jsonPath("$.content[*].id", contains(desk)))
                .andExpect(jsonPath("$.content[0].supportedCategories", contains("Audio Gear", "Media")));
        mvc.perform(get(LISTINGS + "/search").param("tag", "CAMERA"))
                .andExpect(jsonPath("$.content[*].id", contains(item)))
                .andExpect(jsonPath("$.content[0].equipmentCategories", contains("Camera", "video")));
        mvc.perform(get(LISTINGS + "/search").param("tag", "cam")).andExpect(jsonPath("$.content", hasSize(0)));
        mvc.perform(get(LISTINGS + "/search").param("tag", "%")).andExpect(jsonPath("$.content", hasSize(0)));
    }

    // ---------- Helpers ----------

    private ResultActions send(HttpMethod method, String path, String body) throws Exception {
        return mvc.perform(request(method, path).contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private int createProfile(String name, String email, String... tags) throws Exception {
        return createdId(send(HttpMethod.POST, PROFILES, profile(name, email, tags)));
    }

    private int createListing(String name, int ownerId, String... tags) throws Exception {
        return createdId(send(HttpMethod.POST, LISTINGS, listing(name, ownerId, tags)));
    }

    private static int createdId(ResultActions result) throws Exception {
        String json = result.andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return JsonPath.read(json, "$.id");
    }

    private static String profile(String name, String email, String... tags) {
        return """
                {"name": "%s", "email": "%s", "equipmentSummary": "Summary", "supportedCategories": ["%s"]}"""
                .formatted(name, email, String.join("\",\"", tags));
    }

    private static String listing(String name, int ownerId, String... tags) {
        return """
                {"assetName": "%s", "description": "Description", "equipmentCategories": ["%s"], "ownerId": %d}"""
                .formatted(name, String.join("\",\"", tags), ownerId);
    }
}
