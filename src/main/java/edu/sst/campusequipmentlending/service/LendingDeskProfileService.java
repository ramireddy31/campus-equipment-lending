package edu.sst.campusequipmentlending.service;

import edu.sst.campusequipmentlending.dto.LendingDeskProfileCreateRequest;
import edu.sst.campusequipmentlending.dto.LendingDeskProfilePageResponse;
import edu.sst.campusequipmentlending.dto.LendingDeskProfilePatchRequest;
import edu.sst.campusequipmentlending.dto.LendingDeskProfileReplaceRequest;
import edu.sst.campusequipmentlending.dto.LendingDeskProfileResponse;
import edu.sst.campusequipmentlending.entity.LendingDeskProfile;
import edu.sst.campusequipmentlending.exception.DuplicateLendingDeskProfileEmailException;
import edu.sst.campusequipmentlending.exception.LendingDeskProfileNotFoundException;
import edu.sst.campusequipmentlending.repository.LendingDeskProfileRepository;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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
        profile.setName(request.name());
        profile.setEmail(email);
        profile.setEquipmentSummary(request.equipmentSummary());
        profile.setSupportedCategories(TagRules.clean(request.supportedCategories()));
        return save(profile);
    }

    @Transactional(readOnly = true)
    public LendingDeskProfilePageResponse findAll(int page, int size) {
        return toPageResponse(profileRepository.findAll(Paging.byId(page, size)), page, size);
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

        profile.setName(request.name());
        profile.setEmail(email);
        profile.setEquipmentSummary(request.equipmentSummary());
        profile.setSupportedCategories(TagRules.clean(request.supportedCategories()));
        return save(profile);
    }

    /** PATCH: a null value here means the field was omitted. An explicit null was already rejected. */
    public LendingDeskProfileResponse patch(Long id, LendingDeskProfilePatchRequest request) {
        LendingDeskProfile profile = getProfile(id);

        if (request.getEmail() != null) {
            String email = normalizeEmail(request.getEmail());
            requireEmailAvailable(email, id);
            profile.setEmail(email);
        }
        if (request.getName() != null) {
            profile.setName(request.getName());
        }
        if (request.getEquipmentSummary() != null) {
            profile.setEquipmentSummary(request.getEquipmentSummary());
        }
        if (request.getSupportedCategories() != null) {
            profile.setSupportedCategories(TagRules.clean(request.getSupportedCategories()));
        }
        return save(profile);
    }

    @Transactional(readOnly = true)
    public LendingDeskProfilePageResponse searchByTag(String tag, int page, int size) {
        Page<LendingDeskProfile> result = profileRepository.findDistinctByTag(
                TagRules.requireSearchTag(tag), Paging.byId(page, size));
        return toPageResponse(result, page, size);
    }

    private LendingDeskProfile getProfile(Long id) {
        return profileRepository.findById(id)
                .orElseThrow(() -> new LendingDeskProfileNotFoundException(id));
    }

    /** A profile may keep its own email, so its own ID is ignored during an update. */
    private void requireEmailAvailable(String email, Long currentId) {
        profileRepository.findByEmailIgnoreCase(email)
                .filter(existing -> !existing.getId().equals(currentId))
                .ifPresent(existing -> {
                    throw new DuplicateLendingDeskProfileEmailException();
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
            if (ex.getCause() instanceof ConstraintViolationException violation
                    && violation.getKind() == ConstraintViolationException.ConstraintKind.UNIQUE) {
                throw new DuplicateLendingDeskProfileEmailException();
            }
            throw ex;
        }
    }

    private static String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    /** Reports the page that was asked for, even when it is after the last one. */
    private static LendingDeskProfilePageResponse toPageResponse(Page<LendingDeskProfile> result, int page, int size) {
        return new LendingDeskProfilePageResponse(
                result.map(LendingDeskProfileService::toResponse).getContent(),
                page,
                size,
                result.getTotalElements(),
                result.getTotalPages(),
                Paging.isFirst(page, result),
                Paging.isLast(page, result));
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
