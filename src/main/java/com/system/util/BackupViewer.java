//package com.system.util;
//
//import java.nio.file.*;
//import java.io.IOException;
//import java.util.List;
//
//public class BackupViewer {
//
//    public static void showLatestOrderBackup() throws IOException {
//        Path backupDir = Paths.get("backup");
//        if (!Files.exists(backupDir)) {
//            System.out.println("Backup folder does not exist.");
//            return;
//        }
//        Path latestFile = Files.list(backupDir)
//                .filter(p -> p.getFileName().toString().startsWith("orders_backup_") && p.toString().endsWith(".csv"))
//                .max((p1, p2) -> {
//                    try {
//                        return Files.getLastModifiedTime(p1).compareTo(Files.getLastModifiedTime(p2));
//                    } catch (IOException e) {
//                        return 0;
//                    }
//                }).orElse(null);
//
//        if (latestFile == null) {
//            System.out.println("No order backup CSV files found.");
//            return;
//        }
//
//        System.out.println("Showing backup file: " + latestFile);
//
//        List<String> lines = Files.readAllLines(latestFile);
//        for (String line : lines) {
//            System.out.println(line);
//        }
//    }
//
//    public static void main(String[] args) throws IOException {
//        showLatestOrderBackup();
//    }
//}
