package edu.sst.campusequipmentlending.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.Optional;

/**
 * Body of PATCH /api/listings/{id}. Every field may be omitted, but a supplied field must be valid.
 * A null field means "omitted" and an empty Optional means "sent as null", which is rejected.
 * {@link LendingDeskProfilePatchRequest} explains how this works.
 */
public class EquipmentItemPatchRequest {

    private Optional<@NotBlank @Size(min = 2, max = 100) String> assetName;

    private Optional<@NotBlank @Size(min = 5, max = 1000) String> description;

    private Optional<@NotNull @Size(max = 10) List<@NotBlank @Size(max = 40) String>> equipmentCategories;

    private Optional<@NotNull @Positive Long> ownerId;

    public String getAssetName() {
        return assetName == null ? null : assetName.orElse(null);
    }

    public void setAssetName(String assetName) {
        this.assetName = Optional.ofNullable(RequestText.trim(assetName));
    }

    public String getDescription() {
        return description == null ? null : description.orElse(null);
    }

    public void setDescription(String description) {
        this.description = Optional.ofNullable(RequestText.trim(description));
    }

    public List<String> getEquipmentCategories() {
        return equipmentCategories == null ? null : equipmentCategories.orElse(null);
    }

    public void setEquipmentCategories(List<String> equipmentCategories) {
        this.equipmentCategories = Optional.ofNullable(RequestText.trimAll(equipmentCategories));
    }

    public Long getOwnerId() {
        return ownerId == null ? null : ownerId.orElse(null);
    }

    public void setOwnerId(Long ownerId) {
        this.ownerId = Optional.ofNullable(ownerId);
    }
}
