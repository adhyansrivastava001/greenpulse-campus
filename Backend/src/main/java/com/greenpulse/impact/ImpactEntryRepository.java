package com.greenpulse.impact;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ImpactEntryRepository extends JpaRepository<ImpactEntry, Long> {
    List<ImpactEntry> findByUser_IdOrderByActionDateDescCreatedAtDesc(Long userId);

    List<ImpactEntry> findByUser_Id(Long userId);
}
