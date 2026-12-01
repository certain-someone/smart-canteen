package com.smartcanteen.repository;

import com.smartcanteen.entity.PredictionItem;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface PredictionItemRepository extends JpaRepository<PredictionItem, Long> {
    List<PredictionItem> findByPredictionRunId(Long predictionRunId);
}
