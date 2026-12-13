package com.example.demo.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record ChangeCardPinRequest(
        @NotBlank @Pattern(regexp = "[0-9]{4}") String currentPin,
        @NotBlank @Pattern(regexp = "[0-9]{4}") String newPin
) {
}
