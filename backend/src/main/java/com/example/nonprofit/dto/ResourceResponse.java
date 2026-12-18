package com.example.nonprofit.dto;

import com.example.nonprofit.models.resources.Resource;

public class ResourceResponse {

    private Long id;
    private String name;
    private String description;
    private Long categoryId;
    private String categoryName;
    private int quantityInStock;

    public ResourceResponse() {
    }

    public static ResourceResponse fromEntity(Resource resource) {
        ResourceResponse dto = new ResourceResponse();
        dto.id = resource.getId();
        dto.name = resource.getName();
        dto.description = resource.getDescription();
        dto.quantityInStock = resource.getQuantityInStock();

        if (resource.getCategory() != null) {
            dto.categoryId = resource.getCategory().getId();
            dto.categoryName = resource.getCategory().getName();
        }

        return dto;
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public Long getCategoryId() {
        return categoryId;
    }

    public String getCategoryName() {
        return categoryName;
    }

    public int getQuantityInStock() { return quantityInStock; }
}
