package com.arena.finance.repository;

import com.arena.finance.entity.Scorecard;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface ScorecardRepository extends JpaRepository<Scorecard, Long> {
    Optional<Scorecard> findByPitchId(Long pitchId);

import java.util.Optional;

public interface ScorecardRepository extends JpaRepository<Scorecard, Long> {
    Optional<Scorecard> findByPitch_Id(Long pitchId);
}
