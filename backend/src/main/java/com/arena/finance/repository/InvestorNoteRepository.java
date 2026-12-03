package com.arena.finance.repository;

import com.arena.finance.entity.InvestorNote;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface InvestorNoteRepository extends JpaRepository<InvestorNote, Long> {
    List<InvestorNote> findByPitch_IdOrderBySeqAsc(Long pitchId);
}
