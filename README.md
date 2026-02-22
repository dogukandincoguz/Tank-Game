# Tank Game 🎮

A 2D tank game built with **Java** and **JavaFX**.

## Features
- Player-controlled tank with smooth movement
- Enemy tanks with AI (random movement & shooting)
- Scrolling camera that follows the player
- Collision detection (bullets, walls, tanks)
- Explosions, lives system and score tracking
- Pause / Restart support

## Controls
| Key | Action |
|-----|--------|
| `W` / `↑` | Move Up |
| `S` / `↓` | Move Down |
| `A` / `←` | Move Left |
| `D` / `→` | Move Right |
| `X` / `Space` | Fire |
| `P` | Pause |
| `R` | Restart (after Game Over) |
| `ESC` | Quit |

## Requirements
- Java 21+
- JavaFX SDK

## Setup
1. Clone the repository
2. Add JavaFX SDK to your project libraries (IntelliJ: File → Project Structure → Libraries)
3. Place the following image files inside the `src/` folder:
   - `yellowTank1.png` — player tank
   - `whiteTank1.png` — enemy tank
   - `bullet.png` — bullet
   - `explosion.png` — big explosion
   - `smallExplosion.png` — small explosion
   - `wall.png` — wall tile
4. Run `Main.java`

## Project Structure
```
PA4/
├── src/                  # Image assets (.png files)
├── Main.java             # Entry point
├── TankGame.java         # Main game logic (JavaFX Application)
├── Tank.java             # Tank model
├── Bullet.java           # Bullet model
├── Explosion.java        # Explosion model
└── Wall.java             # Wall model
```

