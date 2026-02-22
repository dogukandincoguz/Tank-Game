class Tank {
    double x, y;
    int direction = 0; // 0=Up, 90=Right, 180=Bottom, 270=Left
    boolean isPlayer;
    long lastFire = 0;

    Tank(double x, double y, boolean isPlayer) {
        this.x = x;
        this.y = y;
        this.isPlayer = isPlayer;
    }
}
