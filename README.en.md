<h1><img src="assets/brand/icon.png" width="56" height="56" align="absmiddle" alt=""> Cultivera (农厨纪元)</h1>

[简体中文](README.md) · **English**

![Cultivera (农厨纪元) project cover](assets/brand/cover.png)

> `main` tracks 4.x. Use `Legacy` for 3.9.9. Keep the original world and upgrade a copy on the same Minecraft and loader versions. Machinera 4.0.0 [backs up and migrates the copy](https://github.com/spectrum527/Machinera/blob/v4.0.0/tools/migration/README.md) on first opening a 3.2.5 or 3.9.9 world.

Cultivera (`cvera`) connects crops, automated kitchens and brewing to Machinera’s power grid and pipes. Version **4.0.0** includes five crops, nine machines and their containers in the base mod. Installing Farmer’s Delight enables all fourteen machines.

## Gallery

The machine wall includes every machine available with Farmer’s Delight. Click an image to view it at full size.

<table>
  <tr>
    <td align="center">
      <a href="docs/gallery/01-machine-wall.png"><img src="docs/gallery/01-machine-wall.png" alt="Machine wall: all 14 machines" width="260"></a><br>
      Machine wall: all 14 machines
    </td>
    <td align="center">
      <a href="docs/gallery/en/01-organic-chamber.png"><img src="docs/gallery/en/01-organic-chamber.png" alt="Organic Chamber" width="260"></a><br>
      Organic Chamber
    </td>
    <td align="center">
      <a href="docs/gallery/en/02-electric-pot.png"><img src="docs/gallery/en/02-electric-pot.png" alt="Electric Pot" width="260"></a><br>
      Electric Pot
    </td>
  </tr>
</table>

<details>
<summary>More screenshots</summary>

<table>
  <tr>
    <td align="center">
      <a href="docs/gallery/en/03-juicer.png"><img src="docs/gallery/en/03-juicer.png" alt="Juicer" width="260"></a><br>
      Juicer
    </td>
    <td align="center">
      <a href="docs/gallery/en/04-iron-barrel.png"><img src="docs/gallery/en/04-iron-barrel.png" alt="Iron Barrel" width="260"></a><br>
      Iron Barrel
    </td>
  </tr>
</table>

</details>

## Installation and compatibility

The rectifier now produces Machinera ethanol (`mhera:ethanol`). Yields for each drink are unchanged. Update both mods together and use a Machinera build that includes ethanol. The rectifier converts stored ethanol and pending batches on load. Change the namespace for ethanol, its bucket and its cell to `mhera` in custom recipes.

Install Cultivera and Machinera 4.x on both the client and server. **Farmer’s Delight is optional**; use the same mod choices and versions on both sides in multiplayer. Install only one Machinera file for the target version. The [dependency lock](gradle/dependencies.properties) records SHA-256 checksums.

| Target | Java | Loader | Farmer’s Delight (optional) |
| --- | --- | --- | --- |
| Forge 1.19.2 | 17 | 43.5.0 | [1.2.4](https://www.curseforge.com/minecraft/mc-mods/farmers-delight/files/5051241) |
| Forge 1.20.1 | 17 | 47.4.28 | [1.3.4](https://www.curseforge.com/minecraft/mc-mods/farmers-delight/files/8765179) |
| NeoForge 1.21.1 | 21 | 21.1.265 | [1.3.4](https://www.curseforge.com/minecraft/mc-mods/farmers-delight/files/8765184) |
| NeoForge 26.1.2 | 25 | 26.1.2.128 | Not yet integrated |
| NeoForge 26.2 | 25 | 26.2.0.95 | Not yet integrated |

Without Farmer’s Delight, vanilla shears can be used to craft the Food Processor, and a cauldron to craft the Porridge Cooker. Crops, cultivation, cans, juice, sauces, corn and sorghum porridge, and brewing other than rice wine remain available. Farmer’s Delight restores the original Food Processor and Porridge Cooker ingredients and adds the Soil Enricher, Kitchen Base, Electric Pot, Electric Board, Electric Skillet, and associated ingredients, meals and rice wine. Porridge’s Comfort effect also requires Farmer’s Delight.

All five targets support JEI, EMI, Curios, Jade, The One Probe, WTHIT, Wikiera and Ecolera. The 26.x targets use [EMI Port Forward](https://modrinth.com/mod/TfSvU3a3) and do not yet integrate Farmer’s Delight. Install the matching Bad Packets version alongside WTHIT. See [optional integrations](docs/optional.md) for dependency versions and instructions.

**Back up and inventory your world before changing optional mods.** Removing Farmer’s Delight, 森罗厨房 or 酒馆 can permanently remove their standalone items from ordinary chests. Moving items between chests does not avoid this risk. See [integration and inventory guidance](docs/optional.md).

## From crops to processing

- Find seeds from wild plants or apprentice farmers. Grapes and hops need an adjacent wooden fence after reaching stage 3, or a rope above when Farmer’s Delight is installed. Leave space above corn and sorghum. Flax can be stripped by hand; a knife and cutting board yield an extra fiber with Farmer’s Delight.
- The Organic Chamber keeps its soil and sample. For grapes, each 300-tick cycle uses 250 mB of water and 19,200 FE for a net gain of one bunch. Adding 100 mB of slurry raises the net gain to three bunches and the energy cost to 57,600 FE; water is still consumed.
- Two bunches of grapes make 250 mB of juice. Use Machinera’s fluid canning machine or the canning machine’s bottling mode to fill glass bottles; drinking returns the bottle. A dining bottle holds 8,000 mB of one food fluid and does not consume fluid when hunger is full or the remainder cannot fill both values.
- The Can Shaper presses a tin or iron shell into a recyclable empty can. A Cultivera empty can can hold a golden carrot and is returned after eating. Six Machinera empty tin cans can still make six filled tin cans.
- With Farmer’s Delight, place an Electric Pot, Electric Board or Electric Skillet directly above the Kitchen Base. Choose a recipe in the pot’s right panel. Put 4 tomatoes in one buffer slot and 2 bowls in the container slot to make 2 servings of tomato sauce. Feed ingredients from above, containers from the left and collect meals below the base. The pot waits for enough containers and output space for a full batch. Switch to Free cooking to fill slots individually or transfer recipes from JEI or EMI. This mode holds cooked food until a container arrives.
- Four bunches of grapes and 1,000 mB of water make a batch of red wine. A wooden barrel takes 6,000 ticks per cycle and an iron barrel takes 4,500, for up to three cycles. Quality progresses through Standard, Premium and Reserve; higher quality extends the benefit duration without increasing the amount of wine or power output.

[Add-on development and data packs](docs/catalog.md) · [Optional integrations and save safety](docs/optional.md) · [Testing](docs/testing.md)

## Building

Use the bundled Gradle 9.2.1 wrapper, ModDevGradle 2.0.148, JDK 17, 21 and 25, and Python 3.9 or newer. JDK 21 is recommended for running Gradle. Common logic targets Java 17 and does not depend on the game or a loader. The first build downloads dependencies; registered art and audio are included in the source.

Build all five Machinera 4.0.0 targets, including Forge reobfuscation, in the adjacent checkout. The setup script verifies each local JAR against its SHA-256 lock. The three 1.x targets require the Farmer’s Delight development dependency to compile the optional kitchen integration; use `--farmer-dir /path/to/jars` to supply existing files. The 26.x targets do not require it. Dependencies are stored in the Git-ignored `.deps/` directory. The build remaps Forge dependencies for development and does not embed other mods. The Wikiera interface defaults to the neighboring WikiEra repository; it can instead be supplied via `-Pwikiera_common_jar=/path/to/common-4.0.0.jar` or `.deps/wikiera-common-4.0.0.jar`.

```bash
python3 tools/setup_dependencies.py --machinera ../Machinera
./gradlew spotlessApply
./gradlew check
./gradlew build :forge:1.19.2:reobfJar :forge:1.20.1:reobfJar
python3 tools/test_packaged.py 1.20.1 --inspect
```

Output files are under `src/<loader>/<game version>/build/libs/`; use the Forge artifacts produced by `reobfJar`. Data can be generated with `./gradlew generateCatalog :forge:1.20.1:generateResources`. To regenerate audio or art, run `python3 tools/generate_sounds.py` (FFmpeg with libvorbis, optionally selected with `FFMPEG`) or `python3 tools/generate_assets.py` (Pillow). Original bottle art is stored in the game resources and retained by the generator.

## Running and testing

```bash
./gradlew :forge:1.20.1:runClient
./gradlew :forge:1.20.1:runServer
./gradlew -Pcvera.qa=true :forge:1.20.1:runGameTestServer
./gradlew -Pcvera.qa=true :forge:1.19.2:runGameTestServer
./gradlew -Pcvera.qa=true :neoforge:1.21.1:runGameTestServer
python3 tools/test_machines.py --standalone
python3 tools/test_machines.py --standalone --client
python3 tools/test_machines.py
python3 tools/test_machines.py --client --mc 1.20.1 --language zh_cn
```

Replace the platform and version prefix for another target, for example `:neoforge:26.2:runClient`. The three 1.x development environments enable the kitchen integration by default; add `-Pcvera.omit=farmersdelight` to run without Farmer’s Delight. Use `tools/test_machines.py --standalone` to retest base gameplay on all five targets in fresh temporary directories. Builds with test hooks must not be packaged. See [testing](docs/testing.md) for optional combinations, packaged dedicated servers and interface checks.

## License

[Source code](LICENSE) is licensed under LGPL-3.0-only. [Original art and audio](LICENSE-ASSETS) are licensed under CC BY-SA 4.0. See the [attribution ledger](assets/SOURCES.md) and [notice](NOTICE.md).
