package com.civicconnect.dto.complaint;

import java.util.Map;

public record ComplaintStatsResponse(
    long total,
    Map<String, Long> byStatus,
    Map<String, Long> byCategory,
    Double avgResolutionHours
) {
}
