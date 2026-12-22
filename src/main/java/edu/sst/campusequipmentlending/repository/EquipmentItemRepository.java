package edu.sst.campusequipmentlending.repository;

import edu.sst.campusequipmentlending.entity.EquipmentItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface EquipmentItemRepository extends JpaRepository<EquipmentItem, Long> {

    /** Matches a complete tag in any letter case and returns each listing once. */
    @Query("""
            SELECT DISTINCT i FROM EquipmentItem i
            JOIN i.equipmentCategories t
            WHERE LOWER(t) = LOWER(:tag)
            ORDER BY i.id
            """)
    List<EquipmentItem> findDistinctByTag(@Param("tag") String tag);

    /** Derived query over EquipmentItem.owner.id. */
    List<EquipmentItem> findByOwner_Id(Long ownerId);
}
