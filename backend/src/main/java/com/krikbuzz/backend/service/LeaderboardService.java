package com.krikbuzz.backend.service;

import com.krikbuzz.backend.dto.LeaderboardResponse;
import com.krikbuzz.backend.entity.CricketMatch;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class LeaderboardService {

    private final MatchService matchService;
    private final EntityManager entityManager;

    public List<LeaderboardResponse> getLeaderboard(
            String matchId) {

        CricketMatch match = matchService.getMatchById(matchId);

        String query = """
                SELECT new com.krikbuzz.backend.dto.LeaderboardResponse(
                    u.id,
                    u.name,
                    SUM(p.points),
                    SUM(CASE WHEN p.points = 10 THEN 1L ELSE 0L END),
                    COUNT(p),
                    0
                )
                FROM Prediction p
                JOIN p.user u
                JOIN p.innings i
                WHERE i.match.id = :matchId
                AND i.matchCycle = :matchCycle
                AND p.points IS NOT NULL
                GROUP BY u.id, u.name
                ORDER BY SUM(p.points) DESC, u.id ASC
                """;

        List<LeaderboardResponse> leaderboard = entityManager
                .createQuery(query, LeaderboardResponse.class)
                .setParameter("matchId", matchId)
                .setParameter("matchCycle", match.getMatchCycle())
                .getResultList();

        int rank = 0;
        long previousPoints = -1;

        for (int i = 0; i < leaderboard.size(); i++) {

            LeaderboardResponse player = leaderboard.get(i);

            if (player.getTotalPoints() != previousPoints) {
                rank = i + 1;
            }

            player.setRank(rank);

            previousPoints = player.getTotalPoints();
        }

        return leaderboard;
    }
}