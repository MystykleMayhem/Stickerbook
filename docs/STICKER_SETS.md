# Sticker Sets

Stickerbook ships **no hard-coded creature list**. Every collectible sticker comes from a JSON
**sticker set** loaded from data packs, so anyone can add mobs (vanilla or modded), add variants, or
build an entirely new set — without touching code. Sets reload with `/reload`.

The mod ships one default set, **Vanilla Mobs** (`stickerbook:vanilla_mobs`). Stickers are rendered
from the game's own entity models on the player's client, so sets contain **data only — no artwork**.

---

## 1. Where files live

```
<datapack>/data/<namespace>/sticker_sets/<path>.json
```

The file's id is `<namespace>:<path>` (e.g. `data/stickerbook/sticker_sets/vanilla_mobs.json` →
`stickerbook:vanilla_mobs`). By default a file contributes to the set with the same id.

## 2. File format

```jsonc
{
  "set": "stickerbook:vanilla_mobs", // optional — target set id (default: this file's id)
  "replace": false,                  // optional — true wipes everything contributed to the set so far
  "name": "Vanilla Mobs",            // optional — display name
  "shiny": true,                     // optional — whether the set generates shiny stickers (default true)
  "remove": ["minecraft:bat"],       // optional — entry ids to remove
  "entries": [ /* entry objects */ ] // optional — entries to add or redefine
}
```

### Entry

| Field | Type | Default | Description |
| :--- | :--- | :--- | :--- |
| `id` | id | **required** | Unique within the set. Convention: the entity id, e.g. `minecraft:cat`. |
| `entity` | id | `id` | Entity type rendered on the sticker. |
| `name` | string | — | Literal display name. |
| `name_key` | string | entity's name | Translation key (wins over `name`). |
| `category` | string | `misc` | Grouping for filters: `passive`, `neutral`, `hostile`, `boss`, or anything. |
| `weight` | int | `100` | Relative chance of this mob being picked for **random** drops (chests, random kill drops). |
| `drop_chance` | 0–1 | config (`0.02`) | Chance this mob drops **its own** sticker when killed. Used for bosses. See [DROP_RATES.md](DROP_RATES.md). |
| `baby` | bool | `false` | Adds one baby sticker (uses the first variant). |
| `shiny` | bool | set value | Set `false` to skip shiny copies for this entry. |
| `nbt` | SNBT string | — | Base NBT applied to the rendered entity for every variant. |
| `variants` | list | one implicit `default` | Visual variants, below. |

### Variant

| Field | Type | Default | Description |
| :--- | :--- | :--- | :--- |
| `id` | string `[a-z0-9_]` | **required** | Unique within the entry. |
| `name` | string | — | Literal display name. |
| `name_key` | string | — | Translation key (wins over `name`). |
| `nbt` | SNBT string | — | NBT applied over the entry's base `nbt`. |

Example:

```json
{
  "id": "minecraft:cat",
  "category": "passive",
  "baby": true,
  "variants": [
    { "id": "tabby", "name": "Tabby", "nbt": "{variant:\"minecraft:tabby\"}" },
    { "id": "black", "name": "Black", "nbt": "{variant:\"minecraft:black\"}" }
  ]
}
```

## 3. How stickers are generated

Each entry expands into collectible stickers:

```
for each variant:            1 sticker   (+1 shiny copy)
if "baby": true:             1 sticker   (+1 shiny copy)   — uses the first variant
```

A sticker is identified by **set + entry + variant + baby + shiny** (`StickerKey`), e.g.
`stickerbook:vanilla_mobs/minecraft:cat/tabby/baby/shiny`. That key is what sticker items and album
slots store, so **renaming a variant id breaks existing stickers** — add new ids rather than renaming.

Server tiers (config, upcoming) can switch off whole layers: variants (keep first only), babies, shinies.

## 4. Merging rules (adding to an existing set)

Works like Minecraft tags:

1. Files are applied sorted by file id; for the same path in several packs, **lowest-priority pack first**.
2. `"replace": true` clears the set (entries, name, shiny) before applying this file.
3. `"remove"` drops entries by id.
4. An entry whose `id` already exists **replaces it in place** — it keeps its album number.
5. New ids are **appended**; album number = position in the final list (1-based).

So to add modded mobs to the default set, ship either:

- `data/stickerbook/sticker_sets/vanilla_mobs.json` in your pack (stacks on top of the built-in file), or
- `data/mymod/sticker_sets/anything.json` with `"set": "stickerbook:vanilla_mobs"`.

To make a **new album**, use a new id and leave `set` out:
`data/mymod/sticker_sets/mythical_beasts.json` → set `mymod:mythical_beasts`.

Entries whose entity isn't installed load with a warning (handy for optional mod support).

### Example add-on pack

```
my_stickers/
├── pack.mcmeta
└── data/my_stickers/sticker_sets/extra.json
```

```json
{
  "set": "stickerbook:vanilla_mobs",
  "entries": [
    { "id": "minecraft:giant", "category": "hostile", "shiny": false },
    { "id": "minecraft:illusioner", "category": "hostile" }
  ]
}
```

## 5. The default set: Vanilla Mobs (Minecraft 26.3)

| Tier | Contents | Stickers |
| :--- | :--- | ---: |
| Base | one per mob | **88** |
| + Variants | every visual variant | **199** |
| + Babies | one baby per mob with a baby form (36) | **235** |
| + Shiny | shiny copy of everything | **470** |

**Excluded:** `player`, `armor_stand`, and the unobtainable `giant` and `illusioner`.

**Variants included**

| Mob | Count | Source |
| :--- | ---: | :--- |
| Tropical fish | 22 | the 22 predefined (named) varieties |
| Sheep | 16 | wool colours |
| Cat | 11 | coat variants |
| Wolf | 9 | biome variants |
| Horse | 7 | coat colours (markings not counted) |
| Panda | 7 | personalities |
| Villager / Zombie villager | 7 each | biome types |
| Rabbit | 6 | coats (killer bunny excluded) |
| Axolotl, Parrot | 5 each | colours |
| Copper golem | 4 | oxidation states |
| Llama / Trader llama | 4 each | colours |
| Chicken, Cow, Frog, Pig | 3 each | temperate, warm, cold |
| Fox, Mooshroom, Zombie nautilus | 2 each | red/snow, red/brown, temperate/warm |

**Baby stickers (36):** armadillo, axolotl, bee, camel, cat, chicken, cow, donkey, drowned, fox,
goat, happy ghast, hoglin, horse, husk, llama, mooshroom, mule, nautilus, ocelot, panda, pig,
piglin, polar bear, rabbit, sheep, sniffer, strider, trader llama, turtle, villager, wolf, zoglin,
zombie, zombie villager, zombified piglin.

**Ideas for optional add-on sets:** horse markings (35 combos), villager professions, all 3,072
tropical fish patterns, slime/magma cube sizes, named easter eggs (Toast, jeb_, Dinnerbone).

---

## 6. Validation

`./scripts/gw.sh :common:test` checks the default set against Minecraft's own registries:
tier counts, unique keys, every entity exists, every living mob is covered, all SNBT parses,
cat/frog/villager variants exist, and tropical-fish values match the game's predefined list.
