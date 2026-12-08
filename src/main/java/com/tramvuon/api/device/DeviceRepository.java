package com.tramvuon.api.device;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface DeviceRepository extends JpaRepository<Device, Integer> {

    List<Device> findByUserIdOrderByIdAsc(Integer userId);

    Optional<Device> findByIdAndUserId(Integer id, Integer userId);

    Optional<Device> findByTopicPrefix(String topicPrefix);

    boolean existsByTopicPrefix(String topicPrefix);
}
