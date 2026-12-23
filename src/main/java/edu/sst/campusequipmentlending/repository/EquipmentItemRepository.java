package edu.sst.campusequipmentlending.repository;

import edu.sst.campusequipmentlending.entity.EquipmentItem;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface EquipmentItemRepository extends JpaRepository<EquipmentItem, Long> {

    /** Matches a complete tag in any letter case and counts each listing once. */
    @Query(value = """
            SELECT DISTINCT i FROM EquipmentItem i
            JOIN i.equipmentCategories t
            WHERE LOWER(t) = LOWER(:tag)
            """,
            countQuery = """
            SELECT COUNT(DISTINCT i) FROM EquipmentItem i
            JOIN i.equipmentCategories t
            WHERE LOWER(t) = LOWER(:tag)
            """)
    Page<EquipmentItem> findDistinctByTag(@Param("tag") String tag, Pageable pageable);

    /** Derived query over EquipmentItem.owner.id. */
    Page<EquipmentItem> findByOwner_Id(Long ownerId, Pageable pageable);
}
