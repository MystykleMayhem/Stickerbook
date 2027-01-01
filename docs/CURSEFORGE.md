<!-- =====================================================================
     STICKERBOOK — CURSEFORGE PROJECT DESCRIPTION
     Paste this directly into CurseForge's Markdown description editor.
     Replace each [IMAGE PLACEHOLDER] block with your uploaded image URL.
     ===================================================================== -->

<!-- [IMAGE PLACEHOLDER 1: HERO BANNER — Recommended: 1200x350px banner showing the Stickerbook logo, open book GUI, and a few mob stickers / vouchers] -->
> **[IMAGE PLACEHOLDER 1 — Hero Banner: Stickerbook title & showcase]**

# Stickerbook

**Turn every mob encounter and dungeon run into a collectible adventure.**

**Stickerbook** adds a warm, leather-bound scrapbook to Minecraft where you collect live 3D mob stickers—complete with coat variants, babies, and rare holographic shinies—unlock passive **Set Bonuses** as you complete collections, and recycle duplicate stickers into **Vouchers** for rare vanilla materials.

- **Minecraft 26.3** — Available for **Fabric** (requires Fabric API) and **NeoForge** (standalone, no library dependencies!).
- **470 Vanilla Stickers** — 88 mobs, 199 variants, 235 with babies, and **470** including rare **Shinies**.
- **SMP & Modpack Friendly** — Progress is bound to your player account (never lost if you drop your book!), fully configurable, and 100% datapack-extensible for modded mobs.

---

## Getting Started

1. **Craft a Stickerbook** (shapeless):
   - **3× Paper + 1× Leather + 1× Slimeball**
2. **Open your book** by right-clicking it, or press **`]`** (configurable in Controls) to open it from anywhere in your inventory or equipped **Charm** slot.
3. **Add stickers** by shift-clicking new stickers into the book—the book automatically turns to the page where the sticker was placed!

> **Player-Bound Progress:** Your collected stickers, duplicate pool, and pity counter are saved to your player profile. If you lose your book, just craft a new one to pick up right where you left off. *(You must still carry or equip a Stickerbook to receive your unlocked Set Effects.)*

---

## The Scrapbook

<!-- [IMAGE PLACEHOLDER 2: ALBUM TAB — Recommended: In-game screenshot of the open Stickerbook on the Album tab showing a 3D mob preview, Shiny toggle, and filled sticker tiles] -->
> **[IMAGE PLACEHOLDER 2 — In-game screenshot of the Album tab with a 3D mob preview & sticker grid]**

- **Live 3D Entity Previews:** Every sticker renders using Minecraft's own live 3D mob models—including coat colors, tropical fish patterns, biome villagers, baby forms, and glowing shiny variants.
- **Easy Browsing:** Search by mob name, filter by **All / Passive / Neutral / Hostile / Boss**, and toggle **Shiny** previews on the fly.
- **No Spoilers:** Uncollected stickers appear as silhouettes until you discover them.

---

## How to Find Stickers

Stickers drop naturally as you play—no grinding required thanks to built-in bad-luck protection:

| Source | Drop Rate | Notes |
| --- | --- | --- |
| **Mob Kills (Own Sticker)** | **2%** base | Direct player kills; **+0.5% per Looting level**. Matches the mob's exact variant & baby state! |
| **Mob Kills (Random Sticker)** | **1%** base | Rolled alongside own-sticker drops (**+1%** with the *Boss Slayers* set bonus). |
| **50-Kill Pity System** | **Guaranteed** | Every 50 dry player kills guarantees a random sticker (resets on natural drop). |
| **Boss Overrides** | **10% – 100%** | Ender Dragon (**100%**), Wither (**25%**), Elder Guardian (**25%**), Warden (**10%**). |
| **Structure Chests** | **10%** | Found across 24 vanilla dungeon, temple, bastion, shipwreck, ancient city, and trial chamber chests. |
| **Shiny Chance** | **5%** | Any dropped sticker has a 5% chance to roll as a foil **Shiny**! |

*(All rates, Looting scaling, pity threshold, and chest tables are configurable in `config/stickerbook-common.json`.)*

---

## Set Bonuses (Effects Tab)

<!-- [IMAGE PLACEHOLDER 3: EFFECTS TAB — Recommended: In-game screenshot of the Effects tab showing progress bars and a hovered tooltip like "Grants the player Flight"] -->
> **[IMAGE PLACEHOLDER 3 — In-game screenshot of the Effects tab with a bonus tooltip hovered]**

Complete themed collections to unlock permanent passive perks while carrying or wearing your Stickerbook:

| Bonus Set | Required Mobs | Passive Effect |
| --- | --- | --- |
| **Ghast Family** | Ghast, Happy Ghast | **Flight** |
| **Ocean Life** | Cod, Salmon, Pufferfish, Squid, Glow Squid, Dolphin, Turtle, Axolotl, Nautilus, Guardian, Elder Guardian | **Water Breathing** + **Dolphin's Grace** |
| **Nether Denizens** | Blaze, Ghast, Hoglin, Magma Cube, Piglin, Piglin Brute, Strider, Wither Skeleton, Zoglin, Zombified Piglin | **Fire Resistance** |
| **Feline Friends** | All Cat variants, Ocelot | **Slow Falling** |
| **Cave Dwellers** | Bat, Cave Spider, Spider, Silverfish, Warden | **Night Vision** |
| **Boss Slayers** | Ender Dragon, Wither | **Luck** + **+1% random sticker drop chance** |

---

## Duplicates & Voucher Store

<!-- [IMAGE PLACEHOLDER 4: DUPES TAB — Recommended: In-game screenshot of the Dupes tab showing the Drop-to-Deposit slot, Deposit All button, and Voucher Store] -->
> **[IMAGE PLACEHOLDER 4 — In-game screenshot of the Dupes tab & Voucher Store]**

Duplicate stickers are never wasted! Drag and drop extras into the **Drop to Deposit** slot (or click **Deposit All** to sweep every duplicate in your inventory) to build your Duplicate Pool. Spend **100 Dupes** to buy tradeable **Vouchers**:

| Voucher | Crafting Uses |
| --- | --- |
| **Diamond Voucher** | Crafts Diamond tools and armor |
| **Emerald Voucher** | Crafts Emeralds and Emerald Blocks |
| **Coral Voucher** | Crafts all living & dead Coral Blocks, Prismarine, Sponges, and Hearts of the Sea |
| **Dragon's Breath Voucher** | Crafts Dragon's Breath |
| **Netherite Voucher** | Crafts Netherite Ingots |
| **Nether Star Voucher** | Crafts Nether Stars |

---

## Mod Compatibility

- **Accessory Slots (Charm Slot):**
  - **NeoForge:** Curios API
  - **Fabric:** Trinkets Updated (`4.2.0+`)
  - **Both:** Accessories
  - Equip your Stickerbook in the **Charm** slot to keep your inventory clear—both the **`]`** hotkey and all unlocked **Set Effects** work seamlessly while equipped!
- **JEI (Just Enough Items):** Optional built-in plugin displays all collectible stickers and voucher recipes.

---

## For Modpack Makers & Servers

- **Datapack Extensible:** Add custom sticker sets for modded mobs in `data/<namespace>/sticker_sets/*.json` and custom set bonuses in `data/<namespace>/sticker_bonuses/*.json` (reloaded live with `/reload`).
- **Configurable Economy & Drops:** Tune drop rates, pity kills, voucher cost, and toggle Variants / Babies / Shinies in `config/stickerbook-common.json`.
- **Admin Commands:**
  - `/stickerbook give <player> random|<mob> [variant] [baby] [shiny]`
  - `/stickerbook pity [player]`
  - `/stickerbook reset <player>`

---

## License & Modpacks

Released under **CC0 1.0 Universal** — free to use in any modpack, server, or project with no restrictions!
