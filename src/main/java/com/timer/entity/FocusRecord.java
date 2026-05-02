package com.timer.entity;

import com.google.gson.annotations.SerializedName;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class FocusRecord {
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private String id;
    private RecordType type;
    
    @SerializedName(value = "totalDuration", alternate = "duration")
    private int totalDuration;
    
    private int actualWorkSeconds;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private String date;
    private boolean completed;
    private int pauseCount;
    private int totalPauseSeconds;
    private boolean interrupted;

    public enum RecordType {
        WORK,
        BREAK
    }

    public FocusRecord() {
    }

    public FocusRecord(RecordType type, int totalDuration, LocalDateTime startTime) {
        this.id = generateId();
        this.type = type;
        this.totalDuration = totalDuration;
        this.actualWorkSeconds = 0;
        this.startTime = startTime;
        this.date = startTime.format(DATE_FORMATTER);
        this.completed = false;
        this.pauseCount = 0;
        this.totalPauseSeconds = 0;
        this.interrupted = false;
    }

    private String generateId() {
        return LocalDateTime.now().format(TIME_FORMATTER) + "_" + (int) (Math.random() * 10000);
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public RecordType getType() {
        return type;
    }

    public void setType(RecordType type) {
        this.type = type;
    }

    public int getTotalDuration() {
        return totalDuration;
    }

    public void setTotalDuration(int totalDuration) {
        this.totalDuration = totalDuration;
    }

    public int getActualWorkSeconds() {
        return actualWorkSeconds;
    }

    public void setActualWorkSeconds(int actualWorkSeconds) {
        this.actualWorkSeconds = actualWorkSeconds;
    }

    public LocalDateTime getStartTime() {
        return startTime;
    }

    public void setStartTime(LocalDateTime startTime) {
        this.startTime = startTime;
    }

    public LocalDateTime getEndTime() {
        return endTime;
    }

    public void setEndTime(LocalDateTime endTime) {
        this.endTime = endTime;
    }

    public String getDate() {
        return date;
    }

    public void setDate(String date) {
        this.date = date;
    }

    public boolean isCompleted() {
        return completed;
    }

    public void setCompleted(boolean completed) {
        this.completed = completed;
    }

    public int getPauseCount() {
        return pauseCount;
    }

    public void setPauseCount(int pauseCount) {
        this.pauseCount = pauseCount;
    }

    public int getTotalPauseSeconds() {
        return totalPauseSeconds;
    }

    public void setTotalPauseSeconds(int totalPauseSeconds) {
        this.totalPauseSeconds = totalPauseSeconds;
    }

    public boolean isInterrupted() {
        return interrupted;
    }

    public void setInterrupted(boolean interrupted) {
        this.interrupted = interrupted;
    }

    public void incrementPauseCount() {
        this.pauseCount++;
    }

    public void addPauseSeconds(int seconds) {
        this.totalPauseSeconds += seconds;
    }

    private String formatSeconds(int seconds) {
        int hours = seconds / 3600;
        int minutes = (seconds % 3600) / 60;
        int secs = seconds % 60;

        if (hours > 0) {
            return String.format("%02d:%02d:%02d", hours, minutes, secs);
        } else {
            return String.format("%02d:%02d", minutes, secs);
        }
    }

    public String formatTotalDuration() {
        return formatSeconds(totalDuration);
    }

    public String formatActualWorkSeconds() {
        return formatSeconds(actualWorkSeconds);
    }

    @Override
    public String toString() {
        String status;
        if (completed) {
            status = "已完成";
        } else if (interrupted) {
            status = "已中断(" + formatActualWorkSeconds() + ")";
        } else {
            status = "进行中";
        }

        String pauseInfo = "";
        if (pauseCount > 0) {
            pauseInfo = String.format(" - 暂停:%d次(%s)", pauseCount, formatSeconds(totalPauseSeconds));
        }

        return String.format("[%s] %s - 设置:%s - 实际:%s - 开始:%s - %s%s",
                date,
                type == RecordType.WORK ? "工作" : "休息",
                formatTotalDuration(),
                formatActualWorkSeconds(),
                startTime != null ? startTime.format(TIME_FORMATTER) : "-",
                status,
                pauseInfo);
    }
}
