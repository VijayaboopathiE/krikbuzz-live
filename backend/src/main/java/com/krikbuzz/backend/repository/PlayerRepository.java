package com.krikbuzz.backend.repository;

import com.krikbuzz.backend.entity.Player;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PlayerRepository
        extends JpaRepository<Player, Long> {

    List<Player> findByMatch_IdAndTeamNameOrderByBattingOrderAsc(
            String matchId,
            String teamName
    );

    Optional<Player> findByMatch_IdAndTeamNameAndBattingOrder(
            String matchId,
            String teamName,
            int battingOrder
    );

    List<Player> findByMatch_Id(String matchId);

    boolean existsByMatch_Id(String matchId);
}