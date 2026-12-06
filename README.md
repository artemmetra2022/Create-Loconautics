<p align="center">
  <img src="docs/icon.png" alt="Create: Loconautics" width="200">
</p>

<h1 align="center">Create: Loconautics</h1>

<p align="center">
  <a href="https://ko-fi.com/createloconautics"><img src="https://img.shields.io/static/v1?label=Kofi&message=Support&color=FF5E5B&logo=kofi&logoColor=white" alt="Ko-fi"></a>
  <a href="https://www.curseforge.com/minecraft/mc-mods/createloconautics"><img src="https://img.shields.io/static/v1?label=CurseForge&message=Download&color=F16436&logo=curseforge&logoColor=white" alt="CurseForge"></a>
  <a href="https://modrinth.com/mod/loconautics"><img src="https://img.shields.io/static/v1?label=Modrinth&message=Download&color=1BD96A&logo=modrinth&logoColor=white" alt="Modrinth"></a>
</p>

<p align="center">
  <a href="https://discord.gg/zBqu9Utret"><img src="https://img.shields.io/static/v1?label=Discord&message=Join&color=5865F2&logo=discord&logoColor=white" alt="Discord"></a>
  <a href="https://www.youtube.com/@Loconautics"><img src="https://img.shields.io/static/v1?label=YouTube&message=Subscribe&color=FF0000&logo=youtube&logoColor=white" alt="YouTube"></a>
  <a href="https://www.instagram.com/loconauticsmod/"><img src="https://img.shields.io/static/v1?label=Instagram&message=Follow&color=E4405F&logo=instagram&logoColor=white" alt="Instagram"></a>
</p>

**Status: 0.1.22BETA.** Beta software. Back up your worlds, and expect the mod to reach deep enough into Create, Sable and Simulated that a new version of any of them can break it.

Create: Loconautics replaces Create's carriage contraption entities with Sable sub levels, so every train car is a real physics body. A train can bump into things, derail, cross portals and carry other sub levels. On top of that it adds the rolling stock, cab equipment and railway infrastructure that a locomotive needs to feel like one.

## What's in the mod

**Rolling stock and coupling**
Bogeys and bearing axles, knuckle couplers with separate draft and buff ratings, screw couplings, buffers, headstocks, hatches, hoses, grab handles, steel cable and turntable bearings. Couplers wear out under sustained overload instead of snapping, and the limits are tunable in game.

**Braking and safety**
Air brakes with a driver's brake valve, emergency brake, retarding track, speed signs and a safety unit that reacts to signals.

**Cab and controls**
Analog controller, locomotive instrument panel with working gauges, dashboard, speedometer, driver hints and a camera.

**Signalling and dispatch**
Railway, dwarf, shunting and tall signals, route indicators, signal distance indicators, track switches and a dispatcher console that lists trains, block sections and events.

**Schedules and stations**
Schedules, station routing, train mail and a live map. Station platforms, platform slabs and stairs, edge coping with a safety line, ballast, sleepers and tunnel lining are available as plain building blocks to construct the station itself. Benches, wall clocks, iron railing, retaining walls and water cranes dress it out.

**Level crossings**
A crossing surface and a barrier block. Feed the barrier a redstone signal from a lever, track circuit or the dispatcher to lower the arm; remove the signal to raise it.

**Electrification**
Catenary masts, overhead contact wire, pantographs and an electric traction motor. The full Create: Pantographs & Wires subsystem by MrJulsen is bundled, so do not install the standalone mod alongside this one.

**Lighting**
A locomotive light plate that carries up to four small lamps in one block. Each socket takes a headlight, a white marker or a red marker, so a headlight and a buffer light can sit side by side.

**Trains as data**
Train blueprints as datapack files (`data/<ns>/train_blueprints/*.json`), so new trains can be added without code.

### Overhead electrification

Place a short, standard or tall catenary mast kit on the ground; each kit builds a complete six-, seven- or eight-block mast, and you face along the track side when placing so the cantilever points back toward the railway. Run overhead contact wire segments from mast to mast, keeping every segment at the same height as the mast head. A pantograph on a carriage roof checks the real wire position, raises to one of three extension stages and outputs a full redstone signal while touching the contact wire.

The electric traction motor is a Create kinetic source for a carriage. Put it on the carriage sub level and connect its output shaft to the drivetrain, then feed it the pantograph's redstone signal: 0 stops the motor, 1-15 scales it up to 256 RPM. The motor only produces rotation while a pantograph on the same carriage touches a wire that is actually fed.

Power comes from a catenary substation: a kinetic block whose shaft speed sets how much current the section can deliver. Connect it to the wire run it should feed. Capacity is measured in amps; a section whose motors ask for more than the substation can supply loses voltage first and then trips its breaker, de-energising the wire until it recloses. A dead section is safe to touch.

Right-click a contact wire with a **Catenary Section Insulator** to split a long run into two independently fed sections. Each side then has its own capacity and its own breaker. A tripped breaker shows a red lamp on the substation; right-click the substation to reset it. After three failed automatic recloses the breaker locks out until that manual reset.

The Ponder scenes on the substation, the section insulator and the electric traction motor walk through the whole chain, and the Power On / Section Break / Blackout advancements mark the same milestones.

The contact wire itself is live: in Survival, touching it kills the player with an electric spark. Masts and poles are not energised, and Creative and spectator players are safe. The same applies to contact wires built with the bundled Pantographs & Wires system; its `wires.wire_entity_damage` server setting can switch the shock off.

A panel gauge can show the pantograph contact state, the catenary current and voltage, and the traction motor's RPM. A separate gauge group covers the substation's load, voltage and demand against capacity.

This is a kinetic prototype, not a simulated electrical grid. Contact detection, the redstone output and the motor are in place; a power distribution model and realistic traction control are not.

## Requirements

All of these are required.

| Mod | Version |
| --- | --- |
| Minecraft | 1.21.1 |
| NeoForge | 21.1 or newer |
| Create | 6.0 or newer |
| Sable | 2.0.5 or newer |
| Create Simulated | 1.3 or newer |
| Architectury API | 13.0.8 or newer |
| DragonLib | 1.21.1-beta-3.0.28 or newer |
| GeckoLib | 4.8.4 or newer |

MCLib 20 ships inside the jar.

## Optional integrations

Read only when present, never required:

- **Veil** — dynamic point light for the locomotive headlight. Without it the lamps still light up and still emit block light, they just do not cast a moving glow.
- **Create: Aeronautics, Create: Propulsion, Create: Diesel Generators** — extra gauges on the locomotive panel.
- **Copycats+** — copycat materials in train blueprints.
- **Create Big Cannons, Railways, Burnt, CC: Tweaked** — compatibility layers; CC: Tweaked adds a train peripheral.

## Compatibility

This mod reaches deep into Create, Sable and Create Simulated with mixins. A new version of any of them can break it, and other mods that touch trains may not get along with it. If something breaks after a dependency update, that is the expected failure mode, not a bug report we can fix upstream.

## For developers

Java 21 and the Gradle wrapper. The Sable and Simulated jars are not in this repo:

1. Drop the Sable jar, and either the Simulated jar or the Create Aeronautics bundle, into `run/mods`.
2. Run `./gradlew runClient`.

Everything else resolves from Maven. Gradle unpacks the libraries it needs for compiling out of the Sable jar by itself.

`./gradlew build` produces the jar in `build/libs`. Pushing to the working branch does not build on its own; the indev workflow is started by hand and publishes a prerelease tagged with the commit hash.

Some assets are generated from scripts rather than drawn by hand, including the train lighting textures and models. Those scripts live in `tools/` and are ignored by git, so treat the committed PNGs and JSONs as the source of truth.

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

## Licensing

Three licences apply, and `LICENSE` spells them out:

- The original Loconautics code is **MIT**.
- The original Loconautics art, including the icon above, is **all rights reserved**.
- The bundled Create: Pantographs & Wires subsystem is **GPL-3.0-only**, by MrJulsen, upstream version 0.2.3-C6. Its text is in `LICENSE-GPL-3.0-Pantographs-and-Wires`. It keeps the `pantographsandwires` namespace on purpose, so existing PAW identifiers and saved wire networks stay valid.

## Thanks

- Lyc and MDLOP, development
- Basilforrealss, TugKanDeMan and Hatchet, art
- ZyxBe, MaxweLi, Bwah, Popochka, GoldenPants, Čipollø and Miat, testing
- The Create team, for the trains this is built around
- RyanHCode and the Sable team, for the physics
- Dimforge, for Rapier
- MrJulsen, for Pantographs & Wires
