# Reddit post: r/feedthebeast

Post type: image post with `docs/images/hero.png`, and the text below as the body or the first comment. r/feedthebeast readers care about how it works, so this one says more about the tech.

**Title:** [1.21.1] Trainer Cards: render your Pixelmon/Cobblemon party as a shareable image card (NeoForge + Fabric, one jar, open source)

---

I wanted an easy way to show a Pokémon team on Discord without cropping screenshots, so I made **Trainer Cards**.

`/card` draws a 1600×900 (or 1080×1920) card of your party. Save puts the PNG on disk and copies it to your clipboard.

How it works:

- **The models.** They are drawn by the Pokémon mod's own renderer (Pixelmon's entity renderer, or Cobblemon's GUI model renderer) into an offscreen framebuffer at 2× size. The picture is read back, cropped to the model's outline and downsampled, so you get the real model with its form, shiny colours and lighting. If a model fails to draw, the sprite is used instead.
- **The card.** It is laid out and painted with Java2D on a background thread, so the game doesn't stutter.
- **Themes.** Each one is a JSON file in a resource pack: gradients, textures, procedural patterns, panel styles, type colours and fonts. All built-in art is original and drawn from code.
- **One jar.** It holds the NeoForge build (Pixelmon or Cobblemon) and the Fabric build (Cobblemon). The Fabric half is shaded and relocated so the two don't clash. Forge Config API Port is bundled for Fabric.
- **Networking.** It is mostly client-side. A server with the mod answers `/card <player>` with only what the card needs, after checking that player's privacy setting (public, hide stats or hidden). The channels are optional, so vanilla clients and servers are fine.

Links:

- Download: https://modrinth.com/mod/trainercards (or GitHub: https://github.com/WhosThatDeveloper/TrainerCards/releases)
- Source (MPL-2.0): https://github.com/WhosThatDeveloper/TrainerCards

*Unofficial addon, not affiliated with the Pixelmon or Cobblemon teams, Nintendo, Game Freak or The Pokémon Company.*
