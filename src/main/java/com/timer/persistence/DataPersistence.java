package com.timer.persistence;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import com.timer.entity.FocusRecord;

import java.io.*;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

public class DataPersistence {
    private static final String DATA_DIR = System.getProperty("user.home") + File.separator + ".focus-timer";
    private static final String RECORDS_FILE = DATA_DIR + File.separator + "records.json";
    private static final Gson GSON = new GsonBuilder()
            .setPrettyPrinting()
            .registerTypeAdapter(LocalDateTime.class, new LocalDateTimeAdapter())
            .create();

    public DataPersistence() {
        initializeDataDirectory();
    }

    private void initializeDataDirectory() {
        Path dataDirPath = Paths.get(DATA_DIR);
        if (!Files.exists(dataDirPath)) {
            try {
                Files.createDirectories(dataDirPath);
            } catch (IOException e) {
                System.err.println("无法创建数据目录: " + e.getMessage());
            }
        }
    }

    public void saveRecord(FocusRecord record) {
        List<FocusRecord> records = loadAllRecords();
        records.add(record);
        saveRecords(records);
    }

    public void saveRecords(List<FocusRecord> records) {
        try (Writer writer = new OutputStreamWriter(
                new FileOutputStream(RECORDS_FILE), StandardCharsets.UTF_8)) {
            GSON.toJson(records, writer);
        } catch (IOException e) {
            System.err.println("保存记录失败: " + e.getMessage());
        }
    }

    public List<FocusRecord> loadAllRecords() {
        File file = new File(RECORDS_FILE);
        if (!file.exists()) {
            return new ArrayList<>();
        }

        try (Reader reader = new InputStreamReader(
                new FileInputStream(file), StandardCharsets.UTF_8)) {
            Type listType = new TypeToken<List<FocusRecord>>() {}.getType();
            List<FocusRecord> records = GSON.fromJson(reader, listType);
            return records != null ? records : new ArrayList<>();
        } catch (IOException e) {
            System.err.println("加载记录失败: " + e.getMessage());
            return new ArrayList<>();
        }
    }

    public List<FocusRecord> loadRecordsByDate(String date) {
        List<FocusRecord> allRecords = loadAllRecords();
        return allRecords.stream()
                .filter(record -> date.equals(record.getDate()))
                .collect(Collectors.toList());
    }

    public int calculateDailyFocusTime(String date) {
        List<FocusRecord> records = loadRecordsByDate(date);
        return records.stream()
                .filter(record -> record.getType() == FocusRecord.RecordType.WORK 
                        && record.getActualWorkSeconds() > 0)
                .mapToInt(FocusRecord::getActualWorkSeconds)
                .sum();
    }

    public List<FocusRecord> loadRecordsByType(FocusRecord.RecordType type) {
        List<FocusRecord> allRecords = loadAllRecords();
        return allRecords.stream()
                .filter(record -> type == record.getType())
                .collect(Collectors.toList());
    }

    public void clearAllRecords() {
        File file = new File(RECORDS_FILE);
        if (file.exists()) {
            file.delete();
        }
    }

    public String getDataFilePath() {
        return RECORDS_FILE;
    }
}
