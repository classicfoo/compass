package com.classicfoo.compass;

final class Heading {
    private static final String[] DIRECTIONS = {"N", "NE", "E", "SE", "S", "SW", "W", "NW"};
    static double normalize(double degrees) {
        double n = degrees % 360.0;
        return n < 0 ? n + 360.0 : n;
    }
    static double smooth(double previous, double next, double weight) {
        double delta = normalize(next - previous + 180.0) - 180.0;
        return normalize(previous + delta * weight);
    }
    static int rounded(double degrees) {
        return ((int) Math.round(normalize(degrees))) % 360;
    }
    static String direction(double degrees) {
        return DIRECTIONS[((int) Math.floor((normalize(degrees) + 22.5) / 45.0)) % 8];
    }
}
