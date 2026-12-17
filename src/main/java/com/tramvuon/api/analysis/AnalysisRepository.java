package com.tramvuon.api.analysis;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AnalysisRepository extends JpaRepository<Analysis, Integer> {

    Optional<Analysis> findByIdAndUserId(Integer id, Integer userId);

    List<Analysis> findTop50ByUserIdOrderByCreatedAtDesc(Integer userId);

    List<Analysis> findTop50ByUserIdAndDeviceIdOrderByCreatedAtDesc(Integer userId, Integer deviceId);
}
