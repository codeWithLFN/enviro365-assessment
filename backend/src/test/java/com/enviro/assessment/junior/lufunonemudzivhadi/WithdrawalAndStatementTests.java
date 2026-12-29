package com.enviro.assessment.junior.lufunonemudzivhadi;

import com.enviro.assessment.junior.lufunonemudzivhadi.dto.request.WithdrawalRequest;
import com.enviro.assessment.junior.lufunonemudzivhadi.model.Status;
import com.enviro.assessment.junior.lufunonemudzivhadi.model.WithdrawalNotice;
import com.enviro.assessment.junior.lufunonemudzivhadi.repository.InvestmentProductRepository;
import com.enviro.assessment.junior.lufunonemudzivhadi.repository.WithdrawalNoticeRepository;
import com.enviro.assessment.junior.lufunonemudzivhadi.service.PortfolioService;
import com.enviro.assessment.junior.lufunonemudzivhadi.service.StatementService;
import com.enviro.assessment.junior.lufunonemudzivhadi.service.WithdrawalService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.*;

@SpringBootTest
@Transactional
class WithdrawalAndStatementTests {
    @Autowired WithdrawalService withdrawals;
    @Autowired StatementService statements;
    @Autowired PortfolioService portfolios;
    @Autowired InvestmentProductRepository products;
    @Autowired WithdrawalNoticeRepository notices;

    private WithdrawalRequest request(long id, String amount) {
        return WithdrawalRequest.builder().productId(id).amount(new BigDecimal(amount)).build();
    }

    @Test
    void allowsRetirementWithdrawalOn65thBirthday() {
        var product = products.findById(3L).orElseThrow();
        product.getInvestor().setDateOfBirth(LocalDate.now().minusYears(65));
        var response = withdrawals.processWithdrawal(request(3, "1000.00"));
        assertThat(response.getRemainingBalance()).isEqualByComparingTo("119000.00");
        assertThat(response.getStatus()).isEqualTo(Status.PENDING);
        assertThat(notices.findById(response.getWithdrawalId())).isPresent();
    }

    @Test
    void rejectsRetirementWithdrawalOneDayBefore65thBirthday() {
        var product = products.findById(3L).orElseThrow();
        product.getInvestor().setDateOfBirth(LocalDate.now().minusYears(65).plusDays(1));
        assertThatThrownBy(() -> withdrawals.processWithdrawal(request(3, "1.00")))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("65");
        assertThat(product.getBalance()).isEqualByComparingTo("120000.00");
    }

    @Test
    void allowsExactly90PercentOfBalance() {
        var response = withdrawals.processWithdrawal(request(2, "13500.00"));
        assertThat(response.getRemainingBalance()).isEqualByComparingTo("1500.00");
        assertThat(portfolios.getWithdrawalHistory(1L)).extracting("withdrawalId")
                .contains(response.getWithdrawalId());
        assertThat(portfolios.getWithdrawalHistory(2L)).isEmpty();
    }

    @Test
    void rejectsAmountAbove90Percent() {
        assertThatThrownBy(() -> withdrawals.processWithdrawal(request(2, "13500.01")))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("90%");
    }

    @Test
    void rejectsAmountAboveBalance() {
        assertThatThrownBy(() -> withdrawals.processWithdrawal(request(2, "15000.01")))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("available balance");
    }

    @Test
    void rejectsNegativeAmountEvenWhenCalledDirectly() {
        assertThatThrownBy(() -> withdrawals.processWithdrawal(request(2, "-1.00")))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("positive");
    }

    @Test
    void rejectsMissingProduct() {
        assertThatThrownBy(() -> withdrawals.processWithdrawal(request(999, "1.00")))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("Product not found");
    }

    @Test
    void exportsInclusiveDateRangeAndCombinedFilters() {
        var before = seed(2L, "2026-01-01", Status.PENDING);
        var start = seed(2L, "2026-01-02", Status.PENDING);
        var end = seed(2L, "2026-01-03", Status.PENDING);
        var after = seed(2L, "2026-01-04", Status.PENDING);
        var otherStatus = seed(2L, "2026-01-02", Status.APPROVED);
        var otherInvestor = seed(3L, "2026-01-02", Status.PENDING);
        var otherProduct = seed(1L, "2026-01-02", Status.PENDING);
        String csv = new String(statements.exportStatementsToCsv(1L, 2L, "pending", "2026-01-02", "2026-01-03"),
                StandardCharsets.UTF_8);
        var ids = csv.lines().skip(1).map(line -> Long.parseLong(line.split(",", 2)[0])).toList();
        assertThat(ids).containsExactly(start, end)
                .doesNotContain(before, after, otherStatus, otherInvestor, otherProduct);
        assertThat(csv).contains("noticeDate", "2026-01-02", "2026-01-03");
    }

    @Test
    void rejectsInvalidDate() {
        assertThatThrownBy(() -> statements.exportStatementsToCsv(null, null, null, "2026-02-30", null))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("ISO date");
    }

    @Test
    void rejectsReversedDateRange() {
        assertThatThrownBy(() -> statements.exportStatementsToCsv(null, null, null, "2026-02-02", "2026-02-01"))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("fromDate");
    }

    @Test
    void rejectsInvalidStatus() {
        assertThatThrownBy(() -> statements.exportStatementsToCsv(null, null, "unknown", null, null))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("status");
    }

    private Long seed(long productId, String date, Status status) {
        return notices.saveAndFlush(WithdrawalNotice.builder().investmentProduct(products.findById(productId).orElseThrow())
                .amount(new BigDecimal("1.00")).noticeDate(LocalDate.parse(date)).status(status).build()).getId();
    }
}
