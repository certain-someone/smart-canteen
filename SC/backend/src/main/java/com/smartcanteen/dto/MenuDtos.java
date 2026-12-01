package com.smartcanteen.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public final class MenuDtos {

    private MenuDtos() {}

    public record FoodItemRequest(
            @NotBlank(message = "Item name is required")
            @Size(min = 2, max = 120, message = "Name must be between 2 and 120 characters")
            String name,

            @Size(max = 500, message = "Description cannot exceed 500 characters")
            String description,

            @Size(max = 60, message = "Category cannot exceed 60 characters")
            String category,

            @NotNull(message = "Price is required")
            @DecimalMin(value = "1.00", message = "Price must be at least 1.00")
            @Digits(integer = 8, fraction = 2, message = "Invalid price format")
            BigDecimal price,

            Boolean available,
            Boolean compulsoryPayment
    ) {}

    public record AvailabilityRequest(
            @NotNull(message = "Availability flag is required")
            Boolean available
    ) {}

    public record CompulsoryPaymentRequest(
            @NotNull(message = "Compulsory payment flag is required")
            Boolean compulsoryPayment
    ) {}

    public record FoodItemResponse(
            Long id,
            String name,
            String description,
            String category,
            BigDecimal price,
            boolean available,
            boolean compulsoryPayment,
            boolean active,
            LocalDateTime updatedAt
    ) {}
}
