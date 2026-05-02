package com.timer.core;

import com.timer.entity.FocusRecord;
import com.timer.persistence.DataPersistence;

import java.time.LocalDateTime;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;

public class TimerCore implements Runnable {
    private final FocusRecord.RecordType type;
    private final int totalSeconds;
    private final DataPersistence dataPersistence;
    private final TimerCallback callback;

    private final AtomicBoolean running = new AtomicBoolean(false);
    private final AtomicBoolean paused = new AtomicBoolean(false);
    private final Object pauseLock = new Object();

    private volatile int remainingSeconds;
    private FocusRecord currentRecord;

    private final AtomicLong lastTickTime = new AtomicLong(0);
    private final AtomicLong pauseStartTime = new AtomicLong(0);

    public interface TimerCallback {
        void onTick(int remainingSeconds);
        void onStart(FocusRecord.RecordType type, int totalSeconds);
        void onPause();
        void onResume();
        void onComplete(FocusRecord record);
        void onStop(FocusRecord record);
        void onReminder();
    }

    public TimerCore(FocusRecord.RecordType type, int totalSeconds, DataPersistence dataPersistence, TimerCallback callback) {
        this.type = type;
        this.totalSeconds = totalSeconds;
        this.remainingSeconds = totalSeconds;
        this.dataPersistence = dataPersistence;
        this.callback = callback;
    }

    @Override
    public void run() {
        if (!running.compareAndSet(false, true)) {
            return;
        }

        currentRecord = new FocusRecord(type, totalSeconds, LocalDateTime.now());
        lastTickTime.set(System.currentTimeMillis());

        if (callback != null) {
            callback.onStart(type, totalSeconds);
        }

        try {
            while (remainingSeconds > 0 && running.get()) {
                synchronized (pauseLock) {
                    while (paused.get() && running.get()) {
                        try {
                            pauseLock.wait();
                        } catch (InterruptedException e) {
                            Thread.currentThread().interrupt();
                            saveInterruptedRecord();
                            return;
                        }
                    }
                }

                if (!running.get()) {
                    break;
                }

                if (callback != null) {
                    callback.onTick(remainingSeconds);
                }

                if (remainingSeconds <= 3 && remainingSeconds > 0 && callback != null) {
                    callback.onReminder();
                }

                long sleepTime = calculateSleepTime();
                if (sleepTime > 0) {
                    try {
                        Thread.sleep(sleepTime);
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        saveInterruptedRecord();
                        return;
                    }
                }

                updateRemainingSeconds();
            }

            if (remainingSeconds <= 0 && running.get()) {
                completeTimer();
            }
        } finally {
            if (running.getAndSet(false)) {
                if (remainingSeconds < totalSeconds && remainingSeconds > 0) {
                    saveInterruptedRecord();
                }
            }
            paused.set(false);
        }
    }

    private long calculateSleepTime() {
        long now = System.currentTimeMillis();
        long elapsed = now - lastTickTime.get();
        long targetSleep = 1000 - elapsed;
        return Math.max(1, Math.min(targetSleep, 1000));
    }

    private void updateRemainingSeconds() {
        long now = System.currentTimeMillis();
        long lastTime = lastTickTime.getAndSet(now);
        long elapsedMillis = now - lastTime;

        if (elapsedMillis >= 1000) {
            int elapsedSeconds = (int) (elapsedMillis / 1000);
            remainingSeconds = Math.max(0, remainingSeconds - elapsedSeconds);

            long adjustment = elapsedMillis % 1000;
            if (adjustment > 0) {
                lastTickTime.addAndGet(-adjustment);
            }
        }
    }

    private void completeTimer() {
        currentRecord.setEndTime(LocalDateTime.now());
        currentRecord.setCompleted(true);
        currentRecord.setActualWorkSeconds(totalSeconds);
        dataPersistence.saveRecord(currentRecord);

        if (callback != null) {
            callback.onTick(0);
            callback.onComplete(currentRecord);
        }
    }

    private void saveInterruptedRecord() {
        if (currentRecord == null) {
            return;
        }

        int workDone = totalSeconds - remainingSeconds;
        if (workDone <= 0) {
            return;
        }

        currentRecord.setEndTime(LocalDateTime.now());
        currentRecord.setInterrupted(true);
        currentRecord.setActualWorkSeconds(workDone);
        dataPersistence.saveRecord(currentRecord);

        if (callback != null) {
            callback.onStop(currentRecord);
        }
    }

    public void pause() {
        if (paused.compareAndSet(false, true)) {
            pauseStartTime.set(System.currentTimeMillis());
            if (currentRecord != null) {
                currentRecord.incrementPauseCount();
            }
            if (callback != null) {
                callback.onPause();
            }
        }
    }

    public void resume() {
        if (paused.compareAndSet(true, false)) {
            long pauseEndTime = System.currentTimeMillis();
            long pausedMillis = pauseEndTime - pauseStartTime.get();
            int pausedSeconds = (int) (pausedMillis / 1000);

            if (currentRecord != null && pausedSeconds > 0) {
                currentRecord.addPauseSeconds(pausedSeconds);
            }

            lastTickTime.set(System.currentTimeMillis());

            synchronized (pauseLock) {
                pauseLock.notifyAll();
            }
            if (callback != null) {
                callback.onResume();
            }
        }
    }

    public void stop() {
        running.set(false);
        if (paused.get()) {
            synchronized (pauseLock) {
                pauseLock.notifyAll();
            }
        }
    }

    public boolean isRunning() {
        return running.get();
    }

    public boolean isPaused() {
        return paused.get();
    }

    public int getRemainingSeconds() {
        return remainingSeconds;
    }

    public int getTotalSeconds() {
        return totalSeconds;
    }

    public FocusRecord.RecordType getType() {
        return type;
    }

    public FocusRecord getCurrentRecord() {
        return currentRecord;
    }

    public static String formatTime(int seconds) {
        int hours = seconds / 3600;
        int minutes = (seconds % 3600) / 60;
        int secs = seconds % 60;

        if (hours > 0) {
            return String.format("%02d:%02d:%02d", hours, minutes, secs);
        } else {
            return String.format("%02d:%02d", minutes, secs);
        }
    }
}
