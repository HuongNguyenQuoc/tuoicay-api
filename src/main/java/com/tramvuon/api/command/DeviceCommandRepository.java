package com.tramvuon.api.command;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface DeviceCommandRepository extends JpaRepository<DeviceCommand, Integer> {

    Optional<DeviceCommand> findByIdAndDeviceId(Integer id, Integer deviceId);

    List<DeviceCommand> findTop20ByDeviceIdOrderBySentAtDesc(Integer deviceId);

    List<DeviceCommand> findByAnalysisIdOrderByIdAsc(Integer analysisId);
}
