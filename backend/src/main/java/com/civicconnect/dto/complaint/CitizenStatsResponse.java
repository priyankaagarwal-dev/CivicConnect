package com.civicconnect.dto.complaint;

import java.util.Map;

public record CitizenStatsResponse(
    long total,
    long pending,
    long resolved,
    long rejected,
    Map<String, Long> byStatus
) {
}
