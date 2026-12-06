package com.tramvuon.api.settings;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalTime;

@Entity
@Table(name = "user_settings")
public class UserSettings {

    @Id
    @Column(name = "user_id")
    private Integer userId;

    @Column(name = "auto_enabled", nullable = false)
    private boolean autoEnabled = false;

    @Column(name = "schedule_mode", nullable = false, length = 10)
    private String scheduleMode = "times";

    @Column(name = "schedule_times", nullable = false)
    private LocalTime[] scheduleTimes = {LocalTime.of(8, 0), LocalTime.of(16, 0)};

    @Column(name = "interval_minutes", nullable = false)
    private short intervalMinutes = 60;

    @Column(name = "crops_enabled", nullable = false)
    private String[] cropsEnabled = {"tomato", "potato", "pepper"};

    @Column(name = "disease_threshold", nullable = false)
    private float diseaseThreshold = 0.9f;

    @Column(name = "suspect_threshold", nullable = false)
    private float suspectThreshold = 0.6f;

    @Column(name = "min_votes", nullable = false)
    private short minVotes = 2;

    @Column(name = "dark_max_brightness", nullable = false)
    private float darkMaxBrightness = 35f;

    @Column(name = "notify_sound", nullable = false)
    private boolean notifySound = true;

    @Column(name = "notify_browser", nullable = false)
    private boolean notifyBrowser = true;

    @Column(name = "notify_email", nullable = false)
    private boolean notifyEmail = false;

    @Column(name = "email_time", nullable = false)
    private LocalTime emailTime = LocalTime.of(18, 0);

    protected UserSettings() {
    }

    public UserSettings(Integer userId) {
        this.userId = userId;
    }

    public Integer getUserId() {
        return userId;
    }

    public boolean isAutoEnabled() {
        return autoEnabled;
    }

    public String getScheduleMode() {
        return scheduleMode;
    }

    public LocalTime[] getScheduleTimes() {
        return scheduleTimes;
    }

    public short getIntervalMinutes() {
        return intervalMinutes;
    }

    public String[] getCropsEnabled() {
        return cropsEnabled;
    }

    public short getMinVotes() {
        return minVotes;
    }

    public float getDiseaseThreshold() {
        return diseaseThreshold;
    }

    public float getSuspectThreshold() {
        return suspectThreshold;
    }

    public float getDarkMaxBrightness() {
        return darkMaxBrightness;
    }

    public boolean isNotifySound() {
        return notifySound;
    }

    public boolean isNotifyEmail() {
        return notifyEmail;
    }

    public boolean isNotifyBrowser() {
        return notifyBrowser;
    }

    public LocalTime getEmailTime() {
        return emailTime;
    }

    public void setUserId(Integer userId) {
        this.userId = userId;
    }

    public void setAutoEnabled(boolean autoEnabled) {
        this.autoEnabled = autoEnabled;
    }

    public void setScheduleMode(String scheduleMode) {
        this.scheduleMode = scheduleMode;
    }

    public void setScheduleTimes(LocalTime[] scheduleTimes) {
        this.scheduleTimes = scheduleTimes;
    }

    public void setIntervalMinutes(short intervalMinutes) {
        this.intervalMinutes = intervalMinutes;
    }

    public void setCropsEnabled(String[] cropsEnabled) {
        this.cropsEnabled = cropsEnabled;
    }

    public void setSuspectThreshold(float suspectThreshold) {
        this.suspectThreshold = suspectThreshold;
    }

    public void setMinVotes(short minVotes) {
        this.minVotes = minVotes;
    }

    public void setDarkMaxBrightness(float darkMaxBrightness) {
        this.darkMaxBrightness = darkMaxBrightness;
    }

    public void setDiseaseThreshold(float diseaseThreshold) {
        this.diseaseThreshold = diseaseThreshold;
    }

    public void setNotifySound(boolean notifySound) {
        this.notifySound = notifySound;
    }

    public void setNotifyBrowser(boolean notifyBrowser) {
        this.notifyBrowser = notifyBrowser;
    }

    public void setNotifyEmail(boolean notifyEmail) {
        this.notifyEmail = notifyEmail;
    }

    public void setEmailTime(LocalTime emailTime) {
        this.emailTime = emailTime;
    }
}
