package com.enviro.assessment.junior.lufunonemudzivhadi.repository;

import com.enviro.assessment.junior.lufunonemudzivhadi.model.WithdrawalNotice;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface WithdrawalNoticeRepository extends JpaRepository<WithdrawalNotice, Long>,
        JpaSpecificationExecutor<WithdrawalNotice> {
    List<WithdrawalNotice> findByInvestmentProduct_Investor_IdOrderByNoticeDateDescIdDesc(Long investorId);
}
