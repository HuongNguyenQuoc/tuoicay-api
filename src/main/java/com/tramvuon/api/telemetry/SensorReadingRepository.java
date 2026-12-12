package com.tramvuon.api.telemetry;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface SensorReadingRepository extends JpaRepository<SensorReading, Integer> {
    Optional<SensorReading> findFirstByDeviceIdOrderByRecordedAtDesc(Integer deviceId);
}
