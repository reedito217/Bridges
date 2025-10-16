package com.reedlewis.bridges.world;

public enum AnchorType {
    MAIN_START, MAIN_MID, MINI_START, MINI_MID, CENTER;

    public String key() {
        return switch (this) {
            case MAIN_START -> "main-start";
            case MAIN_MID -> "main-mid";
            case MINI_START -> "mini-start";
            case MINI_MID -> "mini-mid";
            case CENTER -> "center";
        };
    }
    public static AnchorType from(String s) {
        return switch (s.toLowerCase()) {
            case "main-start" -> MAIN_START;
            case "main-mid" -> MAIN_MID;
            case "mini-start" -> MINI_START;
            case "mini-mid" -> MINI_MID;
            case "center" -> CENTER;
            default -> null;
        };
    }
}
