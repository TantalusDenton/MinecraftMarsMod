# Biomod

A Minecraft Forge 1.20.1 mod where the blocks are living cells. They respire, photosynthesise, digest, clot, fire, divide and fight infection, and you can walk around inside a body or inside a single cell.

![Red cells drifting in a blood vessel](docs/images/14-body-world.png)

- **[Player guide](docs/GUIDE.md)**: install, first hour in Survival, every cell, mining, crafting and building.
- **[Make your own microscopic world](docs/MAKE_YOUR_OWN_WORLD.md)**: build cells and organs by hand, or write a whole organism world as a datapack.
- **[What is accurate and what is simplified](docs/SCIENCE.md)**.

## Requirements

| | |
| --- | --- |
| Minecraft Java Edition | 1.20.1 |
| Forge | 47.4.10 (tested) |
| Java | 17 |
| Elementarium | exactly 1.0.1, [CurseForge file 8434005](https://www.curseforge.com/minecraft/mc-mods/elementarium/files/8434005), mod id `ptmaterials` |

Put both jars in the `mods` folder. Biomod is separate from MarsModTerra and does not need it.

## Build and test

Run from the repository root. Biomod is its own Gradle project.

| Task | Command (Windows) |
| --- | --- |
| Build the jar into `biomod/build/libs` | `./gradlew.bat -p biomod build` |
| Automated game tests | `./gradlew.bat -p biomod runGameTestServer` |
| Play a development build | `./gradlew.bat -p biomod runClient` |
| Retake the guide's screenshots | `./gradlew.bat -p biomod runClient -PtutorialCapture` |
| Retake only some | add `-Pscenes=09,19` |

Textures and JSON are generated and committed. Edit `scripts/generate_textures.py` or `scripts/generate_data.py` and run it, rather than editing the JSON: the data script deletes and rewrites its output folders. `scripts/check_progression.py` checks that Survival can reach every item.
