package com.tramvuon.api.analysis;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface LeafDetectionRepository extends JpaRepository<LeafDetection, Integer> {

    List<LeafDetection> findByAnalysisIdOrderByLeafIndexAsc(Integer analysisId);
}
