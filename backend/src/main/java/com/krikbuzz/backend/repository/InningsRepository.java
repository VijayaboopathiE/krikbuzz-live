package com.krikbuzz.backend.repository;

import com.krikbuzz.backend.entity.Innings;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface InningsRepository
        extends JpaRepository<Innings, Long> {

    Optional<Innings> findByMatch_IdAndMatchCycleAndInningsNumber(
            String matchId,
            long matchCycle,
            int inningsNumber
    );

    List<Innings> findByMatch_IdAndMatchCycleOrderByInningsNumberAsc(
            String matchId,
            long matchCycle
    );
}