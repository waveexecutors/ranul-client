# ranuL Client

A free Lunar-style client for **Forge 1.8.9**, written from scratch in Java.

- Glass, rounded UI with a blurred main menu
- **Right Shift** menu: `MODS` in the middle, emotes on the left, cosmetics on the right, and the rest of the screen is the HUD editor (drag to move, scroll to resize)
- 14 modules: FPS, CPS, Keystrokes, Coordinates, Armor Status, Potion Status, Ping, Speed, Clock, Server, Toggle Sprint, Zoom (C), Fullbright, FPS Boost
- Emote wheel (B): Spin, Bounce, Flip, Dance, Bow, Wobble, Helicopter, Levitate
- Original cosmetics (animated bandana, halo, orbiting moon, wings)
- **ranuL+**: free nametag with a colour-changeable logo badge
- **Disable all** button in the Locker: turns off every cosmetic, cape, bandana and ranuL+ badge (yours and other users') until you turn them back on

Emotes, cosmetics and the nametag are client-side and shown on your own player only (there is no server).
OptiFine is not bundled (it is not redistributable) but runs next to this mod.

## Build
`gradle build` with JDK 8 and Gradle 7.6. The jar lands in `build/libs/`. GitHub Actions builds it on every push; push a `v*` tag to publish a release.

## Custom capes
Drop cape PNGs (OptiFine 22x17 or vanilla 64x32 layout) into `.minecraft/ranul/capes/`, then pick one in the Locker > Capes tab.
