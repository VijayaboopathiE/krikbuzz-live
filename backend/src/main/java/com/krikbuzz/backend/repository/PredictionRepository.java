package com.krikbuzz.backend.repository;

import com.krikbuzz.backend.entity.Prediction;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PredictionRepository
        extends JpaRepository<Prediction, Long> {

    boolean existsByUser_IdAndInnings_IdAndOverNumber(
            Long userId,
            Long inningsId,
            int overNumber
    );

    List<Prediction> findByInnings_IdAndOverNumber(
            Long inningsId,
            int overNumber
    );

    List<Prediction> findByInnings_IdAndOverNumberAndPointsIsNull(
            Long inningsId,
            int overNumber
    );

    Optional<Prediction> findByUser_IdAndInnings_IdAndOverNumber(
            Long userId,
            Long inningsId,
            int overNumber
    );

    List<Prediction> findByInnings_Match_IdAndInnings_MatchCycle(
            String matchId,
            long matchCycle
    );
}