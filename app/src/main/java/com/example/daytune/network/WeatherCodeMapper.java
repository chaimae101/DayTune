package com.example.daytune.network;

public class WeatherCodeMapper {

    public static String toText(int code) {
        if (code == 0) return "Clear";
        if (code == 1 || code == 2) return "Mostly clear";
        if (code == 3) return "Cloudy";
        if (code == 45 || code == 48) return "Fog";
        if (code == 51 || code == 53 || code == 55) return "Drizzle";
        if (code == 61 || code == 63 || code == 65) return "Rain";
        if (code == 71 || code == 73 || code == 75) return "Snow";
        if (code == 95 || code == 96 || code == 99) return "Storm";
        return "Unknown";
    }

    public static String toIcon(int code) {
        if (code == 0) return "☀";
        if (code == 1 || code == 2) return "⛅";
        if (code == 3) return "☁";
        if (code == 45 || code == 48) return "🌫";
        if (code == 51 || code == 53 || code == 55) return "🌦";
        if (code == 61 || code == 63 || code == 65) return "🌧";
        if (code == 71 || code == 73 || code == 75) return "❄";
        if (code == 95 || code == 96 || code == 99) return "⛈";
        return "🌡";
    }
}
