package com.y4po.controller;

import com.y4po.model.YapoResult;
import com.y4po.service.YapoScrapperService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.util.List;

@RestController
@RequestMapping("/api/yapo/autos-usados")
@CrossOrigin(origins = "*")
public class YapoScrapperController {

    @Autowired
    private YapoScrapperService yapoScrapperService;

    @GetMapping("/scrape")
    public ResponseEntity<List<YapoResult>> scrapeAutosUsadosFirst2Pages() {
        try {
            List<YapoResult> results = yapoScrapperService.scrapeAutosUsadosFirst2Pages();
            return ResponseEntity.ok(results);
        } catch (IOException e) {
            return ResponseEntity.internalServerError().build();
        }
    }

    @GetMapping("/search/brand")
    public ResponseEntity<List<YapoResult>> searchByBrand(@RequestParam(name = "brand") String brand) {
        try {
            List<YapoResult> results = yapoScrapperService.scrapeAutosUsadosByBrand(brand);
            return ResponseEntity.ok(results);
        } catch (IOException e) {
            return ResponseEntity.internalServerError().build();
        }
    }

    @GetMapping("/search/price-range")
    public ResponseEntity<List<YapoResult>> searchByPriceRange(
            @RequestParam(name = "minPrice") int minPrice, 
            @RequestParam(name = "maxPrice") int maxPrice) {
        try {
            List<YapoResult> results = yapoScrapperService.scrapeAutosUsadosByPriceRange(minPrice, maxPrice);
            return ResponseEntity.ok(results);
        } catch (IOException e) {
            return ResponseEntity.internalServerError().build();
        }
    }

    @GetMapping("/search/brand-price")
    public ResponseEntity<List<YapoResult>> searchByBrandAndPriceRange(
            @RequestParam(name = "brand") String brand,
            @RequestParam(name = "minPrice") int minPrice, 
            @RequestParam(name = "maxPrice") int maxPrice) {
        try {
            List<YapoResult> results = yapoScrapperService.scrapeAutosUsadosByBrandAndPriceRange(brand, minPrice, maxPrice);
            return ResponseEntity.ok(results);
        } catch (IOException e) {
            return ResponseEntity.internalServerError().build();
        }
    }

    @GetMapping("/health")
    public ResponseEntity<String> health() {
        return ResponseEntity.ok("Yapo Autos Usados Scrapper Service is running!");
    }
}
