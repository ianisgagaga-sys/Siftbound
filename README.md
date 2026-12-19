# Siftbound — Minecraft 1.21.11

This source project contains two separate builds:

- `paper/`: Paper server plugin. It owns the Siftbound marker, item application, death recovery, and pending-item persistence.
- `fabric/`: Fabric **client-only** companion mod. It adds a tooltip hint to items whose visible lore contains `Siftbound`.

## Build

Use Java 21 and Gradle 8.14 or newer. From this folder, run `build.bat` on Windows or `./build.sh` on Linux/macOS. The two JARs are produced separately:

- `paper/build/libs/` — install this JAR on the Paper server.
- `fabric/build/libs/` — install this JAR in the Fabric client's `mods` folder, together with Fabric Loader and Fabric API for Minecraft 1.21.11.

## Paper plugin

Commands (OP by default):

- `/siftbound book` gives a Siftbound Tome. Hold the item to enchant in one hand and right-click with the Tome in the other hand.
- `/siftbound apply` applies Siftbound directly to the item in your main hand.
- `/siftbound help` lists commands.

Protected items are removed from the death drops and restored after respawn. Their original ItemStack metadata and durability are retained. If the inventory is full, the item is dropped at the respawn location rather than deleted. Pending recoveries are saved in `plugins/Siftbound/pending.yml` and can be restored after a reconnect.

## Fabric client mod

The Fabric mod is optional and cosmetic. It recognizes the Siftbound lore line and adds a tooltip explanation. The server plugin remains authoritative, so players without the client mod still receive the item protection.

## Architecture note

For Paper compatibility, Siftbound is represented server-side by a persistent-data marker plus visible lore, rather than a vanilla registry enchantment. This allows it to be applied to arbitrary item types without requiring every player to install the client mod. `/siftbound apply` works on any non-air item; the Tome applies to the item held in the other hand.

## Build status

This is the source project, not precompiled JARs. The build environment used to prepare it did not have Gradle or network access, so the Gradle builds could not be run here. Build the two JARs locally with the commands above before installing them on a live server.
