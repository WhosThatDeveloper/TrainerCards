# Trainer Cards

[![Modrinth](https://img.shields.io/modrinth/dt/trainercards?logo=modrinth&label=Modrinth&color=00AF5C)](https://modrinth.com/mod/trainercards) [![GitHub release](https://img.shields.io/github/v/release/WhosThatDeveloper/TrainerCards?logo=github&label=GitHub)](https://github.com/WhosThatDeveloper/TrainerCards/releases)

**Download:** [Modrinth](https://modrinth.com/mod/trainercards) · [GitHub releases](https://github.com/WhosThatDeveloper/TrainerCards/releases)

Turn your Pokémon team into a card you can share. Type `/card` and you get a picture of your party: each Pokémon's own 3D model, its name, level, types, gender and shiny status, plus your name, your face, your Pokédex count and your playtime. Save it with one click, and it is on your clipboard ready to paste into Discord.

**Works with: Pixelmon · Cobblemon · NeoForge · Fabric**

![A trainer card in the Midnight theme](docs/images/hero.png)

| Portrait, for phones and Stories | Seven built-in themes |
|---|---|
| <img src="docs/images/portrait.png" alt="A portrait trainer card" width="300"> | <img src="docs/images/themes.png" alt="The built-in themes" width="520"> |

Trainer Cards is a mod for **Minecraft 1.21.1**. One jar works on both loaders:

| Loader | Works with | Also needs |
|---|---|---|
| **NeoForge** 21.1 | **Pixelmon 9.4.2** or later, or **Cobblemon 1.8** or later | Kotlin for Forge, if you use Cobblemon |
| **Fabric** (loader 0.16 or later) | **Cobblemon 1.8** or later | Fabric API |

It finds whichever mod is installed when the game starts. On NeoForge with both installed, it uses Pixelmon. On Fabric, Forge Config API Port is bundled inside the jar, so there is nothing else to install.

It is a **client-side** mod. Install it on your own game and `/card` works everywhere, in single player and on any server. Install it on a server as well and players can look at each other's cards, and the server can add its own watermark and theme.

> **Unofficial addon.** Trainer Cards is a fan-made addon. It is not made by, affiliated with, or endorsed by the Pixelmon team, the Cobblemon team, Nintendo, Game Freak or The Pokémon Company. All of its art is original, drawn from code in this repository; the Pokémon on a card are drawn live by the Pokémon mod you have installed.

## Making a card

Press **J** (you can change the key in Controls) or type `/card`. A preview opens:

- **`<` and `>`** (or the arrow keys) switch themes.
- **Landscape / Portrait** switches the layout: 1600×900 for Discord and Reddit, or 1080×1920 for phones.
- **Stats** shows or hides each Pokémon's nature, ability and IV total.
- **Save** (or **S**) writes a PNG to `screenshots/trainer-cards/`, puts a clickable link in chat and copies the picture to your clipboard. The copy uses the system's own tool: PowerShell on Windows, osascript on macOS, and wl-copy or xclip on Linux. Without one, the file is still saved.

`/card save` skips the preview and saves straight away.

What a card shows:

- Every Pokémon's 3D model, drawn by Pixelmon or Cobblemon itself, in its form and shiny colours. If a model can't be drawn, a sprite is used where the mod has one.
- Name or nickname, species and form (for example *Alolan Vulpix*), level, types, gender, and the Poké Ball it was caught in.
- Shiny Pokémon get a gold frame, sparkles and a gold level tag. Eggs are drawn as eggs, and don't give away what is inside.
- With stats on: nature, ability, and the IV total as a bar. Perfect IVs are marked in gold.
- Your name and your skin's face, Pokédex count, shiny count and playtime.

## Looking at other players' cards

`/card <player>` opens another player's card. This needs the mod on the server, and the other player must be online.

Every player picks who can see their card with `/card privacy`:

| Setting | What others see |
|---|---|
| `public` | Everything. |
| `hide_stats` | The card, without IVs, natures or abilities. |
| `hidden` | Nothing: `/card <you>` is refused. |

Only what the card needs is sent: species, form, level, gender, shiny, types, ball, and the stats if they are allowed. `/card preview` shows your own card the way other players see it.

Players without the mod on their own game can still be looked at; the server's `default_privacy` applies to them.

## Commands

All of these run on your own game, so they work without the mod on the server (apart from looking at other players).

| Command | What it does |
|---|---|
| `/card` | Opens your card. |
| `/card save` | Saves your card without opening the preview. |
| `/card <player>` | Opens another player's card (needs the mod on the server). |
| `/card preview` | Shows your card as other players see it (needs the mod on the server). |
| `/card themes` | Lists the themes. Click one to use it. |
| `/card theme <theme>` | Picks a theme, by id (`trainercards:ocean`) or name (`Ocean`). |
| `/card layout [landscape\|portrait]` | Shows or sets the layout. |
| `/card privacy [public\|hide_stats\|hidden]` | Shows or sets who can see your card. |

## Config

### Your game

`config/trainercards-client.toml`. On NeoForge you can also change it in game, under **Mods → Trainer Cards → Config**. The theme, layout and privacy can be set with `/card` on either loader.

| Option | Default | What it does |
|---|---|---|
| `theme` | `""` | The theme id. Empty uses the server's theme, or Midnight. |
| `layout` | `LANDSCAPE` | `LANDSCAPE` or `PORTRAIT`. |
| `show_stats` | `true` | Show nature, ability and IVs. |
| `show_pokedex` | `true` | Show your Pokédex count. |
| `show_playtime` | `true` | Show your playtime. |
| `show_balls` | `true` | Show the ball each Pokémon was caught in. |
| `show_credit` | `true` | A small "Made with Trainer Cards" line in the corner. |
| `models` | `true` | Draw 3D models. If false, sprites are used where there are any. |
| `copy_to_clipboard` | `true` | Also copy saved cards to the clipboard. |
| `privacy` | `PUBLIC` | Who can see your card: `PUBLIC`, `HIDE_STATS` or `HIDDEN`. |

### The server

`config/trainercards-server.toml`, created the first time the server starts.

| Option | Default | What it does |
|---|---|---|
| `watermark` | `""` | A line printed in the corner of every card made on the server, such as its address. |
| `theme` | `""` | A theme for cards made on the server. Players who picked their own keep it, unless `lock_theme` is on. |
| `lock_theme` | `false` | Every card made on the server uses `theme`. |
| `allow_viewing` | `true` | Whether `/card <player>` works. |
| `default_privacy` | `HIDE_STATS` | The privacy for players without the mod, who can't set their own. |
| `cooldown_seconds` | `3` | How long a player waits between looking at cards. |

A server theme can come from a server resource pack, so a server can give its cards its own look.

## Making a theme

A theme is one JSON file in a resource pack, at `assets/<namespace>/trainercards/themes/<name>.json`. Its id is `<namespace>:<name>`. Drop the pack in, enable it, and the theme shows up in the preview and in `/card themes`. A pack can also replace a built-in theme by using its id, such as `assets/trainercards/trainercards/themes/midnight.json`.

Every field is optional. Colours are `#rrggbb` or `#rrggbbaa`.

```json
{
  "name": "Sunset",
  "background": {
    "colors": ["#2b1055", "#d53369", "#ffb347"],
    "angle": 120,
    "texture": "mypack:textures/card/sunset.png",
    "texture_mode": "cover",
    "texture_opacity": 1,
    "vignette": 0.35,
    "grain": 0.05
  },
  "patterns": [
    { "type": "stars", "colors": ["#ffffff", "#ffe9a8"], "opacity": 0.7, "seed": 3, "density": 1 },
    { "type": "waves", "color": "#ffffff", "opacity": 0.06, "scale": 1.5 }
  ],
  "panel": { "color": "#ffffff14", "border": "#ffffff2e", "radius": 30, "glow": 0.6, "shadow": "#00000055", "rim": 0.9 },
  "header": { "scrim": "#00000040", "chip": "#00000055" },
  "text": {
    "primary": "#ffffff", "secondary": "#f3d6e4", "accent": "#ffcf5a", "on_accent": "#2b1055",
    "shiny": "#ffe066", "male": "#5aa9ff", "female": "#ff6fae", "shadow": 0.35
  },
  "frame": { "color": "#ffffff40", "width": 0 },
  "type_colors": { "fire": "#ff7a3d" },
  "fonts": { "regular": "mypack:fonts/sunset-regular.ttf", "bold": "mypack:fonts/sunset-bold.ttf" }
}
```

| Field | What it does |
|---|---|
| `background.colors` | One colour, or a gradient of several, at `angle` degrees. |
| `background.texture` | A picture behind everything. `texture_mode` is `cover` (fill and crop), `stretch` or `tile`. Pictures up to 512 pixels are treated as pixel art and scaled without smoothing. |
| `background.overlay` | A picture stretched over the background, above the patterns. |
| `background.vignette`, `grain` | Darkened corners and film grain, from 0 to 1. |
| `patterns` | Decorations, drawn in order: `stars`, `sparkles`, `confetti`, `blobs`, `dots`, `stripes`, `waves`, `hex`, `grid`, `rays`, `rings` and `blocks`. Each takes `color` or `colors`, `opacity`, `scale`, `seed` (to move the random ones around) and `density`. They are kept off the text and the panels. |
| `panel` | The box behind each Pokémon: fill, border, corner `radius`, the strength of the type-coloured `glow` behind the model, and `rim`, a light outline that lifts dark models off dark panels (on by default when the text is light). |
| `header.scrim` | Shades the top and bottom of the card behind the text, for busy backgrounds. `chip` is the fill of the boxes under your name. |
| `text` | `primary` and `secondary` text, the `accent` (level tags, IV bars) and the text on it, the shiny gold, the gender colours, and the strength of the text shadow. |
| `frame` | A border round the whole card, `width` pixels wide. |
| `type_colors` | Colours for type chips, by type id. Types without one get a built-in colour. |
| `fonts` | TrueType fonts from the pack for `regular`, `semibold`, `bold` and `heavy` text. The built-in font is used for any that are missing. |

The built-in themes in [`common/src/main/resources/assets/trainercards/trainercards/themes`](common/src/main/resources/assets/trainercards/trainercards/themes) are good starting points. Midnight, Ember, Ocean and Overworld are dark; Paper, Holo and Meadow are light.

## Building

You need JDK 21.

```sh
./gradlew build
```

The jar for both loaders is written to `build/libs/trainercards-<version>.jar`.

Pixelmon and Cobblemon are compile-only dependencies, downloaded from the Modrinth Maven. Neither is included in this repository or in the jar.

To try it in a dev client, put the Pokémon mod's jars in the game folder's `mods/` and run:

```sh
./gradlew :neoforge:runClientPixelmon      # NeoForge with Pixelmon, game folder run/pixelmon
./gradlew :neoforge:runClientCobblemon     # NeoForge with Cobblemon and Kotlin for Forge, game folder run/cobblemon
./gradlew :neoforge:runServerPixelmon      # a NeoForge server with Pixelmon, folder run/pixelmon-server
./gradlew :fabric:runProductionClient      # Fabric with Fabric API and Cobblemon, game folder run/fabric
```

### How it fits together

- `common/`: everything that doesn't depend on the loader.
  - `card/`: draws the card with Java2D: themes, layouts, patterns and fonts. It knows nothing about Minecraft.
  - `client/`: the preview screen, `/card`, saving, and `Offscreen`, which draws each model into an offscreen framebuffer and reads it back as a picture.
  - `platform/` and `net/`: what a card holds, and the packets that carry another player's card.
  - `server/`: answers card requests and applies privacy.
  - `cobblemon/`: the Cobblemon backend, shared by both loaders.
- `neoforge/`: the NeoForge entry points, and the Pixelmon backend (Pixelmon is NeoForge-only).
- `fabric/`: the Fabric entry points.
- `tools/`: the small programs that drew the logo and the Overworld background.

## More from WhosThatDeveloper

- [Tinker Tokens](https://github.com/WhosThatDeveloper/TinkerTokens): single-use tokens that change one thing about a Pokémon (shiny, nature, IVs, ball and more), for Pixelmon or Cobblemon.
- [PixelPebbles](https://github.com/WhosThatDeveloper/PixelPebbles): converts Cobblemon's models and animations into models that Pixelmon can load.

## Licence

[Mozilla Public License 2.0](LICENSE).
