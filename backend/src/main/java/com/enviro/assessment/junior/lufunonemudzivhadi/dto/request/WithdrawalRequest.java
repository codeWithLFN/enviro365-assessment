package com.enviro.assessment.junior.lufunonemudzivhadi.dto.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.math.BigDecimal;

@Getter
@Setter
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class WithdrawalRequest {
    @NotNull(message = "productId must be provided")
    @Positive(message = "productId must be positive")
    private Long productId;
    @NotNull(message = "amount must be provided")
    @DecimalMin(value = "0.01", message = "amount must be a positive value")
    @Digits(integer = 17, fraction = 2, message = "amount must have at most two decimal places")
    private BigDecimal amount;
}
