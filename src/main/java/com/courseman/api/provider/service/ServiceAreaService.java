package com.courseman.api.provider.service;

import com.courseman.api.activitylog.service.ActivityActions;
import com.courseman.api.activitylog.service.ActivityLogService;
import com.courseman.api.common.error.ApiException;
import com.courseman.api.entity.provider.ProviderEntity;
import com.courseman.api.entity.provider.ProviderServiceAreaEntity;
import com.courseman.api.entity.provider.ProviderServiceAreaId;
import com.courseman.api.entity.reference.DistrictEntity;
import com.courseman.api.provider.dto.ServiceAreaResponse;
import com.courseman.api.repository.provider.ProviderServiceAreaRepository;
import com.courseman.api.repository.reference.DistrictRepository;
import com.courseman.api.security.Caller;
import jakarta.persistence.EntityManager;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** The districts a provider serves (doc 02; required for an individual without a venue). Replace semantics. */
@Service
public class ServiceAreaService {

    private final ProviderServiceAreaRepository areas;
    private final DistrictRepository districts;
    private final ProviderAccess access;
    private final ActivityLogService activity;
    private final EntityManager em;

    public ServiceAreaService(ProviderServiceAreaRepository areas, DistrictRepository districts, ProviderAccess access,
                              ActivityLogService activity, EntityManager em) {
        this.areas = areas;
        this.districts = districts;
        this.access = access;
        this.activity = activity;
        this.em = em;
    }

    @Transactional(readOnly = true)
    public List<ServiceAreaResponse> get(UUID providerId) {
        access.load(providerId);
        return list(providerId);
    }

    /** Sets the complete list. Duplicates are ignored; an unknown district gives 400 UNKNOWN_DISTRICT and changes nothing. */
    @Transactional
    public List<ServiceAreaResponse> replace(UUID providerId, List<Integer> districtIds) {
        access.requireOwnerOrAdmin(providerId);
        ProviderEntity provider = access.load(providerId);
        Set<Integer> wanted = new LinkedHashSet<>(districtIds);
        List<DistrictEntity> found = districts.findAllById(wanted);
        if (found.size() != wanted.size()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "UNKNOWN_DISTRICT", "One or more districts do not exist.");
        }
        Set<Integer> have = new HashSet<>();
        boolean changed = false;
        for (ProviderServiceAreaEntity existing : areas.findByProviderId(providerId)) {
            int districtId = existing.getId().getDistrictId();
            if (wanted.contains(districtId)) {
                have.add(districtId);
            } else {
                areas.delete(existing);
                changed = true;
            }
        }
        for (DistrictEntity d : found) {
            if (!have.contains(d.getId())) {
                ProviderServiceAreaEntity a = new ProviderServiceAreaEntity();
                a.setId(new ProviderServiceAreaId(providerId, d.getId()));
                a.setProvider(provider);
                a.setDistrict(d);
                em.persist(a);
                changed = true;
            }
        }
        em.flush();
        if (changed) {
            activity.record(Caller.accountId(), access.actorRole(providerId), providerId, null, ActivityActions.PROVIDER_UPDATED,
                    ActivityActions.TARGET_PROVIDER, providerId, Map.of("fields", List.of("serviceAreas")));
        }
        return list(providerId);
    }

    private List<ServiceAreaResponse> list(UUID providerId) {
        List<ServiceAreaResponse> out = new ArrayList<>();
        for (ProviderServiceAreaEntity a : areas.findByProviderId(providerId)) {
            DistrictEntity d = a.getDistrict();
            out.add(new ServiceAreaResponse(d.getId(), d.getName(), d.getCity().getId(), d.getCity().getName()));
        }
        return out;
    }
}
