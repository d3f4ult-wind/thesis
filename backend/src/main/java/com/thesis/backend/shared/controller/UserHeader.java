package com.thesis.backend.shared.controller;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data 
@Builder 
@NoArgsConstructor 
@AllArgsConstructor 
public class UserHeader {
    @Builder.Default
    private String id = "";

    @Builder.Default
    private String phone = "";

    @Builder.Default
    private Boolean isAdmin = false;

    @Builder.Default
    private Boolean isActive = false;
}
