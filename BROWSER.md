# ShulkerManifest

Turn a Minecraft material list into exact shulker slot assignments and trips. Read Litematica-style text, change stack sizes and save packing progress offline.

**[Download the ZIP](https://github.com/PlutoClient/ShulkerManifest/archive/refs/heads/main.zip)** · [Report a problem](https://github.com/PlutoClient/ShulkerManifest/issues)

Extract the entire folder, then open **index.html** in a current desktop Chrome, Edge or Firefox. Keep **engine.js** beside it. The demo loads automatically. No server, game installation, sign-in or network connection is required. This is a companion tool, so it stays outside your mods folder.

## From material list to labelled boxes

Paste an English Litematica-style pipe table or import single-line CSV/TSV records. A two-column list without headers is interpreted as item and total. You can also specify headers as in the demo.

```csv
Item,Total,Missing,Available,Stack
Stone,4020,2000,272,64
Oak Sign,31,31,0,16
Water Bucket,3,2,0,1
```

Choose the whole build, unplaced blocks, or the shortfall after available inventory. **Build manifest** fills 27 slots per box in list order. Consecutive equal stacks appear as ranges. CSV expands every slot. Check a box to mark it packed, save JSON, then re-import that JSON to continue.

The default stack limit is 64. Set the Stack column for exceptions. Item names are plain labels, so give different component variants distinct names. No recipe expansion, nested shulkers or direct binary .litematic reading. Input is limited to 500 distinct items and 1,000 boxes. In-memory progress clears when you close the page unless you export it.

[Background on Litematica material exports](https://github.com/maruohon/litematica/issues/305)

## Development

The calculations live in `engine.js`. The page contains the interface and local export logic. Run the tests with Node.js 22 or newer from the extracted folder.

```sh
node --test test.cjs
```

When reporting a bug, include your browser, the steps and a small synthetic example. Keep private world data and third-party assets out of issues. Pull requests with a regression test are welcome.

MIT licensed. Independent project, unaffiliated with Mojang or Microsoft.
