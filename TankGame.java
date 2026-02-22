import javafx.animation.AnimationTimer;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.image.Image;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.stage.Stage;

import java.util.*;

public class TankGame extends Application {
    private static final int WINDOW_WIDTH = 1280;
    private static final int WINDOW_HEIGHT = 1024;
    private static final int TANK_SIZE = 50;
    private static final int BULLET_SIZE = 10;
    private static final int WALL_SIZE = 30;
    private static final double TANK_SPEED = 2.0;
    private static final double BULLET_SPEED = 4.0;
    private static final long PLAYER_FIRE_COOLDOWN = 800_000_000L; // 0.8 sec
    private static final long ENEMY_FIRE_INTERVAL = 2_000_000_000L; // 2 sec
    private static final long ENEMY_SPAWN_INTERVAL = 10_000_000_000L; // 10 sec
    private static final long EXPLOSION_DURATION = 500_000_000L; // 0.5 sec
    private static final long RESPAWN_DELAY = 2_000_000_000L; // 2 sec
    private static final int WORLD_WIDTH = 2400;
    private static final int WORLD_HEIGHT = 1800;

    private Canvas canvas;
    private GraphicsContext gc;
    private AnimationTimer gameLoop;
    private double cameraX = 0;
    private double cameraY = 0;

    // Game status
    private boolean gameRunning = true;
    private boolean gamePaused = false;
    private boolean gameOver = false;

    // Player
    private Tank player;
    private int playerLives = 3;
    private int score = 0;
    private long lastPlayerDeath = 0;
    private boolean playerRespawning = false;

    // Enemies and Bullets
    private List<Tank> enemies = new ArrayList<>();
    private List<Bullet> bullets = new ArrayList<>();
    private List<Explosion> explosions = new ArrayList<>();

    // Walls
    private List<Wall> walls = new ArrayList<>();

    // Timing
    private long lastEnemySpawn = 0;
    private long lastPlayerFire = 0;

    // Controls
    private Set<KeyCode> pressedKeys = new HashSet<>();

    // Images
    private Image playerTankImage;
    private Image enemyTankImage;
    private Image bulletImage;
    private Image explosionImage;
    private Image smallExplosionImage;
    private Image wallImage;

    public static void main(String[] args) {
        launch(args);
    }

    private void loadImages() {
        try {
            // Uploading images
            String basePath = "file:src/";

            // Check if exists
            java.io.File imageDir = new java.io.File("src");
            if (!imageDir.exists()) {
                System.out.println("Cannot find images: " + imageDir.getAbsolutePath());
            }

            playerTankImage = new Image(basePath + "yellowTank1.png");
            enemyTankImage = new Image(basePath + "whiteTank1.png");
            bulletImage = new Image(basePath + "bullet.png");
            explosionImage = new Image(basePath + "explosion.png");
            smallExplosionImage = new Image(basePath + "smallExplosion.png");
            wallImage = new Image(basePath + "wall.png");

        } catch (Exception e) {
            System.out.println("Cannot upload images: " + e.getMessage());
        }
    }

    @Override
    public void start(Stage primaryStage) {
        canvas = new Canvas(WINDOW_WIDTH, WINDOW_HEIGHT);
        gc = canvas.getGraphicsContext2D();

        StackPane root = new StackPane();
        root.getChildren().add(canvas);

        Scene scene = new Scene(root, WINDOW_WIDTH, WINDOW_HEIGHT);

        // Keyboard controls
        scene.setOnKeyPressed(e -> {
            pressedKeys.add(e.getCode());
            handleKeyPress(e.getCode());
        });

        scene.setOnKeyReleased(e -> {
            pressedKeys.remove(e.getCode());
        });

        primaryStage.setTitle("Tank Game");
        primaryStage.setScene(scene);
        primaryStage.setResizable(false);
        primaryStage.show();

        // Focus to canvas
        canvas.setFocusTraversable(true);
        canvas.requestFocus();

        loadImages();
        initializeGame();
        startGameLoop();
    }

    private void initializeGame() {
        // Starting point - center of world
        player = new Tank(WORLD_WIDTH / 2.0 - TANK_SIZE / 2.0, WORLD_HEIGHT / 2.0 - TANK_SIZE / 2.0, true);

        // Clear enemies
        enemies.clear();
        bullets.clear();
        explosions.clear();

        // Create walls
        createWalls();

        // Restart game
        playerLives = 3;
        score = 0;
        gameOver = false;
        gamePaused = false;
        playerRespawning = false;
        lastPlayerDeath = 0;
        lastEnemySpawn = 0;
        lastPlayerFire = 0;

        // Initialize camera to follow player
        updateCamera();
    }

    private void createWalls() {
        walls.clear();

        // Outer border walls
        for (int x = 0; x < WORLD_WIDTH; x += WALL_SIZE) {
            walls.add(new Wall(x, 0)); // Top
            walls.add(new Wall(x, WORLD_HEIGHT - WALL_SIZE)); // Bottom
        }
        for (int y = 0; y < WORLD_HEIGHT; y += WALL_SIZE) {
            walls.add(new Wall(0, y)); // Left
            walls.add(new Wall(WORLD_WIDTH - WALL_SIZE, y)); // Right
        }

        // Inner maze-like walls
        // Top area
        for (int x = 300; x <= 600; x += WALL_SIZE) {
            for (int y = 200; y <= 260; y += WALL_SIZE) {
                walls.add(new Wall(x, y));
            }
        }

        for (int x = 1500; x <= 1800; x += WALL_SIZE) {
            for (int y = 200; y <= 260; y += WALL_SIZE) {
                walls.add(new Wall(x, y));
            }
        }

        // Left side structures
        for (int x = 200; x <= 320; x += WALL_SIZE) {
            for (int y = 500; y <= 650; y += WALL_SIZE) {
                walls.add(new Wall(x, y));
            }
        }

        for (int x = 200; x <= 320; x += WALL_SIZE) {
            for (int y = 1000; y <= 1150; y += WALL_SIZE) {
                walls.add(new Wall(x, y));
            }
        }

        // Right side structures
        for (int x = 1900; x <= 2020; x += WALL_SIZE) {
            for (int y = 500; y <= 650; y += WALL_SIZE) {
                walls.add(new Wall(x, y));
            }
        }

        for (int x = 1900; x <= 2020; x += WALL_SIZE) {
            for (int y = 1000; y <= 1150; y += WALL_SIZE) {
                walls.add(new Wall(x, y));
            }
        }

        // Center structures
        for (int x = 1050; x <= 1350; x += WALL_SIZE) {
            for (int y = 800; y <= 830; y += WALL_SIZE) {
                walls.add(new Wall(x, y));
            }
        }

        for (int x = 1050; x <= 1350; x += WALL_SIZE) {
            for (int y = 1000; y <= 1030; y += WALL_SIZE) {
                walls.add(new Wall(x, y));
            }
        }

        // Vertical center walls
        for (int x = 1180; x <= 1210; x += WALL_SIZE) {
            for (int y = 400; y <= 700; y += WALL_SIZE) {
                walls.add(new Wall(x, y));
            }
        }

        for (int x = 1180; x <= 1210; x += WALL_SIZE) {
            for (int y = 1100; y <= 1400; y += WALL_SIZE) {
                walls.add(new Wall(x, y));
            }
        }

        // Bottom area structures
        for (int x = 500; x <= 800; x += WALL_SIZE) {
            for (int y = 1500; y <= 1560; y += WALL_SIZE) {
                walls.add(new Wall(x, y));
            }
        }

        for (int x = 1600; x <= 1900; x += WALL_SIZE) {
            for (int y = 1500; y <= 1560; y += WALL_SIZE) {
                walls.add(new Wall(x, y));
            }
        }
    }

    private void updateCamera() {
        if (player != null && !playerRespawning) {
            // Center camera on player
            cameraX = player.x + TANK_SIZE / 2.0 - WINDOW_WIDTH / 2.0;
            cameraY = player.y + TANK_SIZE / 2.0 - WINDOW_HEIGHT / 2.0;

            // Keep camera within world bounds
            cameraX = Math.max(0, Math.min(cameraX, WORLD_WIDTH - WINDOW_WIDTH));
            cameraY = Math.max(0, Math.min(cameraY, WORLD_HEIGHT - WINDOW_HEIGHT));
        }
    }

    private void startGameLoop() {
        gameLoop = new AnimationTimer() {
            @Override
            public void handle(long now) {
                if (!gamePaused && !gameOver) {
                    update(now);
                }
                render();
            }
        };
        gameLoop.start();
    }

    private void update(long now) {
        // Player control
        if (!playerRespawning) {
            handlePlayerMovement();
            handlePlayerFiring(now);
        } else if (now - lastPlayerDeath > RESPAWN_DELAY) {
            respawnPlayer();
        }

        // Update camera to follow player
        updateCamera();

        // Enemy spawn
        if (now - lastEnemySpawn > ENEMY_SPAWN_INTERVAL) {
            spawnEnemy();
            lastEnemySpawn = now;
        }

        // Enemy movement and fire
        updateEnemies(now);

        // Bullet movement
        updateBullets();

        // Collision control
        checkCollisions();

        // Update explosions
        updateExplosions(now);

        // Game over control
        if (playerLives <= 0) {
            gameOver = true;
        }
    }

    private void handlePlayerMovement() {
        if (player == null || playerRespawning) return;

        double newX = player.x;
        double newY = player.y;
        boolean moved = false;

        if (pressedKeys.contains(KeyCode.UP) || pressedKeys.contains(KeyCode.W)) {
            newY -= TANK_SPEED;
            player.direction = 0; // Up
            moved = true;
        }
        if (pressedKeys.contains(KeyCode.DOWN) || pressedKeys.contains(KeyCode.S)) {
            newY += TANK_SPEED;
            player.direction = 180; // Down
            moved = true;
        }
        if (pressedKeys.contains(KeyCode.LEFT) || pressedKeys.contains(KeyCode.A)) {
            newX -= TANK_SPEED;
            player.direction = 270; // Left
            moved = true;
        }
        if (pressedKeys.contains(KeyCode.RIGHT) || pressedKeys.contains(KeyCode.D)) {
            newX += TANK_SPEED;
            player.direction = 90; // Right
            moved = true;
        }

        // Collision control before moving
        if (moved && canMoveTo(newX, newY, TANK_SIZE)) {
            player.x = newX;
            player.y = newY;
        }
    }

    private void handlePlayerFiring(long now) {
        // Firing with X key and Space key
        if ((pressedKeys.contains(KeyCode.X) || pressedKeys.contains(KeyCode.SPACE))
                && now - lastPlayerFire > PLAYER_FIRE_COOLDOWN) {
            fireBullet(player);
            lastPlayerFire = now;
        }
    }

    private void handleKeyPress(KeyCode key) {
        switch (key) {
            case ESCAPE:
                System.exit(0);
                break;
            case R:
                if (gameOver) {
                    restartGame();
                }
                break;
            case P:
                if (!gameOver) {
                    gamePaused = !gamePaused;
                }
                break;
        }
    }

    private void spawnEnemy() {
        // Spawn enemies randomly around the world, but not too close to player
        double x, y;
        int attempts = 0;
        do {
            x = Math.random() * (WORLD_WIDTH - TANK_SIZE - 60) + 30;
            y = Math.random() * (WORLD_HEIGHT - TANK_SIZE - 60) + 30;
            attempts++;
        } while ((canMoveTo(x, y, TANK_SIZE) == false ||
                (player != null && Math.abs(x - player.x) < 200 && Math.abs(y - player.y) < 200))
                && attempts < 20);

        if (attempts < 20 && canMoveTo(x, y, TANK_SIZE)) {
            Tank enemy = new Tank(x, y, false);
            enemy.direction = (int) (Math.random() * 4) * 90;
            enemy.lastFire = System.nanoTime() + (long) (Math.random() * ENEMY_FIRE_INTERVAL);
            enemies.add(enemy);
        }
    }

    private void updateEnemies(long now) {
        for (int i = enemies.size() - 1; i >= 0; i--) {
            Tank enemy = enemies.get(i);

            // Random move
            if (Math.random() < 0.02) { // Change direction by %2 chance
                enemy.direction = (int) (Math.random() * 4) * 90;
            }

            // Enemy move
            double newX = enemy.x;
            double newY = enemy.y;

            switch (enemy.direction) {
                case 0:
                    newY -= TANK_SPEED * 0.5;
                    break;   // Up
                case 90:
                    newX += TANK_SPEED * 0.5;
                    break;  // Right
                case 180:
                    newY += TANK_SPEED * 0.5;
                    break; // Bottom
                case 270:
                    newX -= TANK_SPEED * 0.5;
                    break; // Left
            }

            if (canMoveTo(newX, newY, TANK_SIZE)) {
                enemy.x = newX;
                enemy.y = newY;
            } else {
                // Collided with wall, change direction.
                enemy.direction = (int) (Math.random() * 4) * 90;
            }

            // Random fire
            if (now - enemy.lastFire > ENEMY_FIRE_INTERVAL * (0.5 + Math.random())) {
                fireBullet(enemy);
                enemy.lastFire = now;
            }
        }
    }

    private void fireBullet(Tank tank) {
        double bulletX = tank.x + TANK_SIZE / 2.0 - BULLET_SIZE / 2.0;
        double bulletY = tank.y + TANK_SIZE / 2.0 - BULLET_SIZE / 2.0;

        bullets.add(new Bullet(bulletX, bulletY, tank.direction, tank.isPlayer));
    }

    private void updateBullets() {
        for (int i = bullets.size() - 1; i >= 0; i--) {
            Bullet bullet = bullets.get(i);

            // Bullet Movement
            switch (bullet.direction) {
                case 0:
                    bullet.y -= BULLET_SPEED;
                    break;   // Up
                case 90:
                    bullet.x += BULLET_SPEED;
                    break;  // Right
                case 180:
                    bullet.y += BULLET_SPEED;
                    break; // Bottom
                case 270:
                    bullet.x -= BULLET_SPEED;
                    break; // Left
            }

            // World border check
            if (bullet.x < 0 || bullet.x > WORLD_WIDTH ||
                    bullet.y < 0 || bullet.y > WORLD_HEIGHT) {
                bullets.remove(i);
                continue;
            }

            // Wall collision
            if (checkWallCollision(bullet.x, bullet.y, BULLET_SIZE)) {
                explosions.add(new Explosion(bullet.x + BULLET_SIZE / 2, bullet.y + BULLET_SIZE / 2, System.nanoTime(), false));
                bullets.remove(i);
            }
        }
    }

    private void checkCollisions() {
        // Bullet-Tank collisions
        for (int i = bullets.size() - 1; i >= 0; i--) {
            Bullet bullet = bullets.get(i);

            // Enemy bullet - player collisions
            if (!bullet.isPlayerBullet && !playerRespawning && player != null &&
                    isColliding(bullet.x, bullet.y, BULLET_SIZE, player.x, player.y, TANK_SIZE)) {

                explosions.add(new Explosion(player.x + TANK_SIZE / 2, player.y + TANK_SIZE / 2, System.nanoTime(), true));
                bullets.remove(i);
                playerLives--;

                if (playerLives > 0) {
                    playerRespawning = true;
                    lastPlayerDeath = System.nanoTime();
                }
                continue;
            }

            // Player's bullet - enemy collisions
            if (bullet.isPlayerBullet) {
                for (int j = enemies.size() - 1; j >= 0; j--) {
                    Tank enemy = enemies.get(j);
                    if (isColliding(bullet.x, bullet.y, BULLET_SIZE, enemy.x, enemy.y, TANK_SIZE)) {
                        explosions.add(new Explosion(enemy.x + TANK_SIZE / 2, enemy.y + TANK_SIZE / 2, System.nanoTime(), true));
                        bullets.remove(i);
                        enemies.remove(j);
                        score++;
                        break;
                    }
                }
            }
        }

        // Tank-Tank collisions
        if (!playerRespawning && player != null) {
            for (int i = enemies.size() - 1; i >= 0; i--) {
                Tank enemy = enemies.get(i);
                if (isColliding(player.x, player.y, TANK_SIZE, enemy.x, enemy.y, TANK_SIZE)) {
                    // Both tank explodes
                    explosions.add(new Explosion(player.x + TANK_SIZE / 2, player.y + TANK_SIZE / 2, System.nanoTime(), true));
                    explosions.add(new Explosion(enemy.x + TANK_SIZE / 2, enemy.y + TANK_SIZE / 2, System.nanoTime(), true));

                    enemies.remove(i);
                    playerLives--;

                    if (playerLives > 0) {
                        playerRespawning = true;
                        lastPlayerDeath = System.nanoTime();
                    }
                    break;
                }
            }
        }
    }

    private void updateExplosions(long now) {
        for (int i = explosions.size() - 1; i >= 0; i--) {
            Explosion explosion = explosions.get(i);
            if (now - explosion.startTime > EXPLOSION_DURATION) {
                explosions.remove(i);
            }
        }
    }

    private void respawnPlayer() {
        player.x = WORLD_WIDTH / 2.0 - TANK_SIZE / 2.0;
        player.y = WORLD_HEIGHT / 2.0 - TANK_SIZE / 2.0;
        player.direction = 0;
        playerRespawning = false;
    }

    private void restartGame() {
        if (gameLoop != null) {
            gameLoop.stop();
        }
        initializeGame();
        startGameLoop();
    }

    private boolean canMoveTo(double x, double y, int size) {
        // World border check
        if (x < 0 || x + size > WORLD_WIDTH || y < 0 || y + size > WORLD_HEIGHT) {
            return false;
        }

        // Wall check
        return !checkWallCollision(x, y, size);
    }

    private boolean checkWallCollision(double x, double y, int size) {
        for (Wall wall : walls) {
            if (isColliding(x, y, size, wall.x, wall.y, WALL_SIZE)) {
                return true;
            }
        }
        return false;
    }

    private boolean isColliding(double x1, double y1, int size1, double x2, double y2, int size2) {
        return x1 < x2 + size2 && x1 + size1 > x2 && y1 < y2 + size2 && y1 + size1 > y2;
    }

    private void render() {
        // Background
        gc.setFill(Color.BLACK);
        gc.fillRect(0, 0, WINDOW_WIDTH, WINDOW_HEIGHT);

        // Apply camera transform
        gc.save();
        gc.translate(-cameraX, -cameraY);

        // Render only visible walls (optimization)
        for (Wall wall : walls) {
            if (isVisible(wall.x, wall.y, WALL_SIZE)) {
                if (wallImage != null) {
                    gc.drawImage(wallImage, wall.x, wall.y, WALL_SIZE, WALL_SIZE);
                } else {
                    gc.setFill(Color.GRAY);
                    gc.fillRect(wall.x, wall.y, WALL_SIZE, WALL_SIZE);
                }
            }
        }

        // Player tank - Image Integration
        if (!playerRespawning && player != null) {
            if (playerTankImage != null) {
                gc.save();
                gc.translate(player.x + TANK_SIZE / 2, player.y + TANK_SIZE / 2);
                gc.rotate(player.direction - 90);
                gc.drawImage(playerTankImage, -TANK_SIZE / 2, -TANK_SIZE / 2, TANK_SIZE, TANK_SIZE);
                gc.restore();
            } else {
                gc.setFill(Color.YELLOW);
                gc.fillRect(player.x, player.y, TANK_SIZE, TANK_SIZE);
                gc.setFill(Color.ORANGE);
                drawTankDirection(player);
            }
        }

        // Enemy tanks - Image Integration (only visible ones)
        for (Tank enemy : enemies) {
            if (isVisible(enemy.x, enemy.y, TANK_SIZE)) {
                if (enemyTankImage != null) {
                    gc.save();
                    gc.translate(enemy.x + TANK_SIZE / 2, enemy.y + TANK_SIZE / 2);
                    gc.rotate(enemy.direction - 90);
                    gc.drawImage(enemyTankImage, -TANK_SIZE / 2, -TANK_SIZE / 2, TANK_SIZE, TANK_SIZE);
                    gc.restore();
                } else {
                    gc.setFill(Color.WHITE);
                    gc.fillRect(enemy.x, enemy.y, TANK_SIZE, TANK_SIZE);
                    gc.setFill(Color.LIGHTGRAY);
                    drawTankDirection(enemy);
                }
            }
        }

        // Bullets - Image Integration (only visible ones)
        for (Bullet bullet : bullets) {
            if (isVisible(bullet.x, bullet.y, BULLET_SIZE)) {
                if (bulletImage != null) {
                    gc.save();
                    gc.translate(bullet.x + BULLET_SIZE / 2, bullet.y + BULLET_SIZE / 2);
                    gc.rotate(bullet.direction - 90);
                    gc.drawImage(bulletImage, -BULLET_SIZE / 2, -BULLET_SIZE / 2, BULLET_SIZE, BULLET_SIZE);
                    gc.restore();
                } else {
                    gc.setFill(bullet.isPlayerBullet ? Color.YELLOW : Color.RED);
                    gc.fillOval(bullet.x, bullet.y, BULLET_SIZE, BULLET_SIZE);
                }
            }
        }

        // Explosions - Image Integration (only visible ones)
        for (Explosion explosion : explosions) {
            if (isVisible(explosion.x - 25, explosion.y - 25, 50)) {
                if (explosion.isBig && explosionImage != null) {
                    gc.drawImage(explosionImage, explosion.x - 25, explosion.y - 25, 50, 50);
                } else if (!explosion.isBig && smallExplosionImage != null) {
                    gc.drawImage(smallExplosionImage, explosion.x - 10, explosion.y - 10, 20, 20);
                } else {
                    // Fallback
                    if (explosion.isBig) {
                        gc.setFill(Color.ORANGE);
                        gc.fillOval(explosion.x - 15, explosion.y - 15, 30, 30);
                        gc.setFill(Color.RED);
                        gc.fillOval(explosion.x - 10, explosion.y - 10, 20, 20);
                    } else {
                        gc.setFill(Color.YELLOW);
                        gc.fillOval(explosion.x - 5, explosion.y - 5, 10, 10);
                    }
                }
            }
        }

        // Restore camera transform
        gc.restore();

        // UI (always visible, not affected by camera)
        renderUI();

        // Game status
        if (gamePaused) {
            renderPauseMenu();
        } else if (gameOver) {
            renderGameOver();
        }
    }

    private boolean isVisible(double x, double y, int size) {
        return x + size >= cameraX && x <= cameraX + WINDOW_WIDTH &&
                y + size >= cameraY && y <= cameraY + WINDOW_HEIGHT;
    }

    private void drawTankDirection(Tank tank) {
        double centerX = tank.x + TANK_SIZE / 2;
        double centerY = tank.y + TANK_SIZE / 2;
        double length = TANK_SIZE / 3;

        switch (tank.direction) {
            case 0: // Up
                gc.fillRect(centerX - 2, tank.y, 4, length);
                break;
            case 90: // Right
                gc.fillRect(tank.x + TANK_SIZE - length, centerY - 2, length, 4);
                break;
            case 180: // Bottom
                gc.fillRect(centerX - 2, tank.y + TANK_SIZE - length, 4, length);
                break;
            case 270: // Left
                gc.fillRect(tank.x, centerY - 2, length, 4);
                break;
        }
    }

    private void renderUI() {
        gc.setFill(Color.DARKRED);
        gc.setFont(Font.font("Arial", FontWeight.BOLD, 16));
        gc.fillText("Score: " + score, 10, 25);
        gc.fillText("Life: " + playerLives, 10, 45);
        gc.fillText("Controls: Arrows/WASD - Movement, X/Space - Fire", 10, WINDOW_HEIGHT - 30);
        gc.fillText("P - Pause, R - Restart (when game over), ESC - Quit", 10, WINDOW_HEIGHT - 10);

        // Show world position for debugging
        if (player != null) {
            gc.fillText("Position: (" + (int) player.x + ", " + (int) player.y + ")", WINDOW_WIDTH - 200, 25);
        }
    }

    private void renderPauseMenu() {
        gc.setFill(Color.BLACK);
        gc.setGlobalAlpha(0.7);
        gc.fillRect(0, 0, WINDOW_WIDTH, WINDOW_HEIGHT);
        gc.setGlobalAlpha(1.0);

        gc.setFill(Color.WHITE);
        gc.setFont(Font.font("Arial", FontWeight.BOLD, 48));
        gc.fillText("PAUSED", WINDOW_WIDTH / 2 - 80, WINDOW_HEIGHT / 2);

        gc.setFont(Font.font("Arial", FontWeight.NORMAL, 20));
        gc.fillText("Press P to continue", WINDOW_WIDTH / 2 - 90, WINDOW_HEIGHT / 2 + 50);
    }

    private void renderGameOver() {
        gc.setFill(Color.BLACK);
        gc.setGlobalAlpha(0.8);
        gc.fillRect(0, 0, WINDOW_WIDTH, WINDOW_HEIGHT);
        gc.setGlobalAlpha(1.0);

        gc.setFill(Color.RED);
        gc.setFont(Font.font("Arial", FontWeight.BOLD, 48));
        gc.fillText("GAME OVER", WINDOW_WIDTH / 2 - 140, WINDOW_HEIGHT / 2 - 50);

        gc.setFill(Color.WHITE);
        gc.setFont(Font.font("Arial", FontWeight.NORMAL, 24));
        gc.fillText("Final Score: " + score, WINDOW_WIDTH / 2 - 70, WINDOW_HEIGHT / 2);

        gc.setFont(Font.font("Arial", FontWeight.NORMAL, 20));
        gc.fillText("Press R to restart", WINDOW_WIDTH / 2 - 80, WINDOW_HEIGHT / 2 + 50);
        gc.fillText("Press ESC to quit", WINDOW_WIDTH / 2 - 70, WINDOW_HEIGHT / 2 + 80);
    }
}