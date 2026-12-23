package edu.sst.campusequipmentlending.controller;

import edu.sst.campusequipmentlending.dto.LendingDeskProfileCreateRequest;
import edu.sst.campusequipmentlending.dto.LendingDeskProfilePageResponse;
import edu.sst.campusequipmentlending.dto.LendingDeskProfilePatchRequest;
import edu.sst.campusequipmentlending.dto.LendingDeskProfileReplaceRequest;
import edu.sst.campusequipmentlending.dto.LendingDeskProfileResponse;
import edu.sst.campusequipmentlending.service.LendingDeskProfileService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/profiles")
public class LendingDeskProfileController {

    private final LendingDeskProfileService profileService;

    public LendingDeskProfileController(LendingDeskProfileService profileService) {
        this.profileService = profileService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public LendingDeskProfileResponse create(@Valid @RequestBody LendingDeskProfileCreateRequest request) {
        return profileService.create(request);
    }

    @GetMapping
    public LendingDeskProfilePageResponse findAll(
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) int size) {
        return profileService.findAll(page, size);
    }

    @GetMapping("/{id}")
    public LendingDeskProfileResponse findById(@PathVariable @Positive Long id) {
        return profileService.findById(id);
    }

    @PutMapping("/{id}")
    public LendingDeskProfileResponse replace(@PathVariable @Positive Long id,
            @Valid @RequestBody LendingDeskProfileReplaceRequest request) {
        return profileService.replace(id, request);
    }

    @PatchMapping("/{id}")
    public LendingDeskProfileResponse patch(@PathVariable @Positive Long id,
            @Valid @RequestBody LendingDeskProfilePatchRequest request) {
        return profileService.patch(id, request);
    }

    /** Example: GET /api/profiles/search?tag=camera */
    @GetMapping("/search")
    public LendingDeskProfilePageResponse searchByTag(
            @RequestParam @NotBlank @Size(max = 40) String tag,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) int size) {
        return profileService.searchByTag(tag, page, size);
    }
}
