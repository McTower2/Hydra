import processing.data.JSONObject;
import java.io.*;

final class ConfigLoader {
    private JSONObject data;
    final double separation;
    final double alignment;
    final double cohesion;
    final double avoidance;
    final double waterPull;
    final double dryLevel;
    final double settleLevel;
    final int dryTicks;
    final double levyExponent;
    final int maxTrip;
    final double wear;
    final double recovery;
    final double birthEnergy;
    final int birthInterval;
    final int bondTicks;
    final int listenPort;
    final int startPreset,listenRadius;
    final double prizePressure;
    final int mergeSeconds;
    final int annexSeconds;
    final int reunionDelay;
    final int transitionRest;
    final double mergeWater;
    final double mergeGini;
    final double mergedGini;
    final double mergeRatio;
    final double meanGap;
    final double overlap;
    final double nearRange;
    final int aidWindow;
    final int peaceSeconds;
    final double annexRatio;
    final double maxMigration;
    final int balanceSeconds;
    final int minPayments;
    final double annexOverlap;
    final int width;
    final int height;
    final int cols;
    final int rows;
    final int seed;
    final int initialGroups;
    final int members;
    final int maxGroups;
    final int maxAgents;
    final double diffusion;
    final double evaporation;
    final double recharge;
    final double harvest;
    final double upkeep;
    final double speed;
    final double raidChance;
    final double loss;
    final double tribute;
    final double powerRatio;
    final double splitGini;
    final int splitDelay;
    final double dominance;
    final double friction;
    final double quiet;
    final double fracture;
    final double margin;
    final int holdTicks;
    final int radius;
    final double brush;
    final double rain;
    final int rainTicks;
    final int cooldown;
    final int spawnCooldown;
    final int port;
    final int sendIntervalFrames;
    final String host;
    final String keys;

    ConfigLoader(String path) {
        try (Reader reader = new InputStreamReader(new FileInputStream(path), "UTF-8")) {
            data = new JSONObject(reader);
        } catch (Exception e) {
            System.err.println("Using defaults: " + e);
        }
        separation = number("separation", 0.32, 0, 1);
        alignment = number("alignment", 0.085, 0, 1);
        cohesion = number("cohesion", 0.072, 0, 1);
        avoidance = number("avoidance", 0.055, 0, 1);
        waterPull = number("waterPull", 1.65, 0, 3);
        dryLevel = number("dryLevel", 0.16, 0.01, 0.45);
        settleLevel = number("settleLevel", 0.34, 0.1, 1);
        dryTicks = integer("dryTicks", 110, 5, 1200);
        levyExponent = number("levyExponent", 1.65, 1.05, 3);
        maxTrip = integer("maxTrip", 36, 4, 100);
        wear = number("wear", 0.13, 0, 1);
        recovery = number("recovery", 0.00014, 0, 0.01);
        birthEnergy = number("birthEnergy", 2.65, 1, 5);
        birthInterval = integer("birthInterval", 480, 60, 3600);
        bondTicks = integer("bondTicks", 420, 30, 3600);
        listenPort = integer("listenPort", 12000, 1024, 65535);
        startPreset=integer("startPreset",1,1,8);
        listenRadius=integer("listenRadius",11,4,36);
        prizePressure=number("prizePressure",2.8,0,10);
        mergeSeconds = integer("mergeSeconds", 10, 1, 90);
        annexSeconds = integer("annexSeconds", 15, 1, 90);
        reunionDelay = integer("reunionDelay", 15, 0, 90);
        transitionRest = integer("transitionRest", 10, 0, 90);
        mergeWater = number("mergeWater", 0.55, 0, 1);
        mergeGini = number("mergeGini", 0.2, 0, 1);
        mergedGini = number("mergedGini", 0.24, 0, 1);
        mergeRatio = number("mergeRatio", 1.5, 1, 6);
        meanGap = number("meanGap", 0.25, 0, 1);
        overlap = number("overlap", 0.4, 0, 1);
        nearRange = number("nearRange", 8, 1, 12);
        aidWindow = integer("aidWindow", 4, 1, 15);
        peaceSeconds = integer("peaceSeconds", 2, 0, 30);
        annexRatio = number("annexRatio", 3, 1, 10);
        maxMigration = number("maxMigration", 0.25, 0, 1);
        balanceSeconds = integer("balanceSeconds", 3, 1, 10);
        minPayments = integer("minPayments", 6, 1, 100);
        annexOverlap = number("annexOverlap", 0.15, 0, 1);
        width = integer("width", 1150, 800, 2400);
        height = integer("height", 650, 540, 1600);
        cols = integer("cols", 144, 48, 240);
        rows = integer("rows", 96, 32, 160);
        seed = integer("seed", 71, 0, 999999);
        initialGroups = integer("initialGroups", 5, 1, 10);
        members = integer("members", 32, 4, 60);
        maxGroups = integer("maxGroups", 12, 1, 20);
        maxAgents = integer("maxAgents", 480, 10, 800);
        diffusion = number("diffusion", 0.105, 0, 0.24);
        evaporation = number("evaporation", 0.0008, 0, 0.02);
        recharge = number("recharge", 0.002, 0, 0.03);
        harvest = number("harvest", 0.012, 0, 0.1);
        upkeep = number("upkeep", 0.004, 0, 0.03);
        speed = number("speed", 0.092, 0.01, 0.3);
        raidChance = number("raidChance", 0.045, 0, 1);
        loss = number("loss", 0.38, 0, 1);
        tribute = number("tribute", 0.003, 0, 0.05);
        powerRatio = number("powerRatio", 2, 1.1, 10);
        splitGini = number("splitGini", 0.32, 0.05, 0.9);
        splitDelay = integer("splitDelay", 600, 60, 3600);
        dominance = number("dominance", 0.64, 0.3, 1);
        friction = number("friction", 0.12, 0.01, 0.8);
        quiet = number("quiet", 0.035, 0.001, 0.2);
        fracture = number("fracture", 0.28, 0.05, 0.9);
        margin = number("margin", 0.025, 0, 0.1);
        holdTicks = integer("holdTicks", 90, 1, 600);
        radius = integer("radius", 13, 1, 20);
        brush = number("brush", 0.75, 0.001, 1);
        rain = number("rain", 0.004, 0, 0.1);
        rainTicks = integer("rainTicks", 240, 1, 1800);
        cooldown = integer("cooldown", 3, 1, 60);
        spawnCooldown = integer("spawnCooldown", 45, 1, 600);
        port = integer("port", 57120, 1, 65535);
        sendIntervalFrames = integer("sendIntervalFrames", 6, 1, 120);
        host = string("host", "127.0.0.1");
        keys = string("keys", "adbxfrp0h");
    }

    private int integer(String key, int fallback, int min, int max) {
        double value = number(key, fallback, min, max);
        return value == Math.rint(value) ? (int)value : fallback;
    }

    private double number(String key, double fallback, double min, double max) {
        try {
            double value = data.getDouble(key);
            if (value >= min && value <= max) return value;
        } catch (Exception ignored) {}
        return fallback;
    }

    private String string(String key, String fallback) {
        try {
            String value = data.getString(key).trim();
            if (key.equals("keys") && (value.matches(".*[1-8l].*") || !value.matches("[a-z0-9]{9}") ||
                value.chars().distinct().count()!=9)) return fallback;
            if (!value.isEmpty()) return value;
        } catch (Exception ignored) {}
        return fallback;
    }
}
