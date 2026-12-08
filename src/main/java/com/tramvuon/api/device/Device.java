package com.tramvuon.api.device;

import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "devices")
public class Device {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "user_id", nullable = false, updatable = false)
    private Integer userId;

    @Column(name = "name", nullable = false, length = 100)
    private String name;

    @Column(name = "mqtt_host", nullable = false, length = 255)
    private String mqttHost;

    @Column(name = "mqtt_port", nullable = false)
    private int mqttPort = 1883;

    @Column(name = "topic_prefix", nullable = false, unique = true, length = 100)
    private String topicPrefix;

    @Column(name = "mist_mode", nullable = false)
    private short mistMode = 1;

    @Column(name = "last_seen_at")
    private Instant lastSeenAt;

    protected Device() {
    }

    public Device(Integer userId, String name, String mqttHost, int mqttPort, String topicPrefix) {
        this.userId = userId;
        this.name = name;
        this.mqttHost = mqttHost;
        this.mqttPort = mqttPort;
        this.topicPrefix = topicPrefix;
    }

    public Integer getUserId() {
        return userId;
    }

    public Integer getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getMqttHost() {
        return mqttHost;
    }

    public int getMqttPort() {
        return mqttPort;
    }

    public String getTopicPrefix() {
        return topicPrefix;
    }

    public short getMistMode() {
        return mistMode;
    }

    public Instant getLastSeenAt() {
        return lastSeenAt;
    }

    public void setName(String name) {
        this.name = name;
    }

    public void setMqttHost(String mqttHost) {
        this.mqttHost = mqttHost;
    }

    public void setMqttPort(int mqttPort) {
        this.mqttPort = mqttPort;
    }

    public void setTopicPrefix(String topicPrefix) {
        this.topicPrefix = topicPrefix;
    }

    public void setMistMode(short mistMode) {
        this.mistMode = mistMode;
    }

    public void setLastSeenAt(Instant lastSeenAt) {
        this.lastSeenAt = lastSeenAt;
    }
}
