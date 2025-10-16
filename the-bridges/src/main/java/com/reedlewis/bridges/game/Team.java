package com.reedlewis.bridges.game;

import org.bukkit.ChatColor;
import org.bukkit.DyeColor;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

public enum Team {
    RED(ChatColor.RED, DyeColor.RED, "red"),
    BLUE(ChatColor.BLUE, DyeColor.BLUE, "blue"),
    GREEN(ChatColor.GREEN, DyeColor.GREEN, "green"),
    YELLOW(ChatColor.YELLOW, DyeColor.YELLOW, "yellow");

    public final ChatColor color;
    public final DyeColor dye;
    public final String id;

    Team(ChatColor color, DyeColor dye, String id) { this.color=color; this.dye=dye; this.id=id; }

    public String colorName() { return color + id.toUpperCase(Locale.ROOT); }

    public static Team fromName(String s) {
        if (s==null) return null;
        String k = s.toLowerCase(Locale.ROOT);
        for (var t : values()) if (t.id.equals(k)) return t;
        return null;
    }

    public static List<String> names() { return Arrays.asList("red","blue","green","yellow"); }
}
