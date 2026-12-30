package com.example.tuyendung.controller;

import com.example.tuyendung.service.CompanyImageService;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@Controller
public class CompanyImageController {

    private final CompanyImageService imageService;

    public CompanyImageController(CompanyImageService imageService) {
        this.imageService = imageService;
    }

    @GetMapping("/company-images/{id}")
    public ResponseEntity<Resource> image(@PathVariable Long id) {
        Resource resource = imageService.load(id);
        MediaType type = resource.getFilename().endsWith(".png") ? MediaType.IMAGE_PNG : MediaType.IMAGE_JPEG;
        return ResponseEntity.ok().contentType(type).body(resource);
    }
}
