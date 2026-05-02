package com.timer.entity;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class FocusRecord {
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private String id;
    private RecordType type;
    private int duration;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private String date;
    private boolean completed;

    public enum RecordType {
        WORK,
        BREAK
    }

    public FocusRecord() {
    }

    public FocusRecord(RecordType type, int duration, LocalDateTime startTime) {
        this.id = generateId();
        this.type = type;
        this.duration = duration;
        this.startTime = startTime;
        this.date = startTime.format(DATE_FORMATTER);
        this.completed = false;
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

    public int getDuration() {
        return duration;
    }

    public void setDuration(int duration) {
        this.duration = duration;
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

    public String formatDuration() {
        int hours = duration / 3600;
        int minutes = (duration % 3600) / 60;
        int seconds = duration % 60;

        if (hours > 0) {
            return String.format("%02d:%02d:%02d", hours, minutes, seconds);
        } else {
            return String.format("%02d:%02d", minutes, seconds);
        }
    }

    @Override
    public String toString() {
        return String.format("[%s] %s - 时长: %s - 开始: %s - 完成: %s",
                date,
                type == RecordType.WORK ? "工作" : "休息",
                formatDuration(),
                startTime != null ? startTime.format(TIME_FORMATTER) : "-",
                completed ? "是" : "否");
    }
}
