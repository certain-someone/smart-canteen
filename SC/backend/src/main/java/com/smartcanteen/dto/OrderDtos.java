package com.smartcanteen.dto;

import com.smartcanteen.enums.OrderStatus;
import com.smartcanteen.enums.PaymentMethod;
import com.smartcanteen.enums.PaymentStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public final class OrderDtos {

    private OrderDtos() {}

    public record OrderItemRequest(
            @NotNull(message = "Food item id is required")
            Long foodItemId,

            @NotNull(message = "Quantity is required")
            @Min(value = 1, message = "Quantity must be at least 1")
            Integer quantity
    ) {}

    public record CreateOrderRequest(
            @NotEmpty(message = "Order must contain at least one item")
            @Valid
            List<OrderItemRequest> items,

            PaymentMethod paymentMethod,

            @Size(max = 50, message = "UPI Transaction ID cannot exceed 50 characters")
            String upiTransactionId,

            @Size(max = 100, message = "UPI ID cannot exceed 100 characters")
            String upiVpa
    ) {}

    public record UpdateOrderStatusRequest(
            @NotNull(message = "Target order status is required")
            OrderStatus status
    ) {}

    public record OrderItemResponse(
            Long id,
            Long foodItemId,
            String itemNameSnapshot,
            BigDecimal unitPriceSnapshot,
            Integer quantity,
            BigDecimal lineTotal
    ) {}

    public record PaymentResponse(
            Long id,
            BigDecimal amount,
            PaymentMethod method,
            PaymentStatus status,
            String upiTransactionId,
            String upiVpa,
            String receivedByName,
            LocalDateTime receivedAt
    ) {}

    public record OrderResponse(
            Long id,
            String orderNumber,
            Long studentId,
            String studentName,
            String studentEmail,
            OrderStatus status,
            PaymentStatus paymentStatus,
            BigDecimal totalAmount,
            LocalDateTime createdAt,
            LocalDateTime updatedAt,
            LocalDateTime collectedAt,
            List<OrderItemResponse> items,
            PaymentResponse payment
    ) {}
}
