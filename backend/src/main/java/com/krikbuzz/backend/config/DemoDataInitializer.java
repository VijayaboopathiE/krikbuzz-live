package com.krikbuzz.backend.config;

import com.krikbuzz.backend.entity.CricketMatch;
import com.krikbuzz.backend.entity.Innings;
import com.krikbuzz.backend.entity.Player;
import com.krikbuzz.backend.repository.CricketMatchRepository;
import com.krikbuzz.backend.repository.InningsRepository;
import com.krikbuzz.backend.repository.PlayerRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class DemoDataInitializer implements ApplicationRunner {

    private final CricketMatchRepository matchRepository;
    private final PlayerRepository playerRepository;
    private final InningsRepository inningsRepository;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {

        if (matchRepository.existsById("demo")) {
            return;
        }

        CricketMatch match = new CricketMatch();

        match.setId("demo");
        match.setTeamA("India");
        match.setTeamB("Australia");
        match.setMatchType("T20");
        match.setVenue("M. A. Chidambaram Stadium, Chennai");
        match.setTotalOvers(20);
        match.setCurrentInnings(1);
        match.setStatus("LIVE");
        match.setLastSequence(0L);
        match.setMatchCycle(1L);

        CricketMatch savedMatch = matchRepository.save(match);

        createIndianPlayers(savedMatch);

        createAustralianPlayers(savedMatch);

        createFirstInnings(savedMatch);
    }

    private void createIndianPlayers(CricketMatch match) {

        createPlayer(match, "India",
                "Rohit Sharma", "BATTER", 1, true, false);

        createPlayer(match, "India",
                "Shubman Gill", "BATTER", 2, false, false);

        createPlayer(match, "India",
                "Virat Kohli", "BATTER", 3, false, false);

        createPlayer(match, "India",
                "Suryakumar Yadav", "BATTER", 4, false, false);

        createPlayer(match, "India",
                "Rishabh Pant", "WICKET_KEEPER", 5, false, true);

        createPlayer(match, "India",
                "Hardik Pandya", "ALL_ROUNDER", 6, false, false);

        createPlayer(match, "India",
                "Ravindra Jadeja", "ALL_ROUNDER", 7, false, false);

        createPlayer(match, "India",
                "Axar Patel", "ALL_ROUNDER", 8, false, false);

        createPlayer(match, "India",
                "Kuldeep Yadav", "BOWLER", 9, false, false);

        createPlayer(match, "India",
                "Jasprit Bumrah", "BOWLER", 10, false, false);

        createPlayer(match, "India",
                "Mohammed Siraj", "BOWLER", 11, false, false);
    }

    private void createAustralianPlayers(CricketMatch match) {

        createPlayer(match, "Australia",
                "Travis Head", "BATTER", 1, false, false);

        createPlayer(match, "Australia",
                "David Warner", "BATTER", 2, false, false);

        createPlayer(match, "Australia",
                "Mitchell Marsh", "ALL_ROUNDER", 3, false, false);

        createPlayer(match, "Australia",
                "Steve Smith", "BATTER", 4, false, false);

        createPlayer(match, "Australia",
                "Glenn Maxwell", "ALL_ROUNDER", 5, false, false);

        createPlayer(match, "Australia",
                "Marcus Stoinis", "ALL_ROUNDER", 6, false, false);

        createPlayer(match, "Australia",
                "Josh Inglis", "WICKET_KEEPER", 7, false, true);

        createPlayer(match, "Australia",
                "Pat Cummins", "BOWLER", 8, true, false);

        createPlayer(match, "Australia",
                "Mitchell Starc", "BOWLER", 9, false, false);

        createPlayer(match, "Australia",
                "Adam Zampa", "BOWLER", 10, false, false);

        createPlayer(match, "Australia",
                "Josh Hazlewood", "BOWLER", 11, false, false);
    }

    private void createPlayer(
            CricketMatch match,
            String teamName,
            String name,
            String playerRole,
            int battingOrder,
            boolean captain,
            boolean wicketKeeper) {

        Player player = new Player();

        player.setMatch(match);
        player.setTeamName(teamName);
        player.setName(name);
        player.setPlayerRole(playerRole);
        player.setBattingOrder(battingOrder);
        player.setCaptain(captain);
        player.setWicketKeeper(wicketKeeper);

        playerRepository.save(player);
    }

    private void createFirstInnings(CricketMatch match) {

        Innings innings = new Innings();

        innings.setMatch(match);
        innings.setMatchCycle(match.getMatchCycle());
        innings.setInningsNumber(1);
        innings.setBattingTeam(match.getTeamA());
        innings.setBowlingTeam(match.getTeamB());
        innings.setRuns(0);
        innings.setWickets(0);
        innings.setLegalBalls(0);
        innings.setExtras(0);
        innings.setCompleted(false);

        inningsRepository.save(innings);
    }
}