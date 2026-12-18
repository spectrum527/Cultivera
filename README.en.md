<h1><img src="assets/brand/icon.png" width="56" height="56" align="absmiddle" alt=""> Cultivera (农厨纪元)</h1>

[简体中文](README.md) · **English**

![Cultivera (农厨纪元) project cover](assets/brand/cover.png)

> `main` tracks 4.x, and `Legacy` retains 3.9.9. Keep your original world and upgrade only a copy on the same Minecraft and loader versions. Machinera 4.0.0 [backs up and migrates the copy](https://github.com/spectrum527/Machinera/blob/v4.0.0/tools/migration/README.md) on first opening a 3.2.5 or 3.9.9 save.

Cultivera (`cvera`) is the farming, food-processing, and brewing addon of the Era tech mod ecosystem, connecting crop cultivation, automated cooking, and barrel aging to Machinera's FE power grid and pipes. Version `4.1.0` includes five crops, nine machines, and food containers in the base mod, expanding to fourteen machines when Farmer's Delight is installed.

## Gallery

The machine wall shows all fourteen machines available when paired with Farmer's Delight. Click an image to view it at full size.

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

Install matching builds of Cultivera and Machinera 4.x on both the client and the dedicated server. Farmer's Delight is optional; keep optional mod selections and versions identical on both sides in multiplayer. SHA-256 checksums for build dependencies are recorded in [gradle/dependencies.properties](gradle/dependencies.properties).

| Target | Java | Loader | Farmer's Delight (optional) |
| --- | ---: | --- | --- |
| Forge 1.19.2 | 17 | 43.5.0 | [1.2.4](https://www.curseforge.com/minecraft/mc-mods/farmers-delight/files/5051241) |
| Forge 1.20.1 | 17 | 47.4.28 | [1.3.4](https://www.curseforge.com/minecraft/mc-mods/farmers-delight/files/8765179) |
| NeoForge 1.21.1 | 21 | 21.1.265 | [1.3.4](https://www.curseforge.com/minecraft/mc-mods/farmers-delight/files/8765184) |
| NeoForge 26.1.2 | 25 | 26.1.2.128 | Not yet integrated |
| NeoForge 26.2 | 25 | 26.2.0.95 | Not yet integrated |

Without Farmer's Delight, crop farming, organic cultivation, recyclable canning, juicing, sauces, porridge cooking, and fruit or grain brewing work standalone. Installing Farmer's Delight enables the Soil Enricher, Kitchen Base, Electric Pot, Electric Board, Electric Skillet, rice wine, and integrated dishes.

All five targets support JEI, EMI ([EMI Port Forward](https://modrinth.com/mod/TfSvU3a3) on 26.x), Curios, Jade, The One Probe, WTHIT (with matching Bad Packets), Wikiera, and Ecolera. Back up your world and check stored items before adding or removing optional food mods; see [docs/optional.md](docs/optional.md) for details.

## Core features

1. Crops and organic cultivation: Adds grapes, hops, corn, sorghum, and flax, alongside the Organic Chamber for continuous powered crop production using water and optional fertilizer slurry.
2. Beverages, sauces, and canning: Includes the Juicer, Food Processor, Porridge Cooker, and Can Shaper, with recyclable food cans, bottled drinks, and high-capacity dining bottles compatible with Machinera canning machines and fluid pipes.
3. Brewing and ethanol rectification: Ages drinks across three quality grades in wooden and iron barrels, and distills brewed beverages into Machinera ethanol (`mhera:ethanol`) in the Rectifier.
4. Automated kitchen appliances (with Farmer's Delight): Mounts the Electric Pot, Electric Board, or Electric Skillet on a powered Kitchen Base for recipe presets, free-slot cooking, and automated ingredient and tableware routing.

[Addon development and datapacks](docs/catalog.md) · [Optional integrations and save safety](docs/optional.md) · [Testing guide](docs/testing.md)

## Build and test

Building uses the included Gradle 9.2.1 wrapper and ModDevGradle 2.0.148 with JDK 17, 21, and 25 plus Python 3.9+ (running Gradle itself on JDK 21 is recommended). Shared domain logic in `src/common` targets pure Java 17, and art and sound assets are tracked in the repository.

1. Build all five Machinera 4.1.0 targets (including Forge reobfuscation) in the neighboring `Machinera` checkout so the setup script can verify their SHA-256 checksums.
2. Run the setup and build commands below from the repository root. For the three 1.x targets, the setup script downloads Farmer's Delight compile dependencies into `.deps/` (or reads a local cache via `--farmer-dir <path>`); Wikiera common interfaces resolve from the neighboring `WikiEra` checkout or `-Pwikiera_common_jar`.

```bash
python3 tools/setup_dependencies.py --machinera ../Machinera
./gradlew spotlessApply check
./gradlew build :forge:1.19.2:reobfJar :forge:1.20.1:reobfJar
python3 tools/test_packaged.py 1.20.1 --inspect
```

Release artifacts are written under `src/<loader>/<mc_version>/build/libs/` (use the `reobfJar` outputs for Forge). To regenerate sound effects or procedural textures, run `python3 tools/generate_sounds.py` (requires FFmpeg with `libvorbis`) or `python3 tools/generate_assets.py` (requires Pillow).

Run the commands below for local development or automated tests (see [docs/testing.md](docs/testing.md) for full server and optional-mod verification).

```bash
./gradlew :forge:1.20.1:runClient
./gradlew :forge:1.20.1:runServer
python3 tools/test_machines.py --standalone
python3 tools/test_machines.py
```

## License and notice

- Source code is licensed under `LGPL-3.0-only` (see [LICENSE](LICENSE)).
- Original artwork and audio are licensed under `CC BY-SA 4.0` (see [LICENSE-ASSETS](LICENSE-ASSETS) and [assets/SOURCES.md](assets/SOURCES.md)).
- Attribution and project notices are listed in [NOTICE.md](NOTICE.md).
