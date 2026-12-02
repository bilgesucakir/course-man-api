package com.kursbul.api.location.dto;

import com.kursbul.api.entity.location.enums.TransitMode;
import com.kursbul.api.entity.location.enums.TransitSource;
import com.kursbul.api.entity.location.enums.WheelchairAccess;
import java.util.List;
import java.util.UUID;

public record TransitStopResponse(UUID id, String stopName, TransitMode mode, List<String> lineRefs, Integer distanceM,
                                  WheelchairAccess wheelchair, TransitSource source, boolean confirmedByProvider) {
}
