package com.enviro.assessment.junior.lufunonemudzivhadi.repository;

import com.enviro.assessment.junior.lufunonemudzivhadi.model.InvestmentProduct;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import org.springframework.stereotype.Repository;

@Repository
public interface InvestmentProductRepository extends JpaRepository<InvestmentProduct, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from InvestmentProduct p where p.id = :id")
    Optional<InvestmentProduct> findByIdForUpdate(@Param("id") Long id);
}
