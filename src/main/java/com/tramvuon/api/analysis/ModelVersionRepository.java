package com.tramvuon.api.analysis;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ModelVersionRepository extends JpaRepository<ModelVersion, Integer> {

    Optional<ModelVersion> findByVersion(String version);
}
