# Cisternworks 1.0.0 verification

TheMostGotedMCPlayer • Minecraft Java 1.21.1 • NeoForge 21.1.259 • Java 21 • Create 6.0.10

## Server

The Gradle build completed. The NeoForge GameTest server reported **all 16 required tests passed** on December 29, 2026. The run used the dedicated server launch path. Test code is in `src/gameTest` and is excluded from the JAR.

| Test area | What was checked |
| --- | --- |
| Toilet variants | Dry flush rejection, port separation, mounting, water cost, sewage output. Porcelain and gold yielded 250 mB. Industrial yielded 125 mB. |
| Mechanical pumping | Two real Create mechanical pumps with powered cogwheels, Create pipes and tanks. One filled a porcelain toilet with 1,000 mB. Four flushes produced 1,000 mB of sewage. The second pump moved all 1,000 mB into a Create tank at 16 RPM. The pumps used creative motors as the power source in the test rig. |
| Treatment | In a separate powered line, four porcelain flushes supplied 1,000 mB of sewage to the treatment machine. The outlet pump delivered 1,000 mB of clean water into a Create tank. One fertilizer remained in the machine. The basic filter yielded 750 mB water and one turd. |
| Villager visits | Navigation, seat mount, closed and locked door, flush, dismount and repair by a plumber. A separate test exercised the automatic scheduler with two queued villagers. |
| Village templates | Loaded the actual vanilla small_house_1 template in each of the five styles, fitted an annex and checked encased wall and floor pipes, water delivery, sewer drainage and fertilizer. Checked the utility building's obstruction test, both manholes and four ladder blocks under each. |
| Upkeep | Overflow with and without obstructions, plunger, brush, paper, saved tank contents, exclusion of stored resources from schematic data. |
| Survival and multiplayer simulation | Two simultaneous server players joined over NeoForge test connections backed by local Netty channels. Tested lock exclusion, bucket consumption, single occupancy and flushing on all three variants. The extra fixture test used a survival mock player to check septic bucket transfer, a urinal, a bathtub, soap, a hand dryer, a sink and a shower. A second survival test checked unlocking and manhole clearance. |

## Client and field checks

A Minecraft client with Create and JEI 19.27.0.336 loaded the mod. Survival right-click interactions mounted the player and flushed 250 mB, leaving 3,750 mB of the original 4,000 mB. The client disconnected from its local integrated server cleanly. Ponder scenes registered. The screenshot gallery includes a staged fixture display, a villager using the toilet in the test cottage, a sewer gallery, and Minecraft-generated terrain.

The natural village survey used seed 12345 with ordinary overworld noise and a fixed plains biome. The test harness located the village near X 1952, Z 656 and read the generated plumbing. It did not construct this village. The central tower tank was at 1964, 74, 668. Five upgraded vanilla houses received water from that one tank. The final meter readings from the completed survey are below. A household treatment unit produced one fertilizer from four flushes.

| Bathroom grate (X, Y, Z) | Pipe blocks | Metered water from tower |
| --- | ---: | ---: |
| 1996, 71, 669 | 82 | 12,000 mB |
| 2013, 69, 667 | 95 | 12,000 mB |
| 1914, 70, 680 | 112 | 7,000 mB |
| 1991, 71, 678 | 100 | 12,000 mB |
| 2009, 69, 680 | 114 | 12,000 mB |

The separate utility cottage initially used its fallback well. After moving a lantern and encasing the riser, a second client run traced a continuous 115-block path to the tower and confirmed all five house routes. The client shut down before that sixth meter could be read. The house meter readings above are from the prior run. A route alone does not prove water delivery.

The village overview was captured in the generated village on the same seed during development. The villager, manhole, fixtures and sewer gallery shots are from the separate in-game test site. The villager was prompted to visit by the test harness. Independent server tests exercised automatic visit scheduling, queuing and repairs.

### Reproducing the tests

Run the commands in the build section of README.md. The development runs load compiled project sources. The distribution JAR was inspected independently for metadata, class and resource integrity. Loading that JAR in a separate production launcher profile has not been verified. The automated survey synchronously loads 49 chunks in a disposable test world, which temporarily stalled the integrated server. This survey is excluded from the mod JAR. No large-village benchmark was performed.

## Release limits

- Multiplayer testing used two embedded server connections. A remote client/server pair over the internet, third-party modpacks and long-duration stress testing remain unverified.
- Only plains was surveyed as naturally generated terrain. The other four styles were exercised with vanilla templates in the server tests. Village generation is conditional. The mod leaves old chunks alone and skips unsafe sites. A tower needs an unobstructed central site. Homes without a loaded route use a backup well.
- Generated villages use a gravity transfer routine and local treatment. Player-built, mechanically powered networks use Create's own fluid transport. The pump test is independent of the gravity transfer test.
- The flush uses a sequence of in-game sound events. No new recorded audio file is bundled. Optional player needs are reminders. English is the included language.
- Full schematic export and Schematicannon rebuild, Ponder playback, all accessory interactions, trades and recipe permutations, and every combination of compatible dependency versions have not been exhaustively tested.
- No publication or name reservation has occurred. On December 29, 2026, [CurseForge's public Minecraft mod search](https://www.curseforge.com/minecraft/search?class=mc-mods&page=1&pageSize=20&sortBy=relevancy&search=Cisternworks) showed six related projects, with no exact title match. This cannot guarantee that the submission system will accept a specific name or URL.

## Selected test log lines

### NeoForge GameTest server

```text
CW two simultaneous embedded survival sessions passed with 2 connected
CW variant PORCELAIN_TOILET sewage mB 250
CW variant GOLDEN_TOILET sewage mB 250
CW variant INDUSTRIAL_TOILET sewage mB 125
CW villager sat, locked, flushed and dismounted
CW plumber repaired
CW Create pumps delivered 1000 cisternworks:sewage at -16.0 rpm
CW AI scheduler repaired clog and queued two visits
CW pump and treat 1000 -> 0/0 -> 0 minecraft:empty
CW pump and treat 816 -> 184/0 -> 0 minecraft:empty
CW pump and treat 176 -> 824/0 -> 0 minecraft:empty
CW pump and treat 0 -> 0/1000 -> 0 minecraft:empty
CW pump and treat 0 -> 0/392 -> 608 minecraft:water
CW powered sewage to treatment to Create tank: 1000 mB water and 1 fertilizer
CW survival fixtures: septic bucket, urinal, bath, soap, dryer, sink, shower passed
[14:52:58] [Server thread/INFO] [minecraft/GameTestServer]: All 16 required tests passed :)
BUILD SUCCESSFUL in 55s
```

### Completed survey

```text
CW survival client click SUCCESS
CW survival client mounted=true
CW survival client click SUCCESS
CW survival client sewage=250 seated=false water=3750
CW central tower BlockPos{x=1964, y=74, z=668}
CW natural house BlockPos{x=2010, y=70, z=681} available water=1500 waste=0
CW natural house flushed mB 1000
CW gravity connection BlockPos{x=1913, y=68, z=644} mB from tower 0 path none
CW gravity connection BlockPos{x=1996, y=71, z=669} mB from tower 12000 path BlockPos{x=1964, y=73, z=668}
CW gravity connection BlockPos{x=2013, y=69, z=667} mB from tower 12000 path BlockPos{x=1964, y=73, z=668}
CW gravity connection BlockPos{x=1914, y=70, z=680} mB from tower 7000 path BlockPos{x=1964, y=73, z=668}
CW gravity connection BlockPos{x=1991, y=71, z=678} mB from tower 12000 path BlockPos{x=1964, y=73, z=668}
CW gravity connection BlockPos{x=2009, y=69, z=680} mB from tower 12000 path BlockPos{x=1964, y=73, z=668}
CW natural treatment solids=1 cisternworks:fertilizer residual sewage=0 clean mB=0
```

### Follow-up route check after the utility cottage fix

```text
CW survey route BlockPos{x=1913, y=68, z=644} start BlockPos{x=1914, y=68, z=643} connection=115
CW survey route BlockPos{x=1996, y=71, z=669} start BlockPos{x=1998, y=68, z=668} connection=82
CW survey route BlockPos{x=2013, y=69, z=667} start BlockPos{x=2015, y=66, z=666} connection=95
CW survey route BlockPos{x=1914, y=70, z=680} start BlockPos{x=1912, y=67, z=681} connection=112
CW survey route BlockPos{x=1991, y=71, z=678} start BlockPos{x=1993, y=68, z=677} connection=100
CW survey route BlockPos{x=2009, y=69, z=680} start BlockPos{x=2010, y=66, z=682} connection=114
```
