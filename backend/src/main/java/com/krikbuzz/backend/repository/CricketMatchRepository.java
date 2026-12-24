package com.krikbuzz.backend.repository;

import com.krikbuzz.backend.entity.CricketMatch;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CricketMatchRepository
        extends JpaRepository<CricketMatch, String> {

    List<CricketMatch> findByStatus(String status);

}