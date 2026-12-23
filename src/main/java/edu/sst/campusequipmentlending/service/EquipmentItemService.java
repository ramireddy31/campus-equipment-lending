package edu.sst.campusequipmentlending.service;

import edu.sst.campusequipmentlending.dto.EquipmentItemCreateRequest;
import edu.sst.campusequipmentlending.dto.EquipmentItemPageResponse;
import edu.sst.campusequipmentlending.dto.EquipmentItemPatchRequest;
import edu.sst.campusequipmentlending.dto.EquipmentItemReplaceRequest;
import edu.sst.campusequipmentlending.dto.EquipmentItemResponse;
import edu.sst.campusequipmentlending.entity.EquipmentItem;
import edu.sst.campusequipmentlending.entity.LendingDeskProfile;
import edu.sst.campusequipmentlending.exception.EquipmentItemNotFoundException;
import edu.sst.campusequipmentlending.exception.LendingDeskProfileNotFoundException;
import edu.sst.campusequipmentlending.repository.EquipmentItemRepository;
import edu.sst.campusequipmentlending.repository.LendingDeskProfileRepository;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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
        item.setAssetName(request.assetName());
        item.setDescription(request.description());
        item.setEquipmentCategories(TagRules.clean(request.equipmentCategories()));
        return toResponse(itemRepository.save(item));
    }

    @Transactional(readOnly = true)
    public EquipmentItemPageResponse findAll(int page, int size) {
        return toPageResponse(itemRepository.findAll(Paging.byId(page, size)), page, size);
    }

    @Transactional(readOnly = true)
    public EquipmentItemResponse findById(Long id) {
        return toResponse(getItem(id));
    }

    /** PUT: every editable field is overwritten, including the owning desk. The ID never changes. */
    public EquipmentItemResponse replace(Long id, EquipmentItemReplaceRequest request) {
        EquipmentItem item = getItem(id);
        item.setOwner(getOwner(request.ownerId()));
        item.setAssetName(request.assetName());
        item.setDescription(request.description());
        item.setEquipmentCategories(TagRules.clean(request.equipmentCategories()));
        return toResponse(itemRepository.save(item));
    }

    /** PATCH: a null value here means the field was omitted. An explicit null was already rejected. */
    public EquipmentItemResponse patch(Long id, EquipmentItemPatchRequest request) {
        EquipmentItem item = getItem(id);

        if (request.getOwnerId() != null) {
            item.setOwner(getOwner(request.getOwnerId()));
        }
        if (request.getAssetName() != null) {
            item.setAssetName(request.getAssetName());
        }
        if (request.getDescription() != null) {
            item.setDescription(request.getDescription());
        }
        if (request.getEquipmentCategories() != null) {
            item.setEquipmentCategories(TagRules.clean(request.getEquipmentCategories()));
        }
        return toResponse(itemRepository.save(item));
    }

    @Transactional(readOnly = true)
    public EquipmentItemPageResponse searchByTag(String tag, int page, int size) {
        Page<EquipmentItem> result = itemRepository.findDistinctByTag(
                TagRules.requireSearchTag(tag), Paging.byId(page, size));
        return toPageResponse(result, page, size);
    }

    /** An unknown owner is a 404. An existing owner without listings is an empty page. */
    @Transactional(readOnly = true)
    public EquipmentItemPageResponse findByOwnerId(Long ownerId, int page, int size) {
        getOwner(ownerId);
        return toPageResponse(itemRepository.findByOwner_Id(ownerId, Paging.byId(page, size)), page, size);
    }

    private EquipmentItem getItem(Long id) {
        return itemRepository.findById(id)
                .orElseThrow(() -> new EquipmentItemNotFoundException(id));
    }

    private LendingDeskProfile getOwner(Long ownerId) {
        return profileRepository.findById(ownerId)
                .orElseThrow(() -> new LendingDeskProfileNotFoundException(ownerId));
    }

    /** Reports the page that was asked for, even when it is after the last one. */
    private static EquipmentItemPageResponse toPageResponse(Page<EquipmentItem> result, int page, int size) {
        return new EquipmentItemPageResponse(
                result.map(EquipmentItemService::toResponse).getContent(),
                page,
                size,
                result.getTotalElements(),
                result.getTotalPages(),
                Paging.isFirst(page, result),
                Paging.isLast(page, result));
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
