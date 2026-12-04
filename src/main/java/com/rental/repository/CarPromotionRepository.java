package com.rental.repository;

import com.rental.domain.CarPromotion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CarPromotionRepository extends JpaRepository<CarPromotion, Long> {

    List<CarPromotion> findByCar_IdInAndActiveTrue(List<Long> carIds);
}
