package edu.sst.campusequipmentlending;

import edu.sst.campusequipmentlending.controller.LendingDeskProfileController;
import edu.sst.campusequipmentlending.exception.InvalidRequestException;
import edu.sst.campusequipmentlending.service.LendingDeskProfileService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.json.JsonCompareMode.STRICT;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Replaces the service with one that fails, to exercise handlers a normal request cannot reach. */
@WebMvcTest(LendingDeskProfileController.class)
class UnexpectedErrorTests {

    @Autowired
    private MockMvc mvc;
    @MockitoBean
    private LendingDeskProfileService profileService;

    @Test
    void unexpectedExceptionGivesASafe500() throws Exception {
        when(profileService.findById(1L)).thenThrow(new IllegalStateException("secret database detail"));

        mvc.perform(get("/api/profiles/1"))
                .andExpect(status().isInternalServerError())
                .andExpect(content().json("""
                        {"status": 500, "message": "Internal server error", "path": "/api/profiles/1", "errors": {}}""",
                        STRICT));
    }

    @Test
    void invalidDataFoundByTheServiceIsA400() throws Exception {
        when(profileService.findById(1L)).thenThrow(new InvalidRequestException("Not allowed"));

        mvc.perform(get("/api/profiles/1"))
                .andExpect(status().isBadRequest())
                .andExpect(content().json("""
                        {"status": 400, "message": "Not allowed", "path": "/api/profiles/1", "errors": {}}""", STRICT));
    }
}
