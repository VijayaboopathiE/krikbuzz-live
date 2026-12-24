package com.krikbuzz.backend.repository;

import com.krikbuzz.backend.entity.Ball;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface BallRepository
        extends JpaRepository<Ball, Long> {

    List<Ball> findByMatch_IdAndSeqGreaterThanOrderBySeqAsc(
            String matchId,
            long seq
    );

    List<Ball> findByInnings_IdOrderBySeqAsc(
            Long inningsId
    );

    List<Ball> findByInnings_IdAndOverNumberOrderBySeqAsc(
            Long inningsId,
            int overNumber
    );

    Optional<Ball> findTopByMatch_IdOrderBySeqDesc(
            String matchId
    );

    List<Ball> findTop10ByMatch_IdOrderBySeqDesc(
            String matchId
    );

    boolean existsByInnings_IdAndOverNumber(
            Long inningsId,
            int overNumber
    );

    List<Ball> findByInnings_IdAndBatter_Id(
            Long inningsId,
            Long batterId
    );

    List<Ball> findByInnings_IdAndBowler_Id(
            Long inningsId,
            Long bowlerId
    );
}