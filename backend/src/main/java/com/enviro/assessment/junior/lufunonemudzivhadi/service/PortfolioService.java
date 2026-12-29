package com.enviro.assessment.junior.lufunonemudzivhadi.service;

import com.enviro.assessment.junior.lufunonemudzivhadi.dto.response.InvestmentProductResponse;
import com.enviro.assessment.junior.lufunonemudzivhadi.dto.response.PortfolioResponse;
import com.enviro.assessment.junior.lufunonemudzivhadi.model.Investor;
import com.enviro.assessment.junior.lufunonemudzivhadi.dto.response.WithdrawalHistoryResponse;
import com.enviro.assessment.junior.lufunonemudzivhadi.repository.WithdrawalNoticeRepository;
import com.enviro.assessment.junior.lufunonemudzivhadi.repository.InvestorRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import org.springframework.transaction.annotation.Transactional;


@Service
@RequiredArgsConstructor
public class PortfolioService {
    private final InvestorRepository investorRepository;
    private final WithdrawalNoticeRepository withdrawalNoticeRepository;

    @Transactional(readOnly = true)
    public List<WithdrawalHistoryResponse> getWithdrawalHistory(Long investorId) {
        if (!investorRepository.existsById(investorId)) {
            throw new IllegalArgumentException("Investor not found");
        }
        return withdrawalNoticeRepository.findByInvestmentProduct_Investor_IdOrderByNoticeDateDescIdDesc(investorId)
                .stream()
                .map(n -> new WithdrawalHistoryResponse(n.getId(), n.getInvestmentProduct().getId(),
                        n.getAmount(), n.getStatus(), n.getNoticeDate()))
                .toList();
    }

    @Transactional(readOnly = true)
    public PortfolioResponse getPortfolioByInvestorId(Long investorId){

        // find the investor by id
        Investor investor = investorRepository.findById(investorId).
                orElseThrow(() -> new IllegalArgumentException("Investor not found"));

        // map the investor's investment products to the response
        List<InvestmentProductResponse> investmentProducts = investor.getInvestmentProducts()
                .stream()
                .map(product -> InvestmentProductResponse.builder()
                        .productId(product.getId())
                        .productName(product.getProductName())
                        .productType(product.getProductType())
                        .balance(product.getBalance())
                        .build())
                .toList();

        // build and return the portfolio response
        return PortfolioResponse.builder()
                .investorId(investor.getId())
                .firstName(investor.getFirstname())
                .lastName(investor.getLastname())
                .email(investor.getEmail())
                .dateOfBirth(investor.getDateOfBirth())
                .investmentProducts(investmentProducts)
                .build();
    }
}
