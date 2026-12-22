package edu.sst.campusequipmentlending.service;

import edu.sst.campusequipmentlending.dto.EquipmentItemCreateRequest;
import edu.sst.campusequipmentlending.dto.EquipmentItemPatchRequest;
import edu.sst.campusequipmentlending.dto.EquipmentItemReplaceRequest;
import edu.sst.campusequipmentlending.dto.EquipmentItemResponse;
import edu.sst.campusequipmentlending.entity.EquipmentItem;
import edu.sst.campusequipmentlending.entity.LendingDeskProfile;
import edu.sst.campusequipmentlending.repository.EquipmentItemRepository;
import edu.sst.campusequipmentlending.repository.LendingDeskProfileRepository;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@Transactional
public class EquipmentItemService {

    private final EquipmentItemRepository itemRepository;
    private final LendingDeskProfileRepository profileRepository;

    public EquipmentItemService(EquipmentItemRepository itemRepository,
                                LendingDeskProfileRepository profileRepository) {
        this.itemRepository = itemRepository;
        this.profileRepository = profileRepository;
    }

    public EquipmentItemResponse create(EquipmentItemCreateRequest request) {
        EquipmentItem item = new EquipmentItem();
        item.setOwner(getOwner(request.ownerId()));
        item.setAssetName(request.assetName().trim());
        item.setDescription(request.description().trim());
        item.setEquipmentCategories(TagRules.clean(request.equipmentCategories()));
        return toResponse(itemRepository.save(item));
    }

    @Transactional(readOnly = true)
    public List<EquipmentItemResponse> findAll() {
        return toResponses(itemRepository.findAll(Sort.by("id")));
    }

    @Transactional(readOnly = true)
    public EquipmentItemResponse findById(Long id) {
        return toResponse(getItem(id));
    }

    /** PUT: every editable field is overwritten, including the owning desk. The ID never changes. */
    public EquipmentItemResponse replace(Long id, EquipmentItemReplaceRequest request) {
        EquipmentItem item = getItem(id);
        item.setOwner(getOwner(request.ownerId()));
        item.setAssetName(request.assetName().trim());
        item.setDescription(request.description().trim());
        item.setEquipmentCategories(TagRules.clean(request.equipmentCategories()));
        return toResponse(itemRepository.save(item));
    }

    /** PATCH: a null field, whether omitted or sent as null, leaves the stored value unchanged. */
    public EquipmentItemResponse patch(Long id, EquipmentItemPatchRequest request) {
        EquipmentItem item = getItem(id);

        if (request.ownerId() != null) {
            item.setOwner(getOwner(request.ownerId()));
        }
        if (request.assetName() != null) {
            item.setAssetName(request.assetName().trim());
        }
        if (request.description() != null) {
            item.setDescription(request.description().trim());
        }
        if (request.equipmentCategories() != null) {
            item.setEquipmentCategories(TagRules.clean(request.equipmentCategories()));
        }
        return toResponse(itemRepository.save(item));
    }

    @Transactional(readOnly = true)
    public List<EquipmentItemResponse> searchByTag(String tag) {
        return toResponses(itemRepository.findDistinctByTag(TagRules.requireSearchTag(tag)));
    }

    /** An unknown owner is a 404. An existing owner without listings is an empty list. */
    @Transactional(readOnly = true)
    public List<EquipmentItemResponse> findByOwnerId(Long ownerId) {
        getOwner(ownerId);
        return toResponses(itemRepository.findByOwner_Id(ownerId));
    }

    private EquipmentItem getItem(Long id) {
        return itemRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Listing " + id + " was not found"));
    }

    private LendingDeskProfile getOwner(Long ownerId) {
        return profileRepository.findById(ownerId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Owner profile " + ownerId + " was not found"));
    }

    private static List<EquipmentItemResponse> toResponses(List<EquipmentItem> items) {
        return items.stream().map(EquipmentItemService::toResponse).toList();
    }

    private static EquipmentItemResponse toResponse(EquipmentItem item) {
        return new EquipmentItemResponse(
                item.getId(),
                item.getAssetName(),
                item.getDescription(),
                TagRules.sorted(item.getEquipmentCategories()),
                item.getOwner().getId());
    }
}
