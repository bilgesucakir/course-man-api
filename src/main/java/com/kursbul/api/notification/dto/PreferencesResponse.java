package com.kursbul.api.notification.dto;

import java.util.List;

/** Every type on every channel with its current value (the default where nothing was stored). */
public record PreferencesResponse(List<PreferenceItem> preferences) {
}
