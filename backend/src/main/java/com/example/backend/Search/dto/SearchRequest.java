// FILE: src/main/java/com/example/backend/Search/dto/SearchRequest.java

package com.example.backend.Search.dto;

import jakarta.validation.constraints.*;
import lombok.*;

import java.math.BigDecimal;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SearchRequest {

    @NotBlank(message = "Query cannot be empty")
    @Size(min = 2, max = 500)
    private String query;

    private UUID categoryId;           // optional filter

    private BigDecimal minPrice;       // optional price range
    private BigDecimal maxPrice;

    private Boolean inStockOnly = true;

    @DecimalMin("0.0") @DecimalMax("5.0")
    private BigDecimal minRating;

    @Min(0)
    private Integer page = 0;

    @Min(1) @Max(50)
    private Integer size = 10;

    private SortOption sortBy = SortOption.RELEVANCE;

    public enum SortOption {
        RELEVANCE, PRICE_ASC, PRICE_DESC, RATING
    }
}