package com.smartcanteen.dto;

import com.smartcanteen.enums.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public final class AdminDtos {

    private AdminDtos() {}

    public record AdminUserResponse(
            Long id,
            String name,
            String email,
            Role role,
            boolean active,
            LocalDateTime createdAt
    ) {}

    public record CreateUserRequest(
            @NotBlank(message = "Name is required")
            @Size(min = 2, max = 100)
            String name,

            @NotBlank(message = "Email is required")
            @Email(message = "Valid email is required")
            String email,

            @NotBlank(message = "Password is required")
            @Size(min = 6, max = 100)
            String password,

            @NotNull(message = "Role is required")
            Role role
    ) {}

    public record UpdateUserRoleRequest(
            @NotNull(message = "Role is required")
            Role role
    ) {}

    public record UpdateUserActiveRequest(
            @NotNull(message = "Active flag is required")
            Boolean active
    ) {}

    public record TopItemSales(
            Long foodItemId,
            String itemName,
            int quantitySold,
            BigDecimal revenue
    ) {}

    public record DailySalesPoint(
            LocalDate date,
            long orderCount,
            BigDecimal revenue
    ) {}

    public record AdminReportResponse(
            LocalDate fromDate,
            LocalDate toDate,
            long totalOrders,
            long collectedOrders,
            long cancelledOrders,
            long activeOrders,
            BigDecimal paidRevenue,
            BigDecimal pendingCounterAmount,
            List<TopItemSales> topItems,
            List<DailySalesPoint> dailySales
    ) {}
}
