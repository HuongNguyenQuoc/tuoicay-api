package com.tramvuon.api.telemetry;

import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.time.LocalTime;

@Entity
@Table(name = "sensor_readings")
public class SensorReading {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "device_id", nullable = false, updatable = false)
    private Integer deviceId;

    @Column(name = "recorded_at", nullable = false, updatable = false)
    private Instant recordedAt = Instant.now();

    private short moisture;

    @Column(name = "soil_raw")
    private short soilRaw;

    @Column(name = "soil_fault")
    private boolean soilFault;

    private Float temperature;

    @Column(name = "air_humidity")
    private Float airHumidity;

    private int lux;

    @Column(name = "tank_level")
    private Short tankLevel;

    @Column(name = "tank_empty")
    private boolean tankEmpty;

    private boolean pump;

    @Column(name = "pump_state", length = 20)
    private String pumpState;

    private short pulses;

    private boolean mist;

    @Column(name = "mist_mode")
    private short mistMode;

    @Column(name = "mist_reason", length = 20)
    private String mistReason;

    @Column(name = "device_time")
    private LocalTime deviceTime;

    @Column(name = "uptime_s")
    private int uptimeS;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false, updatable = false)
    private String raw;

    protected SensorReading() {

    }

    public SensorReading(Integer deviceId, String raw) {
        this.deviceId = deviceId;
        this.raw = raw;
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public Integer getDeviceId() {
        return deviceId;
    }

    public void setDeviceId(Integer deviceId) {
        this.deviceId = deviceId;
    }

    public Instant getRecordedAt() {
        return recordedAt;
    }

    public void setRecordedAt(Instant recordedAt) {
        this.recordedAt = recordedAt;
    }

    public short getMoisture() {
        return moisture;
    }

    public void setMoisture(short moisture) {
        this.moisture = moisture;
    }

    public short getSoilRaw() {
        return soilRaw;
    }

    public void setSoilRaw(short soilRaw) {
        this.soilRaw = soilRaw;
    }

    public boolean isSoilFault() {
        return soilFault;
    }

    public void setSoilFault(boolean soilFault) {
        this.soilFault = soilFault;
    }

    public Float getTemperature() {
        return temperature;
    }

    public void setTemperature(Float temperature) {
        this.temperature = temperature;
    }

    public Float getAirHumidity() {
        return airHumidity;
    }

    public void setAirHumidity(Float airHumidity) {
        this.airHumidity = airHumidity;
    }

    public int getLux() {
        return lux;
    }

    public void setLux(int lux) {
        this.lux = lux;
    }

    public Short getTankLevel() {
        return tankLevel;
    }

    public void setTankLevel(Short tankLevel) {
        this.tankLevel = tankLevel;
    }

    public boolean isTankEmpty() {
        return tankEmpty;
    }

    public void setTankEmpty(boolean tankEmpty) {
        this.tankEmpty = tankEmpty;
    }

    public boolean isPump() {
        return pump;
    }

    public void setPump(boolean pump) {
        this.pump = pump;
    }

    public String getPumpState() {
        return pumpState;
    }

    public void setPumpState(String pumpState) {
        this.pumpState = pumpState;
    }

    public short getPulses() {
        return pulses;
    }

    public void setPulses(short pulses) {
        this.pulses = pulses;
    }

    public boolean isMist() {
        return mist;
    }

    public void setMist(boolean mist) {
        this.mist = mist;
    }

    public short getMistMode() {
        return mistMode;
    }

    public void setMistMode(short mistMode) {
        this.mistMode = mistMode;
    }

    public String getMistReason() {
        return mistReason;
    }

    public void setMistReason(String mistReason) {
        this.mistReason = mistReason;
    }

    public LocalTime getDeviceTime() {
        return deviceTime;
    }

    public void setDeviceTime(LocalTime deviceTime) {
        this.deviceTime = deviceTime;
    }

    public int getUptimeS() {
        return uptimeS;
    }

    public void setUptimeS(int uptimeS) {
        this.uptimeS = uptimeS;
    }

    public String getRaw() {
        return raw;
    }

    public void setRaw(String raw) {
        this.raw = raw;
    }
}
