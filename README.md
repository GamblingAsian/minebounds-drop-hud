# MineBounds Drop HUD (Minecraft 26.4.1, Fabric)

Lists the custom drops of the mob you killed before you pick them up: rarest first, with how many there are and how
far away the nearest one is.

## Get the jar

Download it from the [latest release](../../releases/latest) and put it in your `mods` folder with
Fabric Loader 0.20.1+ and Fabric API for 26.4.1. Minecraft 26.4.1 needs Java 25.

## Use

| Command | What it does |
| --- | --- |
| `/drophud` | Opens the settings. Drag the HUD there to move it |
| `/drophud toggle` | Turns the HUD on or off |
| `/updatedrophud` | Checks for a new version and downloads it. `/updateallmods` does this too |

The name's color is the item's rarity on the wiki: gray Common, green Uncommon, blue Rare, purple Ultra Rare and red
Hyper Rare. Within one rarity, the item with the worst odds comes first. White names aren't on the wiki yet; they come
last and only show with "Show: Every drop".

All settings are also in the [MineBounds Mod Menu](https://github.com/GamblingAsian/minebounds-mod-menu) (F8), if you have that mod.

## Good to know

- MineBounds gives your own loot a [white glow](https://minebounds.com/wiki/drops). Every item with it is listed.
- An item without the glow is listed if it appears within 24 blocks and no other player is closer to it. That leaves
  out what others throw on the ground or get from their own fights. What you throw yourself, and what already lay there
  when you came, is left out too.
- Is something missing? Set "From" to "everything nearby" in `/drophud` to list all custom items on the ground.
  `logs/latest.log` says for each item why it is listed or not.
- Every item with a custom name counts. Normal Minecraft items are left out.
- A drop shows up once the mob is dead. Before that, the server hasn't decided on it.
- It only reads what the server already sent. It sends nothing, picks nothing up and changes no items.

## The item list

`src/main/resources/drophud/items.tsv` has the names, rarities and odds from the
[wiki](https://minebounds.com/wiki). To refresh it from the
[MineBounds Drops](https://github.com/GamblingAsian/minebounds-drops) data: `python3 scripts/items.py ../minebounds-drops`.

## Auto update

The mod checks this repository's releases at launch, downloads a newer jar and swaps it in when the game closes. To
send a change to players, raise `version` in `gradle.properties`: once it is on the main branch and the tests pass, it
is released. To build on your own computer: `./gradlew build` with JDK 25.
