package com.smartcanteen.repository;

import com.smartcanteen.entity.PredictionRun;
import com.smartcanteen.enums.PredictionHorizon;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface PredictionRunRepository extends JpaRepository<PredictionRun, Long> {

    @EntityGraph(attributePaths = {"items", "items.foodItem"})
    List<PredictionRun> findTop10ByOrderByGeneratedAtDesc();

    @EntityGraph(attributePaths = {"items", "items.foodItem"})
    Optional<PredictionRun> findTopByHorizonOrderByGeneratedAtDesc(PredictionHorizon horizon);
}
