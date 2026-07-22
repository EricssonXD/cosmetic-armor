# Cosmetic Armor

Server-side Fabric mod that adds cosmetic armor wardrobes without requiring a
client mod or resource pack.

## Wardrobe

- `/wardrobe` opens a vanilla `GENERIC_9x3` chest-style menu.
- `/wardrobe save <1-18>` copies the currently worn vanilla armor into a set.
- `/wardrobe clear <1-18>` removes a saved cosmetic copy.
- `/wardrobe off` disables the active cosmetic set while preserving its visibility choices.

Each active set has independent helmet, chestplate, leggings, and boots visibility controls in the bottom row of the wardrobe. Green means shown: a saved cosmetic piece renders when present, otherwise the real armor is used as a fallback. Red means hidden: that piece is sent as empty equipment and the player's skin is shown. These choices persist per set across reconnects, lifecycle events, and server restarts. Clearing a set resets its choices to shown; saving over a set preserves them. Real armor and inventory remain authoritative and unchanged.

The wardrobe has 18 fixed sets. Saved items are visual copies: real armor stays
in the player's armor slots and continues to provide protection, enchantments,
durability, and gameplay effects. Cosmetic rendering uses vanilla equipment
packets, so vanilla clients can connect. The first version only supports
vanilla humanoid armor items.

## Development

Requires Minecraft 26.2, Fabric Loader 0.19.3+, Fabric API 0.155.2+26.2, and
Java 25.

```sh
./gradlew build
./gradlew runGameTest
```

The wardrobe screen is a generic chest menu rather than a client-registered
custom screen. Self-view behavior for fake equipment packets should be checked
manually in first- and third-person during a two-client test; no resource pack is required.

## License

This template is available under the CC0 license. Feel free to learn from it
and incorporate it in your own projects.
