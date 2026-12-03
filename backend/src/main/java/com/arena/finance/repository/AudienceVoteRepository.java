package com.arena.finance.repository;

import com.arena.finance.entity.AudienceVote;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AudienceVoteRepository extends JpaRepository<AudienceVote, Long> {
    long countByPitchIdAndVoteType(Long pitchId, AudienceVote.VoteType voteType);
import java.util.List;
import java.util.Optional;

public interface AudienceVoteRepository extends JpaRepository<AudienceVote, Long> {
    List<AudienceVote> findByPitch_Id(Long pitchId);

    Optional<AudienceVote> findByPitch_IdAndVoterId(Long pitchId, String voterId);
}
