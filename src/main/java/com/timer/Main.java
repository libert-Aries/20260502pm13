package com.timer;

import com.timer.core.TimerCore;
import com.timer.entity.FocusRecord;
import com.timer.persistence.DataPersistence;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Scanner;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class Main {
    private static final DataPersistence dataPersistence = new DataPersistence();
    private static final ExecutorService executorService = Executors.newSingleThreadExecutor();
    private static final Scanner scanner = new Scanner(System.in);
    private static TimerCore currentTimer = null;
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    public static void main(String[] args) {
        System.out.println("========================================");
        System.out.println("      专注计时器 - Focus Timer");
        System.out.println("========================================");
        System.out.println("数据存储位置: " + dataPersistence.getDataFilePath());
        showTodayFocusTime();

        while (true) {
            try {
                if (currentTimer != null && currentTimer.isRunning()) {
                    showRunningMenu();
                } else {
                    showMainMenu();
                }
            } catch (Exception e) {
                System.out.println("发生错误: " + e.getMessage());
                e.printStackTrace();
            }
        }
    }

    private static void showMainMenu() {
        System.out.println("\n========== 主菜单 ==========");
        System.out.println("1. 开始工作计时");
        System.out.println("2. 开始休息计时");
        System.out.println("3. 查看今日专注记录");
        System.out.println("4. 查看所有历史记录");
        System.out.println("5. 查看指定日期记录");
        System.out.println("6. 清空所有记录");
        System.out.println("7. 退出程序");
        System.out.print("请选择 (1-7): ");

        int choice = getIntInput();
        switch (choice) {
            case 1:
                startTimer(FocusRecord.RecordType.WORK);
                break;
            case 2:
                startTimer(FocusRecord.RecordType.BREAK);
                break;
            case 3:
                showTodayRecords();
                break;
            case 4:
                showAllRecords();
                break;
            case 5:
                showRecordsByDate();
                break;
            case 6:
                confirmClearRecords();
                break;
            case 7:
                exitProgram();
                break;
            default:
                System.out.println("无效的选择，请重新输入！");
        }
    }

    private static void showRunningMenu() {
        String typeStr = currentTimer.getType() == FocusRecord.RecordType.WORK ? "工作" : "休息";
        System.out.println("\n========== " + typeStr + "计时中 ==========");
        System.out.println("当前剩余时间: " + TimerCore.formatTime(currentTimer.getRemainingSeconds()));

        if (currentTimer.isPaused()) {
            System.out.println("状态: 已暂停");
            System.out.println("1. 继续计时");
            System.out.println("2. 停止计时");
            System.out.print("请选择 (1-2): ");
            int choice = getIntInput();
            if (choice == 1) {
                currentTimer.resume();
            } else if (choice == 2) {
                currentTimer.stop();
                currentTimer = null;
            }
        } else {
            System.out.println("状态: 运行中");
            System.out.println("1. 暂停计时");
            System.out.println("2. 停止计时");
            System.out.print("请选择 (1-2): ");
            int choice = getIntInput();
            if (choice == 1) {
                currentTimer.pause();
            } else if (choice == 2) {
                currentTimer.stop();
                currentTimer = null;
            }
        }
    }

    private static void startTimer(FocusRecord.RecordType type) {
        String typeStr = type == FocusRecord.RecordType.WORK ? "工作" : "休息";
        System.out.println("\n---------- " + typeStr + "计时设置 ----------");

        int defaultMinutes = type == FocusRecord.RecordType.WORK ? 25 : 5;
        System.out.print("请输入" + typeStr + "时长（分钟，默认" + defaultMinutes + "分钟）: ");
        String input = scanner.nextLine().trim();

        int minutes;
        if (input.isEmpty()) {
            minutes = defaultMinutes;
        } else {
            try {
                minutes = Integer.parseInt(input);
                if (minutes <= 0) {
                    System.out.println("时长必须大于0，使用默认值" + defaultMinutes + "分钟");
                    minutes = defaultMinutes;
                }
            } catch (NumberFormatException e) {
                System.out.println("输入无效，使用默认值" + defaultMinutes + "分钟");
                minutes = defaultMinutes;
            }
        }

        int totalSeconds = minutes * 60;
        System.out.println(typeStr + "时长: " + minutes + " 分钟 (" + totalSeconds + " 秒)");
        System.out.print("按 Enter 开始计时...");
        scanner.nextLine();

        currentTimer = new TimerCore(type, totalSeconds, dataPersistence, createTimerCallback());
        executorService.submit(currentTimer);
    }

    private static TimerCore.TimerCallback createTimerCallback() {
        return new TimerCore.TimerCallback() {
            @Override
            public void onTick(int remainingSeconds) {
                System.out.print("\r剩余时间: " + TimerCore.formatTime(remainingSeconds) + "    ");
                System.out.flush();
            }

            @Override
            public void onStart(FocusRecord.RecordType type, int totalSeconds) {
                String typeStr = type == FocusRecord.RecordType.WORK ? "工作" : "休息";
                System.out.println("\n" + typeStr + "计时开始！总时长: " + TimerCore.formatTime(totalSeconds));
            }

            @Override
            public void onPause() {
                System.out.println("\n计时已暂停");
            }

            @Override
            public void onResume() {
                System.out.println("\n计时继续");
            }

            @Override
            public void onComplete(FocusRecord record) {
                String typeStr = record.getType() == FocusRecord.RecordType.WORK ? "工作" : "休息";
                System.out.println("\n\n========================================");
                System.out.println("      " + typeStr + "计时完成！");
                System.out.println("========================================");
                System.out.println("\007");

                if (record.getType() == FocusRecord.RecordType.WORK) {
                    System.out.println("干得漂亮！你完成了一次专注工作。");
                } else {
                    System.out.println("休息结束，准备好继续工作了吗？");
                }

                System.out.println("记录已保存到: " + dataPersistence.getDataFilePath());
                showTodayFocusTime();
                currentTimer = null;
            }

            @Override
            public void onStop(FocusRecord record) {
                String typeStr = record.getType() == FocusRecord.RecordType.WORK ? "工作" : "休息";
                System.out.println("\n\n========================================");
                System.out.println("      " + typeStr + "计时已中断");
                System.out.println("========================================");
                System.out.println("实际工作时间: " + record.formatActualWorkSeconds());
                System.out.println("记录已保存到: " + dataPersistence.getDataFilePath());
                showTodayFocusTime();
                currentTimer = null;
            }

            @Override
            public void onReminder() {
                System.out.print("\007");
            }
        };
    }

    private static void showTodayFocusTime() {
        String today = LocalDate.now().format(DATE_FORMATTER);
        int totalSeconds = dataPersistence.calculateDailyFocusTime(today);
        System.out.println("\n今日专注时长: " + formatTimeWithHours(totalSeconds));
    }

    private static String formatTimeWithHours(int seconds) {
        int hours = seconds / 3600;
        int minutes = (seconds % 3600) / 60;
        int secs = seconds % 60;

        if (hours > 0) {
            return String.format("%d小时 %d分钟 %d秒", hours, minutes, secs);
        } else if (minutes > 0) {
            return String.format("%d分钟 %d秒", minutes, secs);
        } else {
            return String.format("%d秒", secs);
        }
    }

    private static void showTodayRecords() {
        String today = LocalDate.now().format(DATE_FORMATTER);
        System.out.println("\n========== " + today + " 专注记录 ==========");

        List<FocusRecord> records = dataPersistence.loadRecordsByDate(today);
        if (records.isEmpty()) {
            System.out.println("今日暂无记录");
            return;
        }

        for (FocusRecord record : records) {
            System.out.println(record);
        }

        showTodayFocusTime();
    }

    private static void showAllRecords() {
        System.out.println("\n========== 所有历史记录 ==========");

        List<FocusRecord> records = dataPersistence.loadAllRecords();
        if (records.isEmpty()) {
            System.out.println("暂无历史记录");
            return;
        }

        for (FocusRecord record : records) {
            System.out.println(record);
        }

        System.out.println("\n共 " + records.size() + " 条记录");
    }

    private static void showRecordsByDate() {
        System.out.print("\n请输入日期 (格式: yyyy-MM-dd，如 2026-05-02): ");
        String date = scanner.nextLine().trim();

        if (date.isEmpty()) {
            System.out.println("日期不能为空");
            return;
        }

        System.out.println("\n========== " + date + " 专注记录 ==========");

        List<FocusRecord> records = dataPersistence.loadRecordsByDate(date);
        if (records.isEmpty()) {
            System.out.println("该日期暂无记录");
            return;
        }

        for (FocusRecord record : records) {
            System.out.println(record);
        }

        int totalSeconds = dataPersistence.calculateDailyFocusTime(date);
        System.out.println("\n该日专注时长: " + formatTimeWithHours(totalSeconds));
    }

    private static void confirmClearRecords() {
        System.out.print("\n确定要清空所有记录吗？此操作不可恢复！(y/N): ");
        String input = scanner.nextLine().trim().toLowerCase();

        if ("y".equals(input) || "yes".equals(input)) {
            dataPersistence.clearAllRecords();
            System.out.println("所有记录已清空");
        } else {
            System.out.println("已取消操作");
        }
    }

    private static void exitProgram() {
        System.out.println("\n正在退出程序...");

        if (currentTimer != null && currentTimer.isRunning()) {
            currentTimer.stop();
        }

        executorService.shutdown();
        scanner.close();

        System.out.println("感谢使用专注计时器！再见！");
        System.exit(0);
    }

    private static int getIntInput() {
        try {
            String input = scanner.nextLine().trim();
            if (input.isEmpty()) {
                return -1;
            }
            return Integer.parseInt(input);
        } catch (NumberFormatException e) {
            return -1;
        }
    }
}
