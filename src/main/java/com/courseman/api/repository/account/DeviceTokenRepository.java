package com.courseman.api.repository.account;

import com.courseman.api.entity.account.DeviceTokenEntity;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/** Spring Data repository for {@link DeviceTokenEntity}. */
public interface DeviceTokenRepository extends JpaRepository<DeviceTokenEntity, UUID> {}
