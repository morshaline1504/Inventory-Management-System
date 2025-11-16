//package com.system.model;
//
//import java.io.File;
//import java.io.IOException;
//import java.nio.file.*;
//import java.util.Arrays;
//import java.util.Comparator;
//import java.util.List;
//
//public class BackupManager {
//
//    // Backup directory constant
//    private static final String BACKUP_DIR = "backup/";
//
//    // === Show latest order backup (console / employee dashboard) ===
//    public static void showLatestOrderBackup() {
//        try {
//            Path latestFile = Database.getInstance().getLatestOrderBackupFile();
//            if (latestFile == null) {
//                System.out.println("No backup order data found.");
//                return;
//            }
//
//            List<String> lines = Files.readAllLines(latestFile);
//            System.out.println(String.join("\n", lines));
//
//        } catch (IOException e) {
//            e.printStackTrace();
//        }
//    }
//
//    // === Get latest backup text (Owner dashboard TextArea) ===
//    public static String getLatestOrderBackupText() {
//        try {
//            Path latestFile = Database.getInstance().getLatestOrderBackupFile();
//            if (latestFile == null) return null;
//            List<String> lines = Files.readAllLines(latestFile);
//            return String.join("\n", lines);
//        } catch (IOException e) {
//            e.printStackTrace();
//            return null;
//        }
//    }
//
//    // === Search backup by date and prepend header ===
//    public static String searchBackupByDate(String date) {
//        try {
//            File dir = new File(BACKUP_DIR);
//            if (!dir.exists()) return null;
//
//            File[] files = dir.listFiles((d, name) -> name.contains(date) && name.endsWith(".txt"));
//            if (files != null && files.length > 0) {
//                Arrays.sort(files, Comparator.comparingLong(File::lastModified).reversed());
//                File latestFile = files[0];
//
//                // Read file content
//                String content = Files.readString(latestFile.toPath());
//
//                // Prepend header
//                String header = "CustomerID,CustomerName,ProductID,ProductName,Quantity,Price,OrderDate\n";
//                return header + content.trim();
//            }
//        } catch (IOException e) {
//            e.printStackTrace();
//        }
//        return null;
//    }
//
//    // === Open backup folder ===
//    public static void openBackupFolder() {
//        try {
//            Path backupDir = Paths.get(BACKUP_DIR);
//            if (!Files.exists(backupDir)) Files.createDirectories(backupDir);
//            java.awt.Desktop.getDesktop().open(backupDir.toFile());
//        } catch (IOException e) {
//            e.printStackTrace();
//        }
//    }
//}
