class Progress {
    private static volatile String status = "Idle";
    private static volatile long updatedAt = System.currentTimeMillis();

    static void set(String message) {
        status = message;
        updatedAt = System.currentTimeMillis();
        System.out.println("[progress] " + message);
    }

    static String get() {
        long age = System.currentTimeMillis() - updatedAt;
        return status + (age > 90_000 ? " (stalled)" : "");
    }

    static void reset() {
        status = "Idle";
        updatedAt = System.currentTimeMillis();
    }
}
