package com.civicconnect.service;

import com.civicconnect.dto.meta.EnumOptionResponse;
import com.civicconnect.dto.meta.MetaResponse;
import com.civicconnect.entity.ComplaintCategory;
import com.civicconnect.entity.ComplaintStatus;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MetaService {

    private final DepartmentService departmentService;

    public MetaService(DepartmentService departmentService) {
        this.departmentService = departmentService;
    }

    @Transactional(readOnly = true)
    public MetaResponse getMeta() {
        List<EnumOptionResponse> categories = Arrays.stream(ComplaintCategory.values())
            .map(c -> new EnumOptionResponse(c.name(), c.getLabel()))
            .toList();

        List<EnumOptionResponse> statuses = Arrays.stream(ComplaintStatus.values())
            .map(s -> new EnumOptionResponse(s.name(), s.getLabel()))
            .toList();

        Map<String, List<String>> transitions = new LinkedHashMap<>();
        for (ComplaintStatus status : ComplaintStatus.values()) {
            transitions.put(
                status.name(),
                status.allowedTransitions().stream().map(Enum::name).toList()
            );
        }

        return new MetaResponse(categories, statuses, transitions, departmentService.listDepartments());
    }
}
