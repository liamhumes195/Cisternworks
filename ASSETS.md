# Asset notes

The source for the original block models, item sprites, fluid and tile textures, plumber overlay, recipes and two Ponder structure templates is `tools/resources.py`. Base tiles are 16×16. Animated textures contain multiple frames and the flowing fluid uses a 32×32 frame to support rotation.

The original Desktop archive `1.21.1-Template.zip` was absent during development. The workspace's preserved imports from that template were consulted for reference only, using their 16×16 dimensions and average colors. Their recorded source SHA-256 is `71a64a31a40846cdc3ab6562ae35af5d2d9e015e3335d51d01044364bd977b47`. No Minecraft PNG or vanilla structure file was copied into the distribution. The game resolves its own models, sound events and village structures at runtime. The flush sequence uses five timed vanilla sound events. The separate generated sound take could not be saved and is excluded.

The 512×512 Cisternworks icon in `src/main/resources/logo.png` is original AI-generated artwork created for this project with OpenAI image generation and scaled with FFmpeg. Screenshots are from a Minecraft development client with Create and JEI. Test structures and captures are excluded from the mod JAR.

The Gradle 9.2.1 wrapper uses the [Gradle license](https://github.com/gradle/gradle/blob/v9.2.1/LICENSE). Minecraft, Create, JEI and NeoForge are independent dependencies under their respective terms. No third-party mod binaries are bundled.
