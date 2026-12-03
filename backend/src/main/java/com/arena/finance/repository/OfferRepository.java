package com.arena.finance.repository;

import com.arena.finance.entity.Offer;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Collection;
import java.util.List;

public interface OfferRepository extends JpaRepository<Offer, Long> {
    List<Offer> findByPitchIdOrderByCreatedAtAsc(Long pitchId);
    List<Offer> findByPitchIdAndStatusIn(Long pitchId, Collection<Offer.Status> statuses);
    boolean existsByPitchIdAndStatus(Long pitchId, Offer.Status status);

import java.util.List;

public interface OfferRepository extends JpaRepository<Offer, Long> {
    List<Offer> findByPitch_IdOrderByIdAsc(Long pitchId);
}
