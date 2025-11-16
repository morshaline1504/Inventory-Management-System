package com.system;

public class Session {
    private static String role;
    public static String getRole() { return role; }
    public static void setRole(String r) { role = r; }
    public static void clear() { role = null; }
}
