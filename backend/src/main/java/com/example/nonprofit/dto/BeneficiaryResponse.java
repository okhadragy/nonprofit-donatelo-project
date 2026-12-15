package com.example.nonprofit.dto;

import com.example.nonprofit.models.users.Beneficiary;

public class BeneficiaryResponse {

    private Long id;
    private String name;
    private String email;
    private String phone;
    private String username;
    private String city;
    private Long categoryId;
    private String categoryName;
    private String status;

    public BeneficiaryResponse() {
    }

    public static BeneficiaryResponse fromEntity(Beneficiary beneficiary) {
        BeneficiaryResponse dto = new BeneficiaryResponse();
        dto.id = beneficiary.getId();
        dto.name = beneficiary.getName();
        dto.email = beneficiary.getEmail();
        dto.phone = beneficiary.getPhone();
        dto.username = beneficiary.getUsername();
        dto.city = beneficiary.getCity();
        dto.status = beneficiary.getStatus();

        if (beneficiary.getCategory() != null) {
            dto.categoryId = beneficiary.getCategory().getId();
            dto.categoryName = beneficiary.getCategory().getName();
        }

        return dto;
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getEmail() {
        return email;
    }

    public String getPhone() {
        return phone;
    }

    public String getUsername() {
        return username;
    }

    public String getCity() {
        return city;
    }

    public Long getCategoryId() {
        return categoryId;
    }

    public String getCategoryName() {
        return categoryName;
    }

    public String getStatus() {
        return status;
    }
}
