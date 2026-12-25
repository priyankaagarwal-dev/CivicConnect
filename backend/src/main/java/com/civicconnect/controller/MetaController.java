package com.civicconnect.controller;

import com.civicconnect.dto.meta.MetaResponse;
import com.civicconnect.service.MetaService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/meta")
public class MetaController {

    private final MetaService metaService;

    public MetaController(MetaService metaService) {
        this.metaService = metaService;
    }

    @GetMapping
    public ResponseEntity<MetaResponse> getMeta() {
        return ResponseEntity.ok(metaService.getMeta());
    }
}
