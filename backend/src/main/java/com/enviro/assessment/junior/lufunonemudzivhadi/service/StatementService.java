package com.enviro.assessment.junior.lufunonemudzivhadi.service;

import com.enviro.assessment.junior.lufunonemudzivhadi.model.Status;
import com.enviro.assessment.junior.lufunonemudzivhadi.model.WithdrawalNotice;
import com.enviro.assessment.junior.lufunonemudzivhadi.repository.WithdrawalNoticeRepository;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class StatementService {
    private final WithdrawalNoticeRepository withdrawalNoticeRepository;

    public byte[] exportStatementsToCsv(Long investorId, Long productId, String status, String fromDate, String toDate) {
        LocalDate from = parseDate(fromDate, "fromDate");
        LocalDate to = parseDate(toDate, "toDate");
        if (from != null && to != null && from.isAfter(to)) {
            throw new IllegalArgumentException("fromDate must not be after toDate");
        }
        Status parsedStatus = parseStatus(status);
        Specification<WithdrawalNotice> filters = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (investorId != null) predicates.add(cb.equal(root.get("investmentProduct").get("investor").get("id"), investorId));
            if (productId != null) predicates.add(cb.equal(root.get("investmentProduct").get("id"), productId));
            if (parsedStatus != null) predicates.add(cb.equal(root.get("status"), parsedStatus));
            if (from != null) predicates.add(cb.greaterThanOrEqualTo(root.<LocalDate>get("noticeDate"), from));
            if (to != null) predicates.add(cb.lessThanOrEqualTo(root.<LocalDate>get("noticeDate"), to));
            return cb.and(predicates.toArray(Predicate[]::new));
        };
        List<WithdrawalNotice> notices = withdrawalNoticeRepository.findAll(filters,
                Sort.by(Sort.Order.asc("noticeDate"), Sort.Order.asc("id")));

        StringBuilder csv = new StringBuilder("withdrawalId,investorId,investorName,productId,productName,amount,status,noticeDate\n");
        for (WithdrawalNotice notice : notices) {
            var product = notice.getInvestmentProduct();
            var investor = product.getInvestor();
            csv.append(notice.getId()).append(',')
                    .append(investor.getId()).append(',')
                    .append(escapeCsv(investor.getFirstname() + " " + investor.getLastname())).append(',')
                    .append(product.getId()).append(',')
                    .append(escapeCsv(product.getProductName())).append(',')
                    .append(notice.getAmount().toPlainString()).append(',')
                    .append(notice.getStatus()).append(',')
                    .append(notice.getNoticeDate()).append('\n');
        }
        return csv.toString().getBytes(StandardCharsets.UTF_8);
    }

    private static LocalDate parseDate(String value, String name) {
        if (value == null) return null;
        try {
            return LocalDate.parse(value);
        } catch (DateTimeParseException ex) {
            throw new IllegalArgumentException(name + " must be a valid ISO date (YYYY-MM-DD)");
        }
    }

    private static Status parseStatus(String value) {
        if (value == null) return null;
        try {
            return Status.valueOf(value.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("status must be PENDING, APPROVED or REJECTED");
        }
    }

    private static String escapeCsv(String value) {
        if (value == null) return "";
        // Prevent spreadsheet formula injection when names are opened in a spreadsheet.
        String trimmed = value.stripLeading();
        if ((!trimmed.isEmpty() && "=+-@".indexOf(trimmed.charAt(0)) >= 0)
                || value.startsWith("\t") || value.startsWith("\r") || value.startsWith("\n")) {
            value = "'" + value;
        }
        if (value.contains(",") || value.contains("\"") || value.contains("\n") || value.contains("\r")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }
}
