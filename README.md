# Shadow Blade — Android Ninja Action-Platformer

A complete, self-contained 2D side-scrolling ninja action-platformer Android game written in Kotlin using a custom 60 FPS `SurfaceView` / `Canvas` engine with procedural silhouette graphics and synthesized `AudioTrack` sound effects.

## Open & Build in Android Studio

1. Open Android Studio (Koala / Ladybug or newer with JDK 17).
2. Select **File → Open** and choose the `ShadowBladeNinja` folder.
3. Let Gradle sync (downloads AGP 8.7.2, Kotlin 2.0.21, SDK 35 dependencies).
4. Run on an Android device or emulator (API 24+, Landscape fullscreen immersive mode).

## Project Architecture

```
app/src/main/java/com/shadowblade/ninja/
├── MainActivity.kt            # Fullscreen landscape immersive host Activity
├── core/
│   ├── GameState.kt           # Game modes, animation states, enemy/boss enums, upgrades
│   ├── InputState.kt          # Responsive multi-touch virtual control layout & hitboxes
│   ├── SaveManager.kt         # SharedPreferences persistence (levels, scrolls, stars, coins, upgrades)
│   ├── AudioManager.kt        # Procedural SFX synthesizer via AudioTrack (mute toggle)
│   ├── GameEngine.kt          # 60 FPS delta-time loop, combat, hit-stop, shake, camera look-ahead
│   └── GameView.kt            # Hardware-accelerated SurfaceView + RenderThread
├── physics/
│   └── Physics.kt             # AABB/circle-rect collision, coyote time, jump buffer constants
├── entities/
│   ├── Entities.kt            # Platforms, moving gear platforms, spikes, saws, boulders, checkpoints, scrolls, coins, projectiles, VFX
│   ├── Player.kt              # Double-jump, wall-slide/jump, dash-slash with afterimages, shuriken, shadow veil stealth, scarf physics
│   └── Enemy.kt               # Spear Guard, Sword Samurai, Shield Soldier, 2-phase Oni Boss
├── level/
│   └── LevelManager.kt        # 3 handcrafted stages + 1 Oni Sanctum Boss Arena
└── render/
    ├── GameRenderer.kt        # Procedural silhouette & parallax moonlit renderer (sprite-sheet ready)
    └── UIRenderer.kt          # Main Menu, Level Select, Upgrades Forge, HUD, Pause, Level Complete, Game Over
```

## Included Levels
1. **Bamboo Mist** — Forest shrine onboarding, retracting spikes, moving bridge, 3 hidden scrolls.
2. **Crimson Gorge** — Giant rolling boulder chase, shield soldiers, ceiling spikes, 3 hidden scrolls.
3. **Moonlit Peaks** — High-altitude citadel, spinning saw gauntlet, second boulder sprint, 3 hidden scrolls.
4. **Oni Sanctum** — Boss Arena featuring the **2-phase Oni Warlord** (glowing blue aura, sweeping slashes, dash charge, jump slam shockwaves, shadow waves).

## Swapping in PNG Sprite Sheets Later
All visual draw methods are isolated inside `GameRenderer.kt`:
- `drawPlayer(...)`
- `drawEnemy(...)`
- `drawOniBoss(...)`
- `drawScroll(...)`, `drawCoin(...)`, `drawShuriken(...)`

Replace any procedural body draw call with `canvas.drawBitmap(sprite, srcRect, dstRect, paint)` without touching physics, AI, or level logic.
