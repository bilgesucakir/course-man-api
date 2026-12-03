package com.kursbul.api.notification.service;

import com.kursbul.api.common.error.ApiException;
import com.kursbul.api.entity.account.NotificationPreferenceEntity;
import com.kursbul.api.entity.account.NotificationPreferenceId;
import com.kursbul.api.entity.common.enums.NotificationChannel;
import com.kursbul.api.entity.common.enums.NotificationType;
import com.kursbul.api.notification.dto.PreferenceItem;
import com.kursbul.api.notification.dto.PreferencesRequest;
import com.kursbul.api.notification.dto.PreferencesResponse;
import com.kursbul.api.repository.account.AccountRepository;
import com.kursbul.api.repository.account.NotificationPreferenceRepository;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** GET and PUT of the notification switches of one account (doc 20). */
@Service
public class NotificationPreferenceService {

    private final NotificationPreferenceRepository preferences;
    private final AccountRepository accounts;

    public NotificationPreferenceService(NotificationPreferenceRepository preferences, AccountRepository accounts) {
        this.preferences = preferences;
        this.accounts = accounts;
    }

    @Transactional(readOnly = true)
    public PreferencesResponse get(UUID accountId) {
        return all(accountId);
    }

    @Transactional
    public PreferencesResponse put(UUID accountId, PreferencesRequest req) {
        Set<String> seen = new HashSet<>();
        for (PreferenceItem item : req.preferences()) {
            if (!seen.add(item.type() + "/" + item.channel())) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "DUPLICATE_PREFERENCE", "Each type and channel can be listed once.");
            }
        }
        for (PreferenceItem item : req.preferences()) {
            NotificationPreferenceId id = new NotificationPreferenceId(accountId, item.type(), item.channel());
            NotificationPreferenceEntity row = preferences.findById(id).orElseGet(() -> {
                NotificationPreferenceEntity e = new NotificationPreferenceEntity();
                e.setId(id);
                e.setAccount(accounts.getReferenceById(accountId));
                return e;
            });
            row.setEnabled(item.enabled());
            preferences.save(row);
        }
        preferences.flush();
        return all(accountId);
    }

    private PreferencesResponse all(UUID accountId) {
        Map<NotificationType, Map<NotificationChannel, Boolean>> stored = new EnumMap<>(NotificationType.class);
        for (NotificationPreferenceEntity p : preferences.findOfAccount(accountId)) {
            stored.computeIfAbsent(p.getId().getNotificationType(), k -> new EnumMap<>(NotificationChannel.class))
                    .put(p.getId().getChannel(), p.getEnabled());
        }
        List<PreferenceItem> items = new ArrayList<>();
        for (NotificationType type : NotificationType.values()) {
            for (NotificationChannel channel : NotificationChannel.values()) {
                Boolean value = stored.getOrDefault(type, Map.of()).get(channel);
                items.add(new PreferenceItem(type, channel, value != null ? value : NotificationPreferences.defaultOf(type)));
            }
        }
        return new PreferencesResponse(items);
    }
}
