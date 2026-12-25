package com.civicconnect.dto.meta;

import com.civicconnect.dto.department.DepartmentResponse;
import java.util.List;
import java.util.Map;

public record MetaResponse(
    List<EnumOptionResponse> categories,
    List<EnumOptionResponse> statuses,
    Map<String, List<String>> transitions,
    List<DepartmentResponse> departments
) {
}
