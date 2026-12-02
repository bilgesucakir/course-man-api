package com.courseman.api.repository.reference;

import com.courseman.api.entity.reference.NeighborhoodEntity;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

/** Spring Data repository for {@link NeighborhoodEntity}. */
public interface NeighborhoodRepository extends JpaRepository<NeighborhoodEntity, Integer> {

    List<NeighborhoodEntity> findByDistrict_Id(Integer districtId);
}
