package com.smartcanteen.repository;

import com.smartcanteen.entity.FoodItem;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface FoodItemRepository extends JpaRepository<FoodItem, Long> {
    List<FoodItem> findByActiveTrueOrderByCategoryAscNameAsc();
    List<FoodItem> findAllByOrderByActiveDescNameAsc();
    Optional<FoodItem> findByIdAndActiveTrue(Long id);
}
