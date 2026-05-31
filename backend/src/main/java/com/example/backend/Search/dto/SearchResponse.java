// FILE: src/main/java/com/example/backend/Search/dto/SearchResponse.java

package com.example.backend.Search.dto;

import lombok.*;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SearchResponse {

    private List<SearchResultItem> results;
    private int totalResults;
    private int page;
    private int size;
    private int totalPages;
    private String query;
    private long searchTimeMs;
}