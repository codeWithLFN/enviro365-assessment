package com.enviro.assessment.junior.lufunonemudzivhadi.dto.response;

import com.enviro.assessment.junior.lufunonemudzivhadi.model.Status;
import java.math.BigDecimal;
import java.time.LocalDate;

public record WithdrawalHistoryResponse(Long withdrawalId, Long productId, BigDecimal amount,
                                        Status status, LocalDate noticeDate) {}
