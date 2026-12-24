# Sticker Acquisition Rates

All values are defaults from `config/stickerbook-common.json` and can be changed per server.

## 1. Sources at a glance

| Source | Chance | What you get |
| :--- | ---: | :--- |
| **Mob kill: own sticker** | **2%** | That mob's sticker, matching what you killed (a calico cat gives a Calico Cat sticker; a baby zombie gives a Baby Zombie sticker) |
| **Mob kill: random sticker** | **1%** | A random sticker from any set (any mob, equal odds per mob) |
| **Mob kill: total** | **3%** | One roll per kill; at most one sticker |
| **Structure chest** | **1%** | One random sticker. This is the rarest source |
| **Shiny upgrade** | **5%** of any drop | The dropped sticker becomes its Shiny version (gold name, enchant glint) |

```
Mob kill roll (0–100):
  0.0 – 2.0   → own sticker
  2.0 – 3.0   → random sticker
  3.0 – 100   → nothing
then 5% chance the sticker is shiny
```

Rules:
- Only **player kills** count (`requirePlayerKill`), which limits automatic mob farms. The `doMobLoot` gamerule is respected.
- **Looting has no effect** on sticker drops.
- Mobs not in any sticker set (e.g. modded mobs without an entry) only roll the 1% random portion.
- If a mob's look doesn't match any listed variant (e.g. one of the 3,000+ random tropical fish patterns), its own sticker is a random variant of that mob.

## 2. Bosses and mini-bosses (overrides)

At 2%, a mob you meet once or a handful of times would be almost impossible to complete, so these entries set their own `drop_chance`:

| Mob | Own-sticker chance | Why |
| :--- | ---: | :--- |
| Ender Dragon | **100%** | One fight per respawn |
| Wither | **25%** | Expensive to summon |
| Elder Guardian | **25%** | Only 3 per ocean monument |
| Warden | **10%** | Dangerous, avoidable, slow to farm |

The random 1% still applies on top for all of them, except the Ender Dragon, whose own-sticker roll always succeeds first.

## 3. Per-sticker odds (normal mob, defaults)

| Target | Chance per kill | Avg. kills needed |
| :--- | ---: | ---: |
| Any sticker | 3.0% | ~33 |
| Any own sticker from this mob | 2.0% | 50 |
| A specific normal sticker, killing that exact variant (e.g. Calico Cat) | 1.9% | ~53 |
| A specific **shiny** sticker, killing that exact variant | 0.1% | ~1,000 |
| A specific normal Creeper sticker from the **random** pool, killing anything | 0.0119% | ~8,400 |
| A specific normal Creeper sticker from a **chest** | 0.0119% per chest | ~8,400 chests |

The random pool and chests are bonuses that add variety and surprise trades; **hunting the mob is how you complete a page.**

Random-pool details: first an entry is chosen (each mob weight 100, so Tropical Fish with 22 variants is no more common than Creeper with 1), then one of that mob's stickers uniformly, then the shiny roll. Entries can change their `weight` in the sticker-set JSON.

## 4. What a play session looks like

Example: **1,000 player kills** and **50 structure chests opened**.

| Source | Expected stickers |
| :--- | ---: |
| Own-mob drops | ~20 |
| Random drops | ~10 |
| Chests | ~0.5 |
| **Total** | **~30** (about 1.5 shiny) |

## 5. Collection length (Vanilla Mobs, all tiers)

| Goal | Stickers | Rough effort |
| :--- | ---: | :--- |
| Base page (one per mob) | 80 | ~4,000 targeted kills |
| All non-shiny | 215 | ~11,000+ targeted kills (variants and babies must be hunted specifically) |
| Full shiny set | 215 | ~215,000 targeted kills alone; meant as a long-term, trade-driven chase |

If a server finds shinies too grindy, raise `shinyChance` (e.g. `0.10` halves the effort) or set `includeShiny: false`.

## 6. Config reference (drop-related)

```json
{
  "ownStickerChance": 0.02,
  "randomStickerChance": 0.01,
  "requirePlayerKill": true,
  "chestStickerChance": 0.01,
  "chestMinDrops": 1,
  "chestMaxDrops": 1,
  "chestLootTables": ["minecraft:chests/abandoned_mineshaft", "..."],
  "shinyChance": 0.05,
  "includeVariants": true,
  "includeBabies": true,
  "includeShiny": true
}
```

Chest tables included by default: abandoned mineshaft, simple dungeon, desert pyramid, jungle temple, woodland mansion, nether fortress, all 4 bastion tables, all 3 stronghold tables, end city, all 3 shipwreck tables, ancient city (+ ice box), and the 5 trial chamber chest tables. Data packs can also use the loot function `{"function": "stickerbook:random_sticker"}` in any loot table.

Per-mob override in a sticker set: `{"id": "minecraft:wither", "drop_chance": 0.25}`.
