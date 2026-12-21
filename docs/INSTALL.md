# Install MarsModTerra 1.1.0 — Survival Research

## Required versions

| Component | Required/tested version |
| --- | --- |
| Minecraft Java Edition | **1.20.1** |
| Mod loader | **Forge 47.4.10** tested; this is not Fabric or NeoForge |
| Java runtime | **Java 17** |
| MarsModTerra | **1.1.0**, file `marsmodterra-1.1.0.jar` |
| Elementarium | **1.0.1**, legacy filename **`ptmaterials-1.0.1.jar`**, CurseForge file **8434005** |

This release pins Elementarium **exactly to 1.0.1**. Its mod ID is `ptmaterials`.
Do not install Elementarium's Minecraft 1.21.1 build with this Minecraft 1.20.1
addon. Elementarium remains a separate dependency and is not bundled into our jar.

## Download and play

1. Install Minecraft Java 1.20.1 and the
   [Forge 1.20.1 installer](https://files.minecraftforge.net/net/minecraftforge/forge/index_1.20.1.html).
   Choose 47.4.10 from the version list for the tested setup.
2. Start that Forge launcher profile once, then close the game.
3. Download **`marsmodterra-1.1.0.jar`** from the
   [GitHub release](https://github.com/TantalusDenton/MinecraftMarsMod/releases/tag/v1.1.0).
4. Download **`ptmaterials-1.0.1.jar`** from the
   [required Elementarium file](https://www.curseforge.com/minecraft/mc-mods/elementarium/files/8434005).
5. Put both jars in that launcher instance's `mods` directory. Keep them as jars;
   do not unzip them. Remove duplicate older MarsModTerra/Elementarium jars.
6. Launch the **Forge 1.20.1** profile using Java 17. Confirm both mods loaded.
7. Start a normal **Survival** world for vanilla resource progression, then follow
   [the Survival research guide](https://github.com/TantalusDenton/MinecraftMarsMod/blob/v1.1.0/docs/SURVIVAL.md). No commands or Creative items are
   needed to obtain the expansion's materials and operate its instruments.

The Mars preset remains intentionally lifeless, so a Mars-only starting world
needs your chosen starting supplies. Survival production does not add plants,
animals or water to natural Mars terrain. Back up existing saves before updating;
new world-generation features require new chunks.

## Dedicated server

Install the matching Forge 1.20.1 server and put the **same two mod versions** in
its `mods` directory. Clients connecting to it also need both mods. Start the
server with Java 17 using Forge's generated launch scripts. Keep default safe
matter settings unless you deliberately want optional antimatter damage.

JEI/REI, KubeJS and CraftTweaker are not required. Other compatible Forge mods
may provide FE cables; redstone fueling works without an energy-network mod.

## Checksums and source

The release includes `SHA256SUMS.txt` for the built mod jar and this installation
file. On Windows, compare `Get-FileHash -Algorithm SHA256 <downloaded-file>`
with the corresponding checksum. On Linux/macOS use the system SHA-256 tool.

The release jar is built/reobfuscated by the project's Gradle build, not the
source archive. GitHub's automatic source zip is for development and does not go
in the `mods` directory.

From source, select Java 17 and run:

    ./gradlew.bat build runGameTestServer

The jar appears under `build/libs/`. The player
[tutorial](https://github.com/TantalusDenton/MinecraftMarsMod/blob/v1.1.0/docs/TUTORIAL.md) includes in-game screenshots and instrument controls.
