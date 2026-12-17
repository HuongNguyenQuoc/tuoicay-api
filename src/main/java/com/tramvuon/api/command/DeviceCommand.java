package com.tramvuon.api.command;

import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "device_commands")
public class DeviceCommand {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "device_id", nullable = false, updatable = false)
    private Integer deviceId;

    @Column(name = "analysis_id", updatable = false)
    private Integer analysisId;

    @Column(name = "command", nullable = false, length = 100, updatable = false)
    private String command;

    @Column(name = "sent_at", nullable = false, updatable = false)
    private Instant sentAt = Instant.now();

    @Column(name = "ack_text")
    private String ackText;

    @Column(name = "ack_at")
    private Instant ackAt;

    protected DeviceCommand() {
    }

    public DeviceCommand(Integer deviceId, String command) {
        this(deviceId, null, command);
    }

    /** analysisId = the analysis that caused this command (AI result → MIST/AI), or null for a manual command. */
    public DeviceCommand(Integer deviceId, Integer analysisId, String command) {
        this.deviceId = deviceId;
        this.analysisId = analysisId;
        this.command = command;
    }

    public void acknowledge(String ackText) {
        this.ackText = ackText;
        this.ackAt = Instant.now();
    }

    public Integer getId() {
        return id;
    }

    public Integer getDeviceId() {
        return deviceId;
    }

    public Integer getAnalysisId() {
        return analysisId;
    }

    public String getCommand() {
        return command;
    }

    public Instant getSentAt() {
        return sentAt;
    }

    public String getAckText() {
        return ackText;
    }

    public Instant getAckAt() {
        return ackAt;
    }
}
