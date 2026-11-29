<p align="center">
  <img src="docs/icon.png" alt="Create: Loconautics" width="200">
</p>

<h1 align="center">Create: Loconautics</h1>

<p align="center">
  <a href="https://ko-fi.com/createloconautics"><img src="https://img.shields.io/static/v1?label=Kofi&message=Support&color=FF5E5B&logo=kofi&logoColor=white" alt="Ko-fi"></a>
  <a href="https://www.curseforge.com/minecraft/mc-mods/createloconautics"><img src="https://img.shields.io/static/v1?label=CurseForge&message=Download&color=F16436&logo=curseforge&logoColor=white" alt="CurseForge"></a>
  <a href="https://modrinth.com/mod/loconautics"><img src="https://img.shields.io/static/v1?label=Modrinth&message=Download&color=1BD96A&logo=modrinth&logoColor=white" alt="Modrinth"></a>
<p align="center">
  <a href="https://discord.gg/zBqu9Utret"><img src="https://img.shields.io/static/v1?label=Discord&message=Join&color=5865F2&logo=discord&logoColor=white" alt="Discord"></a>
  <a href="https://www.youtube.com/@Loconautics"><img src="https://img.shields.io/static/v1?label=YouTube&message=Subscribe&color=FF0000&logo=youtube&logoColor=white" alt="YouTube"></a>
  <a href="https://www.instagram.com/loconauticsmod/"><img src="https://img.shields.io/static/v1?label=Instagram&message=Follow&color=E4405F&logo=instagram&logoColor=white" alt="Instagram"></a>

Create: Loconautics is a Create addon for NeoForge 1.21.1 that makes Create trains work with Sable. Instead of Create's carriage contraption entities, every train car is a Sable sub level, so a train is a real physics body. It can bump into things, derail, cross portals and carry other sub levels.

On top of that it adds bogeys, knuckle couplers, an analog controller, a locomotive instrument panel with gauges, rail carriages, turntables, hoses, schedules and train mail.

## Compatibility

This mod reaches deep into Create, Sable and Create Simulated with mixins. A new version of any of them can break it, and other mods that touch trains may not get along with it. It has optional support for Burnt and CC: Tweaked, and the panel gauges can read blocks from Create: Aeronautics, Create: Propulsion and Create: Diesel Generators when they are installed.

## Requirements

- Minecraft 1.21.1 with NeoForge 21.1 or newer
- Create 6.0
- Sable 2.0
- Create Simulated 1.3

## Developers

Sable and Simulated are the only hard dependencies. Their jars are not in this repo: drop the Sable jar and either the Simulated jar or the Create Aeronautics bundle (which carries Simulated) in `run/mods`, then run `./gradlew runClient`. Railways, Burnt, CC: Tweaked, Create: Aeronautics, Create: Propulsion and Create: Diesel Generators are optional and only read by name, so none of them is needed to build. Gradle unpacks the bundled libraries it needs for compiling from the Sable jar by itself.

## Translations

<a href="https://gitlocalize.com/repo/10923?utm_source=badge"> <img src="https://gitlocalize.com/repo/10923/whole_project/badge.svg" /> </a>

English is the main language, and every other language is made by the community. New contributors are always welcome.

### Help translate

You can translate directly in the app on [GitLocalize](https://gitlocalize.com/repo/10923).

1. Open the project on GitLocalize and find your language.
2. If your language is not listed, ask on Discord and we will add it.
3. Edit the translations right there in the editor.
4. You can also review translations in other languages and help improve them.

Partial translations are fine. Any text that is missing will be shown in English.

## Thanks

- Lyc and MDLOP, development
- Basilforrealss, TugKanDeMan and Hatchet, art
- ZyxBe, MaxweLi, Bwah, Popochka, GoldenPants, Čipollø and Miat, testing.
- The Create team, for the trains this is built around.
- RyanHCode and the Sable team, for the physics.
- Dimforge, for Rapier.

## License

The code is MIT. The art, including the icon above, is all rights reserved. Both are spelled out in `LICENSE`.

## Overhead electrification (experimental)

- Place a short, standard or tall catenary mast kit on the ground. Each kit builds a complete six-, seven- or eight-block mast; face along the track-side when placing so the cantilever points back toward the railway.
- Run overhead contact wire segments from mast to mast. The wire follows the horizontal direction you are facing when placing it; keep every segment at the same height as the mast head.
- Place a pantograph on the roof of a carriage. On a Sable train it checks the world-space wire position, raises to one of three extension stages and outputs a full redstone signal while touching the contact wire.
- The pantograph contact currently provides contact detection and a redstone output for automation. A dedicated electric traction motor and full electrical power-distribution model are not part of this first catenary implementation yet.


## Electric traction motor (experimental)

The electric traction motor is a Create kinetic source for a train carriage. Place it on the carriage sublevel and connect its output shaft to the existing drivetrain (for example, a Bearing Axle). The motor reads the redstone level on its own block: 0 stops it, and 1–15 scales its speed up to 256 RPM. The pantograph provides a redstone contact signal while touching the overhead wire; route that signal to the motor with redstone wiring. A separate throttle signal/control circuit is still required for realistic traction control. This is a kinetic prototype, not a simulated high-voltage electrical grid.

## Advanced overhead electrification (Pantographs & Wires integration)

This Loconautics build includes the GPL-3.0 Create: Pantographs & Wires subsystem by MrJulsen (upstream version 0.2.3-C6), integrated into the single Loconautics mod. Its resource and registry namespace is intentionally kept as `pantographsandwires` so existing PAW-style identifiers and saved wire networks remain stable.

The imported subsystem adds configurable mast families, cantilevers and brackets, insulators, tensioning equipment, contact catenary with a messenger wire and droppers, power/support/headspan wire types, wire placement and decoration tools, a persistent per-dimension wire graph, wire rendering/collision, debugging and network synchronization. Its animated pantograph detects the real wire geometry and follows the contact height. On Loconautics Sable trains, the pantograph additionally projects its position and orientation from the moving sublevel into the world before checking the PAW wire graph. When the pantograph is manually raised and has wire contact, it emits a 15-strength redstone signal; this can be routed to the existing Loconautics electric traction motor.

Required runtime dependencies added for this subsystem: Architectury API 13.0.8+, DragonLib 1.21.1 beta-3.0.28+, GeckoLib 4.8.4+. MCLib 20 is bundled as a Jar-in-Jar library. Create, NeoForge and Sable remain the existing Loconautics dependencies.

The earlier Loconautics block-based experimental catenary and pantograph are retained for old-world/backward compatibility. The advanced PAW equipment is a separate set of entries in the `pantographsandwires` namespace and is available in its own creative tab.

See `PANTOGRAPHS-AND-WIRES-ORIGIN.md` and `LICENSE-GPL-3.0-Pantographs-and-Wires` for the upstream attribution and license applying to the imported subsystem.
