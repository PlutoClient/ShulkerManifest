# ShulkerManifest · Fabric

**[Download ShulkerManifest-1.0.0+mc1.21.1.jar](https://github.com/PlutoClient/ShulkerManifest/raw/refs/heads/main/downloads/ShulkerManifest-1.0.0+mc1.21.1.jar)** · [Report a bug](https://github.com/PlutoClient/ShulkerManifest/issues) · [Original browser edition](BROWSER.md)

Client-side mod for **Minecraft Java Edition 1.21.1**, Java 21. Install [Fabric Loader](https://fabricmc.net/use/installer/) 0.16.14 or newer, then place this JAR and [Fabric API 0.116.5 for 1.21.1](https://maven.fabricmc.net/net/fabricmc/fabric-api/fabric-api/0.116.5+1.21.1/fabric-api-0.116.5+1.21.1.jar) in your instance's `mods` directory. Launch the Fabric profile. No installation on the server is needed.

In a world, type **`/shulkermanifest`** in chat or assign **Open ShulkerManifest** in Options → Controls → Key Binds → Miscellaneous. The shortcut starts unbound. The slash command is registered on the client. Use the wheel or arrow buttons to scroll. **Folder** opens the local `shulkermanifest/` directory under the instance root, where exports are written with unique filenames.

![ShulkerManifest screen in Minecraft Java 1.21.1](preview.png)

## Using the mod

Convert a build list to shulker slots, include supplies in your main inventory and mark boxes as packed.

1. Drop an English Litematica-style material list (pipe table), TXT, TSV or CSV on the open screen. Or type `Stone,1729,64` and click **Add**. Reusing a material name replaces that row. A single number sets boxes per trip, from 1 to 36.
2. **Mode** cycles shortfall (missing minus available), missing and total. **Inventory** recounts available supplies by exact localized item name or registry ID using the player's 36 main slots. Use a single naming style per item. This ignores nested items, equipment and component differences.
3. Click any row in a box to toggle its packed state. **Save plan** writes a native TXT checklist. Drop it to resume. **Slots CSV** exports one row per slot. Save before rebuilding, recounting, changing modes or importing, as those actions reset checks.

```csv
Item,Total,Missing,Available,Stack
Stone,4200,4050,200,64
Oak Sign,97,97,15,16
Water Bucket,4,4,0,1
```

Stack defaults to 64. Set it explicitly for nonstandard materials. Use plain material lists, not binary .litematic files or browser JSON. One line per unique item, at most 500 names and 1,000 boxes. The planner never moves items.

## Verification and development

SHA-256 of the prebuilt mod:

```text
b3fc639cda0133b5d5496940ee004e959d1692e3b5482fedbd6d60ea38d082e9
```

The published JAR was compiled with Java 21 and remapped from Yarn names to Fabric intermediary with Tiny Remapper. The repository also includes a Loom build for development. With JDK 21 and Gradle 8.12, run `gradle build` for the remapped JAR under `build/libs` and `gradle runClient` for a development client. Use the regular JAR, not the sources archive.

Run the Java checks independently from the repository root with a JDK:
```sh
javac -encoding UTF-8 -d build/checks src/main/java/dev/plutoclient/shulkermanifest/Core.java src/test/java/dev/plutoclient/shulkermanifest/Checks.java
java -ea -cp build/checks dev.plutoclient.shulkermanifest.Checks
```

This independent community mod is MIT licensed. It is not affiliated with Mojang or Microsoft. Keep private world data and third-party assets out of bug reports.
