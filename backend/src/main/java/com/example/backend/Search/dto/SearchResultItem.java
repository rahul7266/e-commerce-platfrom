// FILE: src/main/java/com/example/backend/Search/dto/SearchResultItem.java

package com.example.backend.Search.dto;

import lombok.*;
import java.math.BigDecimal;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SearchResultItem {

    private UUID id;
    private String name;
    private String description;
    private BigDecimal price;
    private Integer stock;
    private String imageUrl;
    private boolean active;

    // Category info
    private Long categoryId;
    private String categoryName;

    // Seller info
    private String sellerName;      // storeName from SellerProfile

    // AI field
    private double similarityScore; // 0.0 – 1.0, higher = more relevant
}