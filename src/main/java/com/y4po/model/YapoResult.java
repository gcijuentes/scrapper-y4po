package com.y4po.model;

import lombok.Data;
import lombok.NoArgsConstructor;
import java.math.BigInteger;
import java.util.List;

@Data
@NoArgsConstructor
public class YapoResult {
    private String title;
    private BigInteger price;
    private String location;
    private String description;
    private List<String> imageUrls;
    private String detailUrl;
    private String date;
    // Nuevos campos extra
    private String brand;
    private String model;
    private Integer year;
    private String fuel;
    private Integer kilometers;
    
    // Constructor principal
    public YapoResult(String title, BigInteger price, String location, String description, List<String> imageUrls, String detailUrl, String date) {
        this.title = title;
        this.price = price;
        this.location = location;
        this.description = description;
        this.imageUrls = imageUrls != null ? imageUrls : List.of();
        this.detailUrl = detailUrl;
        this.date = date;
    }
    
    // Constructor alternativo para compatibilidad con String de imagen
    public YapoResult(String title, BigInteger price, String location, String description, String imageUrl, String detailUrl, String date) {
        this.title = title;
        this.price = price;
        this.location = location;
        this.description = description;
        this.imageUrls = imageUrl != null && !imageUrl.isEmpty() ? List.of(imageUrl) : List.of();
        this.detailUrl = detailUrl;
        this.date = date;
    }
}
