# Loconautics Changelog

## Ver 0.1.22BETA (unreleased changes)

### Added
- Station and crossing blocks: a wooden bench, a wall clock, iron platform railing, a stone retaining wall, a steam-era water crane, a level crossing surface and a redstone-operated crossing barrier. The barrier lowers its arm while powered and raises it again when the signal clears, with a lever click on each move.
- Railway building blocks: station platform (full block, slab, stairs), platform edge coping with a white safety line and tactile strip, track ballast, timber sleepers and segmented tunnel lining. They are plain decorative blocks with no block entity, so a station can be built cheaply at any scale. Recipes, loot tables, tool tags and en/ru names are included.
- Catenary Section Insulator: right-click a contact wire with it to split the run into two independently fed and protected sections. Without one, a long run is a single section no matter how many substations touch it.
- Breaker protection is now visible and recoverable. A trip plays a lever click and sparks at the substation, the block's lamp turns red, and three failed auto-recloses lock the breaker out until a player right-clicks the substation to reset it.
- In-game training for the grid: Ponder scenes for the substation, the section insulator and the full substation-to-motor chain, plus three advancements (Power On, Section Break, Blackout) that follow the same order.
- Catenary substation: a kinetic block that turns shaft rotation into catenary power. It energises the connected run of contact wire, so a section only has voltage while its substation is turning. Capacity scales with shaft speed, and a section whose motors ask for more current than it can supply sags first and then trips its breaker, de-energising the wire until it recloses.
- The power grid understands both wire systems: the simplified contact wire block and Pantographs & Wires graphs. Sections are rebuilt from geometry, so placing or breaking a wire needs no extra bookkeeping. A level with no substation keeps the old always-live behaviour.
- Panel gauge group for the pantograph and electric traction motor: contact state, real catenary current in amps, catenary voltage and motor RPM. A separate gauge group covers the substation: load, voltage and demand versus capacity.
- Touching a wire is now only lethal while its section is actually energised. Dead, isolated and tripped sections are safe to touch.
- Wires built with Pantographs & Wires now shock players too. The old collision handler in `WireGraph` was fully commented out; it now uses the dedicated catenary shock damage, respects `wires.wire_entity_damage`, and ignores support wires, masts, Creative and spectator players.
- The overhead contact wire is now live in Survival: touching it kills the player with an electric spark sound and particles. Only the contact wire is dangerous — catenary masts and poles remain inert, and Creative and spectator players are unaffected.
- Train Blueprint item: right-click a straight track and the chosen train is placed and assembled on it at once. Blueprints are datapack files (`data/<ns>/train_blueprints/*.json`, palette + blocks, copycat materials set from the palette), so new trains can be added without code. Four drafts included: Diesel Locomotive, Electric Locomotive (two Pantographs & Wires pantographs on the roof, each over an electric traction motor), Passenger Car, Boxcar, plus large 5-wide / 6-high variants (Large Diesel, Large Electric, Panorama Car, High-Cube Boxcar). Copycats+ is an optional dependency.

### Fixed
- The new platform edge and sleeper blocks failed to register: `HorizontalDirectionalBlock` does not add its `facing` property by itself, so setting the default state during construction threw. Both blocks now declare the property explicitly.
- Air distributors sometimes sat at zero with a working compressor and a full air reservoir. Only the driver's brake valve fed the brake pipe, so a carriage without one could never charge it. A distributor now draws air from the local reservoirs itself when no driver's valve is present on the carriage.
- Block scanning outside a sub-level looked at the six direct neighbours only. A reservoir one block diagonally from the compressor or valve was invisible, so the compressor never started and the valve could not draw air. It now scans the full 26-neighbourhood.
- Broken brake pipe blocks left a stale pressure node behind; a replacement placed on the same spot inherited the old pressure. World clusters now merge when they come within range, lookups follow the merge, and removing a block drops its node.
- Reloading a world could latch emergency braking: the saved pressure and the in-memory bus disagreed on the first tick and looked like a sudden pipe rupture. The first tick after a restore no longer counts as a pressure drop.
- Replacing a neighbouring block no longer wipes the pressure stored in a running air compressor.
- The auxiliary reservoir lost only a fraction of the air its cylinder received. Air is now conserved when a service application is made.
- Driver's Brake Valve: lap (position 0) now really holds the brake pipe pressure. The passive pipe leak no longer runs in lap, so a lapped train no longer creeps into braking.
- Emergency Brake stop cock and Brake Hose Connector: the goggles pressure no longer reads 0 all the time (the pipe pressure is now synced to the client).
- Safety Unit: passing a green or yellow signal no longer trips the emergency brake. A signal now only counts as passed at danger if it was seen red from at least a few blocks away; a signal that flips to red as the car reaches it does not.
- Headlight beam: the beam texture was fully opaque, so the light cone rendered as a solid cream box in front of the lamp. It is now a soft translucent cone, and the cone widens away from the lens instead of narrowing to a slab.
- The floating marker glow is gone: a pure white point light sat in front of every consist and a red one behind it, both placed from the train bounds instead of from the lamps, so they hung in mid air. Only the headlight point light remains. The Marker Light blocks still light up and still emit their own block light, so the physical lamps are unaffected.

### Changed
- Pneumatic braking is considerably stronger. Peak service deceleration goes from 0.9 to 3.0 m/s2 and emergency from 1.6 to 6.0 m/s2 at the reference mass. The deepest service step now gives about 3.9 m/s2 and an emergency application 6.0 m/s2, instead of 1.2 and 1.6. The emergency cylinder is raised from 4.5 to 6.0 bar so it is stronger than full service rather than weaker.
- Air brake force now adds to a handbrake or dispatcher demand instead of being discarded by the maximum. Brake pad wear also sees the heavy service range instead of capping at full service.
- Air brake service positions 7 and 8 brake slightly harder (about 3.0 -> 3.2 bar and 4.2 -> 4.4 bar brake cylinder pressure). Positions 2-6 and 9 are unchanged.
- Locomotive Headlight and Marker Light redrawn: a banded glass lens inside a turned metal bezel, a brushed steel housing and a bolted mounting rail, and cold pale glass with a specular glint when the lamp is off. Previously the lens was a soft blob on a flat grey plate.
- The Headlight and the Marker Light are now one block, the Locomotive Light Plate: a small mounting plate with four sockets in a 2x2 grid. Click a corner with a lamp to fit it there, so up to four lamps share a block and a headlight can sit next to a buffer light. Shift-right-click a fitted socket to cycle headlight -> white marker -> red marker; right-click with an empty hand to switch that one lamp on or off.
- The train lighting controls now only drive the lit state of the lamps; the colour of each buffer light is whatever the player fitted, instead of being picked automatically from the car's position in the consist.
- Knuckle coupler strength raised: the draft rating goes from 45 to 65, the buff rating from 52 to 75, and the fatigue life from 600 s to 1200 s. A coupler now survives roughly twice the sustained pull before it gives up. Note that the instant-break ratio (2.2) sits above the force ceiling the joint can actually reach, so a coupler wears out rather than snapping; the ratings are the number that matters. All three are tunable in game with `/loconautics knuckle draftload|buffload|fatigue`.
- `/loconautics knuckle reset` now restores the shipped defaults. It used to restore a second hard-coded copy of the old numbers, which would have silently undone the new ratings.
- Veil is genuinely optional again. The headlight dynamic light referenced `VeilRenderSystem` directly while the mod metadata marks Veil as optional, so a client without Veil would have failed to load with a `NoClassDefFoundError`. The Veil code now lives in its own class that is only constructed when Veil is detected, and a broken or incompatible Veil falls back to no dynamic light instead of taking the client down.

## Ver 0.1.22BETA

### Added
- Create: Pantographs & Wires (MrJulsen, GPL-3.0) bundled into Loconautics: catenary/feeder/support/headspan wires, all masts, cantilevers, brackets, insulators, tensioning devices, the animated Pantograph, wires API, configs, recipes, models, lang (EN + RU). Keeps mod id `pantographsandwires`, so names, configs and old worlds stay compatible. Do not install the standalone mod alongside.
- Pantographs work on Sable train cars: position/orientation are projected out of the sub level and checked against the PAW wire graph on the server. A raised pantograph in real wire contact emits redstone 15 for the Electric Traction Motor.
- Access transformer for PAW client chunk classes (META-INF/accesstransformer.cfg).
- New required libraries: DragonLib, GeckoLib, Architectury API (MCLib is Jar-in-Jar).

### Kept
- The simplified Catenary Mast, Catenary Poles, Overhead Contact Wire and Pantograph blocks stay registered for old-world compatibility.

### Notes
- BlockGetter.clip mixins are merged into BlockGetterAdvancedSelectionMixin (no separate PAW BlockGetterMixin).
- Not yet compiled or tested in game.

## Ver 0.1.21BETA

### Fixed
- The Tall Railway Signal blockstate now includes the route indicator parts used by the Railway Signal, so a mounted Route Indicator is drawn with the mast.
- The hitbox of a Tall Railway Signal grows around a mounted Route Indicator, as it does for the standard signal.

### Changed
- Catenary masts, pantographs and contact wire have their own pixel-art textures (steel, dark steel, ceramic insulator, copper contact wire, messenger wire, dropper) instead of vanilla iron, copper, quartz and iron bars.
- Signal Lamp redrawn as pixel art: a new 16x16 item icon with hood, red lens and mount, and a new 16x16 lens texture with a dark bezel and glare, so the lens still takes the mode colour on the panel. Binding, the alarm modes and their thresholds are unchanged.

## Ver 0.1.20BETA

### Added
- Route Indicator can now be clamped to the mast of a tall Railway Signal, right under the head, instead of standing next to it. Right-click the signal with a Route Indicator item to attach it; right-click with an empty hand to cycle the symbol; sneak + empty hand takes it off and returns the item. The mounted indicator lights while the signal is not red; next to a Track Switch it shows that switch's branch number and stays dark until a branch is set. The signal's hitbox grows around the indicator, and breaking the signal drops the indicator too.
- The standalone Route Indicator block still works as before.
- Tall Railway Signal (Высокий светофор): a railway signal on a two block mast. The lower block is the real signal, the upper block carries the head and mirrors its aspect. Recipe: Railway Signal + iron sheet. A Route Indicator can be mounted on its mast (see above).

### Fixed
- Players no longer crouch by themselves in curves while standing in a car: the entity collision padding no longer reaches one block above the player.
- Railway, Dwarf and Shunting signals no longer turn 180 degrees on their own right after being placed: the facing derived from the track now matches the facing chosen at placement.

### Changed
- Driver Brake Valve positions 8 and 9 now brake harder than the other service steps (about 1.0 and 1.2 m/s2 instead of 0.9), still below emergency braking. Positions 2-7 are unchanged.
- `rail_signal` blockstate is multipart again (signal head + optional indicator part); new `route` and `route_lit` block state properties. Dwarf and Shunting signals cannot carry an indicator. Models are generated by `tools/generate_signal_assets.py`.

## Ver 0.1.19BETA

### Added
- Signal Distance Indicator (Индикатор расстояния до светофора): a panel part with four small lamps that fill up as the train nears the signal ahead (1 lamp beyond 120 blocks, 2 within 120, 3 within 60, 4 within 20), coloured by the aspect shown; goggles show the distance in blocks.
- Route Indicator (Маршрутный указатель): a lit box with digits 1-8 and left, right and straight arrows. Right-click cycles the symbol; next to a Track Switch it shows the number of the selected branch, next to a signal it lights while the signal is not red, and it also lights on redstone power.
- Cab Signal Repeater (Повторитель сигналов светофора): a panel part that fits any of the four slots of a Locomotive Gauge panel and repeats the aspect of the signal ahead of the train carrying the panel (red, yellow, yellow-green, green; dark when no signal is in range). No binding needed.
- Four-aspect automatic block signalling: Railway, Dwarf and Shunting signals and the Distant Signal now show green (3+ free sections), yellow with green (2 free), yellow (1 free) or red (occupied), derived from the next signal ahead. The yellow-green aspect lights both lenses (white on shunting signals). Can be turned off with the `fourAspectSignals` server config option.
- Shunting Signal (Маневровый светофор): a two-lens dwarf signal, white lens for green/yellow and blue lens for red, built on the same logic as the Railway Signal. Recipe: Dwarf Signal + lapis lazuli.
- The Ponder scene about block sections is now also available for the Dwarf and Shunting signals.
- Dwarf Signal (Карликовый светофор): a low, one-block three-aspect signal for yards and station throats. It shares the Railway Signal's block entity and behaviour (block sections, redstone lock, wrench modes, ComputerCraft peripheral) and has its own model, recipe and loot table.

### Changed
- Railway signals and signal repeaters were redesigned: a tall mast signal on a concrete foundation with a ladder, a number plate and a three-lens head (green, yellow, red from top to bottom) with a white-framed contrast board and a hood over every lens. Repeaters carry a yellow/black marker plate instead of the number plate.
- New Fresnel-style lens textures (lit and unlit variants); the active lens is emissive and glows in the dark. Textures and models are generated by `tools/generate_signal_assets.py`.
- Signal and repeater hitboxes now match the taller model; blockstates use plain variants instead of multipart.
- Item models of both signals got proper inventory/hand display transforms.

### Fixed
- Signal lamps mounted on control panels now use a dedicated, simple square pixel-art lens instead of the old generic switch-bulb model.
- Camera monitor items now bind to camera blocks in the early item-interaction path, so the camera's own right-click interaction cannot swallow the binding click.
- Air-compressor goggles now display the server's synchronized reservoir and distributor detection state instead of running a server-only sublevel scan on the client.
- Driver brake valve service positions 8 and 9 now lower brake-pipe pressure slightly further for firmer service braking.

### Verified
- The existing panel valve item already supports binding to a Driver's Brake Valve block. A control panel has four independent part slots, so up to four valve controls can be installed (subject to the panel's four-slot capacity).

## Ver 0.1.18BETA

### Fixed
- Safety Unit emergency trips now open the shared brake-pipe emergency exhaust; each triple valve detects the pressure collapse and applies emergency cylinder pressure up to 4.5 bar (100%).
- Emergency cylinder pressure now uses the full emergency-cylinder range for its percentage and braking-force calculation.
- Driver HUD no longer treats a stale train-physics `isBraked` flag as proof that the brakes are still applied; it checks actual cylinder pressure and active brake controls.
- Added the redesigned signal lamp item texture.

## Ver 0.1.17BETA

### Fixed
- Replaced damaged red, yellow and green railway-signal textures with valid complete textures.
- Added an interaction hint when a player right-clicks a security camera with an empty hand, explaining how to bind the camera monitor.


# Loconautics Changelog

## Ver 0.1.16BETA

### Added
- **Driver hints**: orange, silent HUD when the driver tries to move while blocked (stop-cock, emergency brake notch, derail, safety latch, dispatcher hold, red signal, brakes applied, low pipe pressure, open doors).

### Changed
- Network protocol version 88.


## Ver 0.1.15BETA

### Added
- Safety Unit: Red signal passed emergency-brakes on SPAD.
- Dispatcher: block section list; Close/Open signal via SignalOverrides.
- Dispatcher: session event journal.
- Distant Signal (signal_repeater) without splitting block sections.

### Changed
- Network protocol version 87.


## Ver 0.1.13BETA

### Added
- A dedicated three-aspect railway signal that uses Create's native track-signal boundaries and signal-edge groups to split a route into automatically detected block sections.
- Signal aspects show red for occupied/reserved Sable-train sections and invalid/unlinked signal boundaries, yellow for restrictive cross-signal paths, and green for clear sections. Redstone power can hold a signal at danger; a wrench cycles entry/cross-signal mode.
- Ponder training for selecting a track with the signal item, placing block-section boundaries, understanding signal aspects, and using redstone and the wrench.

### Changed
- Increased the mod version for the railway-signalling feature.


## Ver 0.1.10BETA

### Fixed
- Track-switch stands now claim junctions exclusively. A second stand cannot take control of a junction already held by another stand, and the claim survives chunk unload/reload.
- Retarder track now has its own Create track material, so extended track placement and curves retain the retarder track instead of silently becoming ordinary andesite track.
- Added loot tables for the catenary mast, electric traction motor, overhead contact wire, pantograph and sand storage. The catenary mast drops its pole item from the base part only.
- ComputerCraft route assignment now copies the route list instead of retaining a potentially shared mutable list.

### Changed
- Moved high-volume diagnostic messages across train physics, scheduling, portals, couplers, ropes and related systems from INFO to DEBUG.
- Guarded verbose wheel-slip and rail-selector diagnostics behind the debug-enabled check.
- Added stale-entry cleanup for the retarder-track chunk cache.
- Added Russian derailment-configuration and train-status translations, plus occupied-switch messages in Russian and English.
- Increased the Gradle JVM heap to 3 GB.
- The release workflow now skips assets already attached to a versioned release instead of overwriting existing release files.

## Ver 0.1.9BETA

### Added
- The locomotive status display now reports the mass of the locomotive carrying the display separately from the mass of the entire coupled consist. Both values are sampled from the train's physics sublevels and update as the consist changes.

### Fixed
- Air distributors now finish releasing the brake cylinder all the way to the commanded pressure after a stop-cock/emergency vent is closed. The previous release deadband could leave a tiny residual cylinder pressure (about 1%), holding the train after the brake pipe had recovered.

## Ver 0.1.8BETA

### Changed
- Wheelspin no longer forces a slipping bogey's surface speed down to a fixed near-zero value; spinning wheels retain the train's ground speed plus a controlled slip excess, so wheelspin does not become an artificial top-speed limiter.
- Adhesion loss under wheelspin is less punitive while remaining noticeable. A hard launch at maximum controller power still causes wheelspin; gradual throttle application and sanding remain the better way to start smoothly.

## Ver 0.1.5BETA

### Added
- Brake pad wear and temperature for air-braked carriages. Wear builds only while a moving carriage is braking; heat causes thermal fade, and fully worn pads provide no friction braking.
- Brake pad repair kit. Use it on a carriage's air distributor while the train is stopped to replace the complete pad set for that carriage.
- Brake pad wear and temperature are saved with the air distributor and survive world reloads. Server config can disable the system without erasing stored condition.
- Brake pad condition and temperature are shown in Engineer's Goggles.

### Changed
- Pneumatic cylinder pressure remains independent; pad condition scales only the resulting braking force.

## Ver 0.1.4BETA

### Bug Fixes
- Boiler parts can be targeted on their whole shape, not only the center.
- Railways boilers and smokeboxes now count as boiler bodies.
- Boiler lighting and shovel sounds play where the train is.
- A boiler with a steady water supply stays full, not a little short.
- The Creative Train Relocator no longer crashes the creative tab with a missing model.
- Scheduled steam trains no longer report no steam right after loading.
- Slow starts no longer play the wheel grinding sound.
- Safety valves stop blowing when their boiler is broken or gone.
- Steam Takeoff no longer darkens the blocks around it, untested.
- Pumps now pull water through a hose from an open pipe end.
- Pipes show moving fluid when a hose carries it.
- Raised smokestacks no longer turn black next to full blocks.
- Boiler bodies keep one even color next to other blocks.
- Lava buckets burned in a firebox leave their empty bucket.
- Boiler whistles stop blowing when their boiler is broken.
- Boiler parts on a train can be targeted on their whole shape.
- Carts no longer keep old roll, coupler and rerail state after a relocate or rerail.
- Copycat items no longer drop on the ground when a train crosses a portal.
- ISSUE 197: Bearing axle bogeys no longer crash the game when their model is not ready.
- Trains no longer jump or stall when they run off the end of a track.
- Unloaded trains stop at a dead end instead of running off it when loaded.
- Chat now says a car could not grip its track instead of no track.
- Parts on top of an upright boiler no longer float 8 pixels up.
- Cars no longer sway on their own over rail seams and junctions.
- Cars lean outward in curves and keep every wheel on the rail.
- Steady pushes no longer float a car above the rail.
- Bogey wheels no longer pull a leaning car back and forth.
- Bogeys roll with the car in both driving directions.
- Bogeys level out when the car stops leaning, with no sudden step.
- A rake that fails a portal crossing returns every car home, still coupled.
- Tanks, vaults and belts on a car keep their contents after a portal crossing.
- A rope with no holder drops as an item when a car crosses a portal.
- A rope to a body left behind is cut and dropped when a car crosses a portal.
- A car that cannot load after a portal crossing no longer leaves a ghost train behind.
- A rake with an unloaded coupled car is refused at a portal, not split.
- Long trains no longer slow the server down.
- A train saved while moving no longer jumps to another spot when the world loads.
- A train whose track was removed comes back off the rails on reload, not lost.
- Unloaded trains keep their car gaps after a reload and announce a departure once.
- A train that half leaves view parks as a whole instead of pulling cars with no body.
- Track observers see unloaded trains pass, unless the observer has a filter.
- Knuckles lock when a panel switch bound to them is turned on.
- Derailed cars no longer hang in the air when pushed or dragged while rerailing.
- Editing track near a train no longer resets its speed or makes it miss its station.
- A car with one loose bogey no longer fully derails when the track under that bogey breaks.
- Lopsided cars stop retrying the rerail after two quick roll offs, even after nearby track edits.
- Rerailed cars turn into place over a second instead of snapping the last few degrees.
- Derailed cars no longer rerail with one bogey left off the track.
- Chat says a car left a portal with no track instead of a raw text key.
- A strong plunger pull can lift a car off the rail again.
- A bogey that slips off later no longer loses its pull as if it ran off a track end.
- Cars lifted off the rail keep the speed they had instead of nearly stopping.
- The Physics Staff no longer throws cars off the rail with external force derail off.
- With curve derail off, cars no longer roll off the rail in curves.
- Cars drop off a track end right away instead of floating past it first.
- Breaking the track under a moving car drops it at once instead of two seconds later.
- A derail plays one crash, and the heavy thud waits until the car hits the ground.
- Chat says a car lost its bogeys instead of claiming the track is missing.
- The coupling stress warning reaches the driver when one bogey is pulled off.
- Cars thrown off with the physics staff keep rerailing instead of being called too lopsided.
- Derailed carts no longer twitch on the spot when only one bogey can reach the rail.

### Added
- Speed Limit Sign: a two-block-tall post sign that shows a speed limit. Wrench the sign for the next limit, the post for the previous one. Informative only.
- Boilers show a level in the goggles, set by their size and fire.
- Fuel quality sets the boiler fire limit, wood is weakest and coal blocks strongest.
- Redstone signal sets the boiler burn, 0 is full and 15 banks the fire.
- Boiler goggles show the power in use out of the total.
- Sneak on a working boiler to blow the train whistle.
- Steam whistles can sit on boiler bodies, firebox bodies and Steam n Rails boilers.
- Whistles sit on the round boiler, extensions included.
- Whistles on a boiler blow with redstone once it has pressure.
- Whistle sound and steam get stronger with boiler pressure.
- Panel parts can power any Redstone block listed in a datapack.
- Boiler Bogey drives steam trains from the analog controller.
- A shovel on a lit firebox door puts the fire out.
- Panel parts control the boiler burn, 0 burns full and 15 idles.
- Panel gauges can show how strong the boiler fire burns.
- A powered smart safety valve opens fully and blows off the pressure.
- Analog controller autofill reads the frequencies of the Boiler Bogey.
- Shift right click copies frequencies between the controller and the Boiler Bogey.
- Schedules run on trains driven by a Boiler Bogey.
- The firebox crackles like a blaze burner, and the sound follows its state.
- Schedules get a boiler fire entry that sets the burn.
- Fumes pile up in a firebox with no smokestack and burst out when the door opens.
- Flames burn inside the firebox and sparks fly out of the open door.
- Unloaded steam trains on a schedule stop when the fuel runs out, the owner gets told.
- Datapacks can set the fuel grade of any item.
- Lava buckets, blaze rods and blaze powder light the boiler.
- A config option scales how fast boilers burn fuel.
- Cold boilers lose their heat while the train is unloaded.
- Gauges can show the boiler level and the bogey power.
- The Boiler Bogey crafts from a Redstone Link, Boiler Tubes and Industrial Iron.
- A driving Boiler Bogey eases pressure down to 70 percent, keeping the valve shut.
- Railways smokeboxes hold water in a boiler, untested.
- A boiler that overpressures gives the Too Much Pressure advancement.
- Smokestacks show a placement ghost when you click a smokestack or boiler host.
- Hold Alt over a boiler body or firebox to see its water capacity.
- Single bogey cars lift their wheels on one side like other cars.
- The /loconautics lost command lists trains whose body went missing and can find them again.

### Changed
- Steam takeoff power follows the boiler level, 16384 SU per level.
- Boilers need flint and steel or a fire charge to light.
- Boiler failures only put the fire out, nothing explodes.
- Fireboxes join in a straight line of three, a fourth starts its own.
- Bigger boilers take longer to warm up.
- Fireboxes have the round boiler hitbox and stack by clicking an end.
- Fireboxes use the round boiler shape with the inside showing.
- Boiler bodies join a firebox at its back.
- Boiler parts like the smokestack and valve work on any side.
- The firebox is now the Firebox Body and shows its shell as an item.
- Smokestacks sit raised on a boiler, firebox body or Steam n Rails boiler.
- Boiler whistles stay quiet until pressure reaches 30 percent of burst.
- Boilers burn more fuel and lose pressure the more power is used.
- Boilers keep steam after the fire goes out and cool down slowly.
- Steam takeoff speed and power are always whole even numbers.
- The safety valve hisses in one steady sound, not chuffs.
- A venting boiler burns through its water and can run dry.
- Burns for shows the shorter of the fuel time and the water time.
- Boiler bogeys pull less when the steam pressure is low.
- Boiler goggles show level bars like Create, on any boiler body.
- Boiler goggles tell you to light the fire and add an output.
- The steam release when a train stops comes from the Boiler Bogey.
- The safety valve hiss is quiet below half open and louder when fully open.
- Parts on a Railways smokebox sit flush, round bodies lift them.
- The analog controller arrow points at the axle front and turns with your camera.
- The boiler bogey item icon shows the real bogey with its wheels.
- The firebox item icon shows the shell, core and door.
- The train wheel item icon sits centered in the slot.
- Unloaded trains now move and keep their car gaps the way Create trains do.
- Unloaded trains load back in once their track is in a ticking chunk (Create parity).
- Boiler bodies have new end caps and a reworked shell.
- Boilers count 3 fireboxes and 9 body blocks, extra ones are decorative.
- Boilers use more water when the bogeys draw more of the pool.
- Bound panel parts glint and name their block, shift right click unbinds them.
- Rope and Physics Staff lift limits are configs again, the staff one can be 0.
- A slow car stops at a track end like a Create train instead of running off.

### Ponder
#### Instrument Panel
- Added a scene for connecting panel parts to blocks.

## Ver 0.1.3BETA

### Bug Fixes
- Nozzle sockets no longer break when water flows over them.
- Panel parts keep their links when a panel is copied with a schematic.
- The diagonal ribs on boiler bodies no longer show mirrored.
- Hose Connectors no longer hold two Hoses.
- The scroll picker opens when you tap its key fast.
- Copycat headstocks show the full texture border at every height.
- Hose connectors on a pipe now fill the tanks at the end of that pipe.
- Stickers on one train car no longer crash the game.
- The game no longer crashes on load with Dye Depot installed.
- Hose knots at nozzles and connectors now match the winch hose.
- Rope connector hoses no longer show a second knot stacked at the end.
- The winch hose flow animation runs toward the winch when pulling fluid in.
- Creative tab section banners no longer vanish when Bits n Bobs is installed.
- Schematics keep the copied block on buffers, knuckles and headstocks.
- Hoses between two trains stretch without pulling either car.

### Added
- Boiler bodies come in five red styles.
- Buffer colors and the knuckle or screw link pick from the scroll menu.
- Boiler bodies come in four metal colors from Create.
- Tubes, iron sheets and a fluid tank craft a boiler body.
- Any dye or a metal ingot recolors a boiler body.
- Nozzle handlebars fold in partway while a Hose holds the nozzle.
- Held blocks with a scroll picker show their key above the name.
- Copycat headstocks, knuckles and buffers connect textures with each other.
- Pick block on a copycat gives the copycat, sneaking gives its block.

### Changed
- Hose nozzles have a new model, and hoses end in a new knot there.
- Bound panel controls show the name of their block on the hotbar.
- Hose knots, strands and the winch reel have new textures.
- Ropes and hoses end in a knot at connectors.
- Nozzle sockets place their lid hinge on the side you aim at.
- A wrench turns nozzle sockets around the face you click.
- Valves craft 8 at a time, with the rod in the middle.
- All panel parts craft 8 at a time.
- The gauge needs a reinforced iron sheet and the button takes any button.
- Copycat headstocks come from zinc ingots at a stonecutter, 4 each.
- The knuckle and screw link take a copycat headstock in place of a panel.
- The creative tab shows the red ribbed boiler body.
- Colors follow one order from white to pink in the tab and pickers.
- Hose nozzle handlebars fold in when the nozzle docks.
- Item icons for the knuckle, buffer and nozzle sit centered.
- The boiler body is now the Industrial color on every kind.
- Boiler bodies list by color then kind in creative search.
- Knuckles and screw links craft 2 at a time.
- Industrial recipes take Create fluid pipes.
- Nozzle sockets craft 2 at a time.
- The casing and bogey picker key is V by default, not C.
- Copycat headstocks, knuckles and buffers take the sound of their block.
- The copycat headstock joins the knuckle in the coupler scroll menu.
- The mod needs Sable 2.0.5 or newer to load.

### Removed
- The red dye recipes for the analog controller, dashboard and conductors hat.

### Ponder
#### Hose Winch
- Changed all hose scenes, rebuilt from scratch.
- Changed the reeling scene to show the hose paid out and hauled in.
- Added a scene for letting the winch spin free.
- Changed the running a hose scene to show the line preview.
#### Hose Connector
- Added a scene for linking Fluids and one for Rope Connectors.
- Added a scene for linking fluids with connectors.
- Added a scene for extending hoses with rope connectors.
- Changed the rope connector scene to show a long run of connectors.
- Added a scene for how far a pump pushes Fluids.
#### Nozzle Socket
- Added a scene for docking nozzles.
- Changed the docking scene to show sockets with and without a tank.
- Added a scene for watering boilers through a socket.
#### Hose Nozzle
- Changed the nozzle scene to show holding and docking it.
- Removed the spraying scene.
#### Hose
- Changed the pumping scene to run through the new winch setup.

## Ver 0.1.2BETA

### Bug Fixes
- Bearing Axles above or below a bogey no longer drive it.
- Bearing Axles on the side of a bogey no longer drive it or turn it gray.
- The Analog Controller lever and speed bar now move outside trains.
- The Analog Controller lock keeps the current level.
- Leaving the Analog Controller lets its power decay instead of dropping to 0.
- The Hose Winch never gives more than 256 SU, at any speed.
- Dedicated servers let you place blocks again, right clicks no longer throw errors.
- The frequency trash button clears every frequency when you close the screen.
- Connecting a winch hose uses up the hose item in survival.
- Mekanism and other mods load again, the broken dye tags are gone.
- The game starts alongside the Destroy fork instead of crashing on load.
- Panels on moving trains show up and animate again.
- Valve gauges linked to an engine no longer crash the game without Propulsion installed.
- Joining a server with cables or hoses in view no longer crashes the client.
- Copycat blocks keep their item when a train crosses a portal.
- Analog controllers, bearing axles and transmissions keep their frequencies in schematics.
- Trains driven from a cab facing against the track reach full speed again.
- The world no longer crashes when a transmission loops back on itself.

### Added
- Transmission can be crafted from an analog transmission, redstone link and iron block.
- Bearing Axle can be crafted from a gearshift, redstone link and iron block.
- Gauge Lever sets Transmission speed and Gauge Switch sets its direction, bind with sneak click.
- Levers can be placed on the Transmission sides.
- Kinetic blocks show their stress impact or capacity in the item tooltip.
- Russian translation for the mod.
- German translation for the mod.
- Conductor hats change color with the scroll picker.
- Conductor's Goggles come in all 16 colors and show Create goggle info.

### Changed
- The Transmission and Bearing Axle menus only open with empty hands.
- Analog Controllers raise their output one level at a time and step back down.
- Analog Controller levels rise and fall slower.
- The Turntable Bearing trigger is a scroll panel on the block now.
- Spanish translation covers far more of the mod.
- Shears cut hoses but no longer cut steel cable.
- Nozzle spray wastes a quarter of the fluid it used to.
- Hose nozzles only grab when both of your hands are empty.
- Wrenches remove cables and hoses on a crouch right click.
- The train relocator moves trains out of portals and across dimensions.

### Removed
- The 16 colored hand brakes, the plain Handbrake stays.

### Ponder
#### Transmission
- Added five scenes for speed, direction and frequencies.
#### Bearing Axle
- Added five scenes on building and assembling a locomotive.
- Changed the assembly scene to show Sable train assembly and parking.
- Added a scene that shows how the axle marks the front.
#### Analog Controller
- Added two scenes on driving it and binding its frequencies.
#### Turntable Bearing
- Added eight scenes for the bearing, from assembly to parking and maneuvers.
#### Train Casing
- Added a scene for picking, placing and assembling bogeys into a train.
#### Bogey
- Added a scene for fitting a shaft through a bogey.
#### Dashboard
- Added a scene for the Dashboard.
#### Instrument Panel
- Added scenes for the part Interface and part looks.
- Added a scene for the Glass case.
- Changed the parts and controls scenes to show each click with its item.
