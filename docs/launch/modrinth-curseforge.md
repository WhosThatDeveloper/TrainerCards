# Modrinth / CurseForge listing

## Summary (short description)

Turn your Pokémon team into a shareable trainer card: real 3D models, 7 themes, one click to the clipboard. Pixelmon or Cobblemon, NeoForge or Fabric.

## Tags

- **Modrinth categories:** Utility, Decoration, Social. Environment: client required, server optional.
- **Loaders:** NeoForge, Fabric
- **Game version:** 1.21.1
- **CurseForge categories:** Addons, Cosmetic, Utility & QoL, Server Utility
- **Search keywords:** pokemon, pixelmon, cobblemon, trainer card, party, team, screenshot, share, discord, theme
- **Dependencies:**
  - NeoForge: Pixelmon (optional) or Cobblemon (optional); one of the two is needed.
  - Fabric: Cobblemon and Fabric API (both required).
  - Kotlin for Forge comes with Cobblemon on NeoForge.
- **Licence:** MPL-2.0
- **Modrinth:** https://modrinth.com/mod/trainercards
- **Source:** https://github.com/WhosThatDeveloper/TrainerCards
- **Issues:** https://github.com/WhosThatDeveloper/TrainerCards/issues

## Gallery

1. `docs/images/hero.png`: "Midnight theme, landscape"
2. `docs/images/portrait.png`: "Portrait layout, for phones"
3. `docs/images/cobblemon.png`: "Made with Cobblemon"
4. `docs/images/themes.png`: "The seven built-in themes"

## Description

![Trainer card](https://raw.githubusercontent.com/WhosThatDeveloper/TrainerCards/main/docs/images/hero.png)

**Show off your team in one picture.** Type `/card` (or press **J**) and Trainer Cards draws a card of your party. Click **Save** and it's on your clipboard, ready to paste into Discord.

### What's on a card

- Every Pokémon's **real 3D model**, drawn by Pixelmon or Cobblemon itself, in its form and shiny colours
- Name or nickname, species and form, level, types, gender and Poké Ball
- Gold frames and sparkles for shinies; eggs keep their secret
- Optional stats: nature, ability and IV total, with perfect IVs in gold
- Your name, skin face, Pokédex count, shiny count and playtime

### Make it yours

- **7 built-in themes:** Midnight, Ember, Ocean, Overworld, Paper, Holo and Meadow
- **Landscape** (1600×900) for Discord and Reddit, **portrait** (1080×1920) for phones
- Themes are JSON files in a resource pack, so you can make your own. The guide is in the README.

### Servers

The mod is client-side and works on any server. Install it on the server too and:

- `/card <player>` shows another player's card
- every player picks their own privacy: public, hide stats or hidden
- the server can print a watermark (like its address) on every card, and set or lock a theme, even one from the server resource pack

### Compatibility

| Loader | Works with |
|---|---|
| NeoForge 21.1 | Pixelmon 9.4.2+ or Cobblemon 1.8+ |
| Fabric | Cobblemon 1.8+ (with Fabric API) |

One jar for both loaders, for Minecraft 1.21.1.

### Commands

`/card`, `/card save`, `/card <player>`, `/card preview`, `/card themes`, `/card theme <theme>`, `/card layout`, `/card privacy`

*Trainer Cards is an unofficial, fan-made addon. It is not made by, affiliated with, or endorsed by the Pixelmon team, the Cobblemon team, Nintendo, Game Freak or The Pokémon Company. All of its art is original.*
