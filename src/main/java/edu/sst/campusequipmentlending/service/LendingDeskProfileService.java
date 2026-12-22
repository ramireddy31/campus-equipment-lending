package edu.sst.campusequipmentlending.service;

import edu.sst.campusequipmentlending.dto.LendingDeskProfileCreateRequest;
import edu.sst.campusequipmentlending.dto.LendingDeskProfilePatchRequest;
import edu.sst.campusequipmentlending.dto.LendingDeskProfileReplaceRequest;
import edu.sst.campusequipmentlending.dto.LendingDeskProfileResponse;
import edu.sst.campusequipmentlending.entity.LendingDeskProfile;
import edu.sst.campusequipmentlending.repository.LendingDeskProfileRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Locale;

@Service
@Transactional
public class LendingDeskProfileService {

    private final LendingDeskProfileRepository profileRepository;

    public LendingDeskProfileService(LendingDeskProfileRepository profileRepository) {
        this.profileRepository = profileRepository;
    }

    public LendingDeskProfileResponse create(LendingDeskProfileCreateRequest request) {
        String email = normalizeEmail(request.email());
        requireEmailAvailable(email, null);

        LendingDeskProfile profile = new LendingDeskProfile();
        profile.setName(request.name().trim());
        profile.setEmail(email);
        profile.setEquipmentSummary(request.equipmentSummary().trim());
        profile.setSupportedCategories(TagRules.clean(request.supportedCategories()));
        return save(profile);
    }

    @Transactional(readOnly = true)
    public List<LendingDeskProfileResponse> findAll() {
        return toResponses(profileRepository.findAll(Sort.by("id")));
    }

    @Transactional(readOnly = true)
    public LendingDeskProfileResponse findById(Long id) {
        return toResponse(getProfile(id));
    }

    /** PUT: every editable field is overwritten. The ID always comes from the stored record. */
    public LendingDeskProfileResponse replace(Long id, LendingDeskProfileReplaceRequest request) {
        LendingDeskProfile profile = getProfile(id);
        String email = normalizeEmail(request.email());
        requireEmailAvailable(email, id);

        profile.setName(request.name().trim());
        profile.setEmail(email);
        profile.setEquipmentSummary(request.equipmentSummary().trim());
        profile.setSupportedCategories(TagRules.clean(request.supportedCategories()));
        return save(profile);
    }

    /** PATCH: a null field, whether omitted or sent as null, leaves the stored value unchanged. */
    public LendingDeskProfileResponse patch(Long id, LendingDeskProfilePatchRequest request) {
        LendingDeskProfile profile = getProfile(id);

        if (request.email() != null) {
            String email = normalizeEmail(request.email());
            requireEmailAvailable(email, id);
            profile.setEmail(email);
        }
        if (request.name() != null) {
            profile.setName(request.name().trim());
        }
        if (request.equipmentSummary() != null) {
            profile.setEquipmentSummary(request.equipmentSummary().trim());
        }
        if (request.supportedCategories() != null) {
            profile.setSupportedCategories(TagRules.clean(request.supportedCategories()));
        }
        return save(profile);
    }

    @Transactional(readOnly = true)
    public List<LendingDeskProfileResponse> searchByTag(String tag) {
        return toResponses(profileRepository.findDistinctByTag(TagRules.requireSearchTag(tag)));
    }

    private LendingDeskProfile getProfile(Long id) {
        return profileRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Profile " + id + " was not found"));
    }

    /** A profile may keep its own email, so its own ID is ignored during an update. */
    private void requireEmailAvailable(String email, Long currentId) {
        profileRepository.findByEmailIgnoreCase(email)
                .filter(existing -> !existing.getId().equals(currentId))
                .ifPresent(existing -> {
                    throw emailConflict();
                });
    }

    /**
     * Flushes now so the unique constraint is checked here. It catches two requests that
     * both pass requireEmailAvailable at the same moment.
     */
    private LendingDeskProfileResponse save(LendingDeskProfile profile) {
        try {
            return toResponse(profileRepository.saveAndFlush(profile));
        } catch (DataIntegrityViolationException ex) {
            throw emailConflict();
        }
    }

    private static ResponseStatusException emailConflict() {
        return new ResponseStatusException(HttpStatus.CONFLICT, "A profile with this contact email already exists");
    }

    private static String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private static List<LendingDeskProfileResponse> toResponses(List<LendingDeskProfile> profiles) {
        return profiles.stream().map(LendingDeskProfileService::toResponse).toList();
    }

    private static LendingDeskProfileResponse toResponse(LendingDeskProfile profile) {
        return new LendingDeskProfileResponse(
                profile.getId(),
                profile.getName(),
                profile.getEmail(),
                profile.getEquipmentSummary(),
                TagRules.sorted(profile.getSupportedCategories()));
    }
}
