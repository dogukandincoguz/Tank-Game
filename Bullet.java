class Bullet {
    double x, y;
    int direction;
    boolean isPlayerBullet;

    Bullet(double x, double y, int direction, boolean isPlayerBullet) {
        this.x = x;
        this.y = y;
        this.direction = direction;
        this.isPlayerBullet = isPlayerBullet;
    }
}