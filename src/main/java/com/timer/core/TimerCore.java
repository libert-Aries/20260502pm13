package com.timer.core;

import com.timer.entity.FocusRecord;
import com.timer.persistence.DataPersistence;

import java.time.LocalDateTime;
import java.util.concurrent.atomic.AtomicBoolean;

public class TimerCore implements Runnable {
    private final FocusRecord.RecordType type;
    private final int totalSeconds;
    private final DataPersistence dataPersistence;
    private final TimerCallback callback;

    private final AtomicBoolean running = new AtomicBoolean(false);
    private final AtomicBoolean paused = new AtomicBoolean(false);
    private final Object pauseLock = new Object();

    private int remainingSeconds;
    private FocusRecord currentRecord;

    public interface TimerCallback {
        void onTick(int remainingSeconds);
        void onStart(FocusRecord.RecordType type, int totalSeconds);
        void onPause();
        void onResume();
        void onComplete(FocusRecord record);
        void onStop();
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

                try {
                    Thread.sleep(1000);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    return;
                }

                remainingSeconds--;
            }

            if (remainingSeconds <= 0 && running.get()) {
                currentRecord.setEndTime(LocalDateTime.now());
                currentRecord.setCompleted(true);
                dataPersistence.saveRecord(currentRecord);

                if (callback != null) {
                    callback.onTick(0);
                    callback.onComplete(currentRecord);
                }
            }
        } finally {
            running.set(false);
            paused.set(false);
        }
    }

    public void pause() {
        if (paused.compareAndSet(false, true)) {
            if (callback != null) {
                callback.onPause();
            }
        }
    }

    public void resume() {
        if (paused.compareAndSet(true, false)) {
            synchronized (pauseLock) {
                pauseLock.notifyAll();
            }
            if (callback != null) {
                callback.onResume();
            }
        }
    }

    public void stop() {
        if (running.compareAndSet(true, false)) {
            if (paused.get()) {
                synchronized (pauseLock) {
                    pauseLock.notifyAll();
                }
            }
            if (callback != null) {
                callback.onStop();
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
