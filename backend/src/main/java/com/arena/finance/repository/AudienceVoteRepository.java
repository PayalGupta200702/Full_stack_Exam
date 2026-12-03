package com.arena.finance.repository;

import com.arena.finance.entity.AudienceVote;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AudienceVoteRepository extends JpaRepository<AudienceVote, Long> {
    long countByPitchIdAndVoteType(Long pitchId, AudienceVote.VoteType voteType);
}
