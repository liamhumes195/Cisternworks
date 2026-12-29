# Cisternworks 1.0.0

A Minecraft Java Edition plumbing mod by **TheMostGotedMCPlayer**.

## Install

1. Back up your world. Use Minecraft Java 1.21.1 with a 64-bit Java 21 runtime and [NeoForge 21.1.259](https://maven.neoforged.net/releases/net/neoforged/neoforge/21.1.259/).
2. Install [Create 6.0.10 for NeoForge 1.21.1](https://www.curseforge.com/minecraft/mc-mods/create/files/all?version=1.21.1). Use the complete distribution JAR with Ponder, Flywheel and Registrate included.
3. Put `cisternworks-neoforge-1.21.1-1.0.0.jar` in the same instance's `mods` folder. On multiplayer, install matching Cisternworks, Create and NeoForge versions on the server and every client.
4. [JEI](https://www.curseforge.com/minecraft/mc-mods/jei) is optional for playing. The development client uses JEI 19.27.0.336. Search for Cisternworks in Creative or JEI. Use the tooltip's Ponder key on a toilet or treatment machine.

The declared ranges allow NeoForge 21.1.259 or later within 21.1 and Create 6.0.10 or later within 6.x. Stay on the tested versions when reproducing an issue.

## Build a working line

| Block | Supply | Extraction | Use |
| --- | --- | --- | --- |
| Toilet or urinal | Water through rear or top | Sewage below | Empty hand to use, click again to flush a toilet. Sneak-click for a direct flush. |
| Sink or shower | Water through rear or top | Wastewater below | Toggle by hand. Uses 25 mB every five game ticks. |
| Bathtub | Water through rear or top | Wastewater below | Fill at least 1,000 mB, sit and soak. Sneak-click to drain a bucket. |
| Septic tank | Sewage on any side | Sewage on any side | Holds 32 buckets. |
| Water filter | Sewage through rear or top | Water through front or bottom | 1,000 mB yields 750 mB and a turd. |
| Sewage treatment machine | Sewage through rear or top | Water through front or bottom | 1,000 mB yields 1,000 mB and one fertilizer. |

Use one powered Create mechanical pump pointing into the water supply port and another pointing away from the waste outlet. Keep the two lines separate. Put a Create tank or septic tank on the waste line and pipe it to treatment. Collect the solids by right-clicking or with a hopper. Empty a full output before processing can continue. Use a water bucket to supply a fixture manually, or an empty bucket to collect 1,000 mB of output.

Porcelain and gold use 250 mB per flush. Industrial toilets and urinals use 125 mB. Stock a holder within two blocks with toilet paper or carry rolls in your inventory. Without paper the bowl soils twice as quickly. Brush a dirty bowl and use the plunger to clear a clog. A blocked flush can spill a full bucket of stored sewage onto open ground in front. Check volumes and dirt with a plumbing wrench. Craft solid waste with seeds and bone meal to make fertilizer.

## Privacy and maintenance

Place a stall door facing into the room. From inside, sneak-right-click with an empty hand to lock and repeat to unlock. An empty hand opens an unlocked door. A nearby indicator turns red on occupancy. A manhole opens with an empty-hand click. The underground gallery has ladder access. The treatment machine is the plumber's job site.

Village upgrades run during new terrain generation. They check vanilla village structure references, locate beds and look for a suitable exterior wall with enough room for an attached bathroom. Terrain, other structures and chunk boundaries can prevent placement. No scan or building pass runs over previously generated chunks.

The village center gets at most one tower, where a clear site exists. Underground Create pipes connect basement cisterns to the shared gravity supply. A slow well supplies homes when no route is available. Cisternworks transfers water along verified pipe paths for generated mains. Household waste drains by gravity to a local treatment unit. The separate powered pump setup above is for player-built lines. A full output or byproduct slot pauses treatment.

The common configuration is in `config/cisternworks-common.toml`. Village generation, house additions, utility site chance, villager visits, visit interval and clog probability are adjustable. Optional player reminders are off by default. The server controls gameplay. Restart after editing.

Operators with permission level 2 can use `/cisternworks status` and `/cisternworks visit`. Aim at a toilet for `/cisternworks clog`, `/cisternworks repair` or `/cisternworks refill`.

## Build from source

Use a [Java 21 JDK](https://docs.neoforged.net/docs/1.21.1/gettingstarted/). The Gradle 9.2.1 wrapper is included. The source archive excludes third-party mod binaries. Place the unmodified release files `create-1.21.1-6.0.10.jar` and `jei-1.21.1-neoforge-19.27.0.336.jar` in `libs/` or set `-PcreateJar=...` and `-PjeiJar=...`. Both are needed to compile. The first build needs network access to resolve Gradle and NeoForge.

```powershell
.\gradlew.bat build
.\gradlew.bat runGameTestServer
.\gradlew.bat runPreview -PwithJei
```

On Unix use `sh gradlew`. The installable JAR is in `build/libs/`. The preview creates a disposable, single-biome plains world in `run-preview` and writes actual Minecraft screenshots to `dist/screenshots`. It changes the camera in that test client. The test and capture classes do not ship in the release JAR. Generated resource files are included. For optional regeneration, use Python 3.11+ with Pillow and run `python tools/resources.py`.
