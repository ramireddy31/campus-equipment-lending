package edu.sst.campusequipmentlending.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.Optional;

/**
 * Body of PATCH /api/profiles/{id}. Every field may be omitted, but a supplied field must be valid.
 *
 * <p>JSON calls a setter only for a field that is in the body. So a null field here means "omitted"
 * and is not validated, while an empty Optional means "sent as null" and is rejected.
 * After validation, a getter returns null only for an omitted field.
 */
public class LendingDeskProfilePatchRequest {

    private Optional<@NotBlank @Size(min = 2, max = 100) String> name;

    private Optional<@NotBlank @Email @Size(max = 254) String> email;

    private Optional<@NotBlank @Size(min = 5, max = 1000) String> equipmentSummary;

    private Optional<@NotNull @Size(max = 10) List<@NotBlank @Size(max = 40) String>> supportedCategories;

    public String getName() {
        return name == null ? null : name.orElse(null);
    }

    public void setName(String name) {
        this.name = Optional.ofNullable(RequestText.trim(name));
    }

    public String getEmail() {
        return email == null ? null : email.orElse(null);
    }

    public void setEmail(String email) {
        this.email = Optional.ofNullable(RequestText.trim(email));
    }

    public String getEquipmentSummary() {
        return equipmentSummary == null ? null : equipmentSummary.orElse(null);
    }

    public void setEquipmentSummary(String equipmentSummary) {
        this.equipmentSummary = Optional.ofNullable(RequestText.trim(equipmentSummary));
    }

    public List<String> getSupportedCategories() {
        return supportedCategories == null ? null : supportedCategories.orElse(null);
    }

    public void setSupportedCategories(List<String> supportedCategories) {
        this.supportedCategories = Optional.ofNullable(RequestText.trimAll(supportedCategories));
    }
}
