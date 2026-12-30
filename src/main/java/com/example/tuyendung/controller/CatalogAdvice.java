package com.example.tuyendung.controller;

import com.example.tuyendung.service.Catalog;
import java.util.List;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

@ControllerAdvice
public class CatalogAdvice {

    @ModelAttribute("categories")
    public List<String> categories() {
        return Catalog.CATEGORIES;
    }

    @ModelAttribute("skillOptions")
    public List<String> skillOptions() {
        return Catalog.SKILLS;
    }

    @ModelAttribute("regions")
    public List<String> regions() {
        return Catalog.REGIONS;
    }
}
