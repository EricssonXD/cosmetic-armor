# Cosmetic Armor

Server-side Fabric mod that adds cosmetic armor wardrobes without requiring a
client mod or resource pack.

## Wardrobe

- `/wardrobe` opens a vanilla `GENERIC_9x3` chest-style menu.
- `/wardrobe save <1-18>` copies the currently worn vanilla armor into a set.
- `/wardrobe clear <1-18>` removes a saved cosmetic copy.
- `/wardrobe off` disables the active cosmetic set.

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
manually in a two-client test after U1; no resource pack is required.

## License

This template is available under the CC0 license. Feel free to learn from it
and incorporate it in your own projects.
