# LivingCities Changelog

All notable changes in chronological order (newest first).

---

## [0.15.0] — 2026-12-26 • Style C Redesign & Interactive Furniture

- **SemVer Transition:** transitioned from legacy Stage 14.1 RXX numbering to Semantic Versioning (0.15.0).
- **Dynamic Lobby Bulletin Board (notice_case):** right-click for a live district digest (city/apartment info via CityLookup, calendar date/time, real-time weather, and a real Job of the Day from JobService with hourly wage, shift hours, and nearest workplace distance); Shift + right-click sets a live GPS waypoint or opens the Job Center. The 3D corkboard automatically switches its mounted weather card (Clear / Rain / Thunderstorm) and 8 readable profession flyers (Janitor, Courier, Cook, Construction Worker, Cashier, Medic, Police Officer, Farmer) via BlockState + multipart.
- **Workout Streak & Combo System:** server-side 5s cooldown, set counter (#1, #2, ...), 2-minute combo streak (sets >= 3 grants Strength II / Speed II, golden COMBO! suffix, and HAPPY_VILLAGER particles), plus memory-leak cleanup on logout and server stop.
- **Interactive Water Cooler (water_cooler):** right-click with an empty hand for a refreshing glass of cool spring water (short Regeneration boost, drink sound, splash particles, 10s cooldown); right-click with an empty bottle still fills it.
- **Full Localization (en_us & ru_ru):** migrated all new workout, bulletin board, and water cooler messages and tooltips into LCLang and LCTranslations.
- **Style Discount & Atelier Shoplifting:** wearing 1 atelier garment gives -5% at city shops/cafés; full outfit gives -10%, with fitting sessions, witness confiscation, and security camera fines.
- **32×32 Euro Currency & Strict R39 Intercom:** redesigned all 4 Euro coins, 6 matte engraved banknotes, and entry_panel / entry_panel_on.
- **Style C Realistic 3D Models & HQ Textures (zfight = 0, optimized 256×256 / 512×256 atlases):**
  - *Park & Playground:* pull_up_bar (full player-height scale + aligned hitbox), park_stepper, park_swing, sandpit, spring_pony.
  - *Building, Office & Police:* porch_light, parcel_locker, air_unit, notice_case (modular dynamic), police_terminal (OFF/ON), water_cooler (translucent 19L bottle), office_stamp (OFF/ON).
  - *Retail & Workshop:* harvest_crate, magazine_rack, pantry_rack, builder_bin, tool_cart, tool_wall, vise_bench, workbench (all 6 wood species with smooth 64×64 grain).
  - *Botanicals:* all 8 potted plants redesigned with bespoke 3D foliage and pots (plant_ficus, plant_monstera, plant_cactus, plant_palm, plant_fern, plant_flowers, citrus_planter, garden_cypress).

## Stage 14.1 R41 • Working garment rails

Use clothing on either hanger, or take it with an empty hand. Twelve tops and four pairs of trousers use ordinary equipment slots. Garments have no armor bonuses. Shop stock is available through the existing clothing store. Each generated rail receives two removable pieces once. Player installations start empty. Run `node tools/atelier/rail.js out/rails` before regenerating item models. See the [R41 guide](STAGE14.1-R41.ru.md).

## Stage 14.1 R40 • Modular garment rails

Place adjacent racks at the same floor level and facing, or use the side of either half to extend a rail. A rack measures 16 × 29 × 10 model units. Run `node tools/atelier/rail.js out/rails` for the new models. The previous single-block design remains available for obstructed legacy locations. See the [R40 guide](STAGE14.1-R40.ru.md).

## Stage 14.1 R39 • Street fixtures and terminals

R39 updates existing objects in place, including the two benches, lamp, post, traffic signal, fire hydrant, ATM and all three vending machine finishes. The effect library distinguishes cabinet, hollow metal, timber and cast iron. Successful seating, ATM actions and dispensing use context-specific cues. For editable models run `node tools/streets/generate.js out/streets` after legacy model generators. Assets are included in source control. See [R39](STAGE14.1-R39.ru.md) for a manual client checklist.

## Stage 14.1 R38 • Tailor shop

The existing clothing store now uses the approved R37 sewing machine and clothes rail, a matching cutting station, fabric shelves, window mannequins, mirrors, a changing booth and new retail finishes. Existing block IDs, properties, inventories and city layouts are preserved. In a disposable world, stand facing south on empty ground and run `/place template livingcities:atelier ~-5 ~ ~3`. It replaces blocks in the target area.

Build with Java 21 and the included Gradle wrapper. See the [Russian guide](STAGE14.1-R38.ru.md) and [file changes](CHANGES-stage14.1-R38.ru.md).

All runtime assets are checked in. To regenerate with Node.js 18+, run `node tools/atelier/generate.js out/atelier` before `.\gradlew.bat runData`. The full furniture generator invokes the same Node script. The desktop sewing machine and rail are authored in `samples.js`. The scene and item exports use the same clipped surfaces as the game. The existing cash register display is authored in `tools/furnigen/market_textures.py`.

R37 was a standalone visual study. The earlier releases below describe the history of the project.

## Stage 14.1 R36 • Citizens

Living Cities residents now wear modular, fully modelled outfits. Identity fields remain compatible with older worlds. A single shared texture serves residents and portrait views. See the [Russian release guide](STAGE14.1-R36.ru.md) and [file changes](CHANGES-stage14.1-R36.ru.md).

On flat, open ground, try `/lc citizen preview 1` through `/lc citizen preview 16`. Pairs 5 and 13 are children, 6 and 14 are elders, and 7 is a police patrol. Use `/lc citizen preview` for Lev and Mira or `/lc citizen preview clear` to remove your temporary pair. No additional mod is required.

The runtime assets are checked in. Run `node tools/citizens/generate.js out/citizens` with Node.js 18+ to rebuild them together with 34 editable Blockbench figures and a standalone viewer. When modifying `OutfitSamples` or `CitizenStyle`, update the sample snapshot first. Run these commands from the project root in PowerShell with Java 21.

```powershell
.\gradlew.bat runData
$deps = Get-Content build/moddev/dataLegacyClasspath.txt
$cp = @('build/classes/java/main', 'build/moddev/artifacts/neoforge-21.1.255-merged.jar') + $deps
java -cp ($cp -join ';') tools/citizens/ExportSamples.java
node tools/citizens/generate.js out/citizens
```

The following release sections describe earlier versions.

## Stage 14.1 R36 Preview

Use `/lc citizen preview` on flat, open ground to inspect Lev and Mira. The two adult outfit studies remain stationary for five minutes of active ticks. `/lc citizen preview clear` removes your pair early. Regular residents still use the R35 appearance system. No extra mod is needed. See the [Russian setup guide](STAGE14.1-R36-preview.ru.md).

The generator in `tools/citizens` produces the game meshes, two texture atlases, an offline turntable and two editable Blockbench models. Run `node tools/citizens/generate.js out/citizens` with Node.js 18 or later.

## Stage 14.1 R35

Shopfronts refreshes the existing clothing store and its tailoring corner. Placed garment rails, mannequins, mirrors, sewing machines and counters keep their IDs. The sewing machine now fits on a tabletop. Existing buildings keep their layout. New detailed v3 shops get illuminated signs, staffed checkout displays and themed sales floors. Right-click either half of the fitting curtain, a sign or the wrapping supplies with an empty hand. Shop offers and prices are unchanged.

Try `/place template livingcities:atelier ~-5 ~ ~3` and `/place template livingcities:retail ~-10 ~ ~12` on clear ground south of you in a test world. Placement overwrites blocks. See [R35 setup and controls](STAGE14.1-R35.ru.md).

## Stage 14.1 R34

Balconies adds street-facing balconies with railings, flower boxes, sliding windows, laundry racks, folding awnings and rainwater pipes. New v3 apartments check for a clear route to the exterior wall after furnishing. Use an empty hand to right-click the window, awning or rack. The linen is decorative. Drips are local rain effects. Try `/place template livingcities:balcony ~-6 ~ ~3` on a clear 13 × 9 × 6 site south of you. The rear stair leads to the upper floor. See [installation and controls](STAGE14.1-R34.ru.md).

## Stage 14.1 R33

At the Entrance adds a two-way call indicator at apartment entrances, parcel storage, a local bulletin board, a porch light, an animated AC fan, brickwork, terrazzo and a grate. Wide lots can accommodate exercise equipment and a swing or a small play area. Right-click the panel, then answer the handset on the other face of the wall within eight seconds. Calls leave existing door and property access unchanged. Try `/place template livingcities:entry ~-5 ~ ~3` on a clear 11 × 5 × 7 site south of you. See [installation and controls](STAGE14.1-R33.ru.md).

## Stage 14.1 R32

Courtyard adds a playable swing and roundabout, a slide, sandpit, spring pony, pull-up bar, stepper and two rubber tiles. Right-click a swing frame to ride. Hold forward to pump, back to brake or sneak to dismount. Try `/give @s livingcities:park_swing` or use `/place template livingcities:play ~-5 ~ ~3` on a clear 11 × 4 × 7 site south of you. See [installation and controls](STAGE14.1-R32.ru.md).

## Stage 14.1 R31

Green City adds planted borders and a working two-tier fountain to detailed parks and squares. Street beds use local climate and district information. Right-click either bowl to switch the jets and light. Preview the courtyard with `/place template livingcities:garden ~-4 ~ ~3` on an empty 9 × 3 × 6 site facing south. See [installation and controls](STAGE14.1-R31.ru.md).

## Stage 14.1 R30

Kvartal brings three working scale models to real estate agencies in detailed cities. Select a model to browse homes, apartments or commercial properties. Use plain paper on a model in town for a listing sheet and a temporary marker at the nearest available entrance. Place the demo with `/place template livingcities:estate ~-5 ~ ~3` on an empty 10 × 5 × 6 site facing south. See [installation and controls](STAGE14.1-R30.ru.md).

## Stage 14.1 R29

Address Bureau updates city halls and job centers in detailed cities. The kiosk uses the original job listings and application flow. Click a symbol on the directory for a temporary waypoint or use plain paper on the stamp to print a shareable address card. Place the demo with `/place template livingcities:civic ~-5 ~ ~3` on a clear 10 × 5 × 6 site facing south. See [installation and controls](STAGE14.1-R29.ru.md).

## Stage 14.1 R28

Rotor adds six production cells to detailed full-size factories. Press metals, mill them back into components or weld iron bars. Each click runs one batch. The receiving and dispatch bins come from Strela. Place the demo with `/place template livingcities:rotor ~-5 ~ ~3` on a clear 11 × 5 × 6 site facing south. See [installation and controls](STAGE14.1-R28.ru.md).

## Stage 14.1 R27

Strela introduces a manual sorting conveyor, receiving and dispatch bins, a loading beacon, a pallet truck, pallet loads, modular racks and a depot sign in new detailed warehouses. Use the conveyor with an empty hand to transfer the first stack or hold a sample to select an item type. The entire stack must fit. Each rack level has two visual loadouts. Face south on a clear test site and use `/place template livingcities:depot ~-4 ~ ~3` to place a 10 × 5 × 6 demo. See [installation and controls](STAGE14.1-R27.ru.md).

## Stage 14.1 R26
Hotel Lyra adds a working front desk, bell, two-block sign, luggage cart, suitcase, personal safe, electronic door, privacy sign and keycard to newly generated detailed hotels. Use an empty hand at reception, present the blank card at a vacant room and return it at any desk in that dimension to check out. A stay is free and has no timer. The safe opens the player's Ender Chest. Luggage is shared. Face south on a clear test site and use `/place template livingcities:hotel ~-4 ~ ~3` to place a 10 × 5 × 7 sample. See [installation and controls](STAGE14.1-R26.ru.md).

## Stage 14.1 R25
Virage replaces the concrete pump islands in newly generated detailed gas stations. The tire service area has an air compressor, a spare wheel with a working valve, a tool chest, a wall panel and a portable work light. The pumps run a two-second meter test with no fuel or payment. Face south on a clear test site and use `/place template livingcities:forecourt ~-4 ~ ~3` to place a 10 × 5 × 6 display. See [installation and controls](STAGE14.1-R25.ru.md).

## Stage 14.1 R24
LC Bank adds a modular counter, a teller window with a bell, a cash counter, a banker’s lamp, a wall sign and shared deposit drawers to new detailed branches. The ATM and safe keep their original IDs. Face south on a clear test site and use `/place template livingcities:bank ~-4 ~ ~3` to place a 10 × 5 × 7 display. See [installation and controls](STAGE14.1-R24.ru.md).

## Stage 14.1 R23.1
Riverside adds seven reusable material samples, new artwork and geometry for the dispatch drawers, the hose reel and the breathing apparatus, and a compact 5 × 4 × 3 test scene. Face south and use `/place template livingcities:materials ~-2 ~ ~3` on a clear test site. See [visual standards](ART_STANDARD.ru.md) and [installation and commands](STAGE14.1-R23.1.ru.md).

## Stage 14.1 R23
Fire Station 03 brings a modular parked engine, manual call points, a dispatch console, a functional hydrant and hose reel, an extinguisher, an air supply and workshop storage to newly generated fire stations with detailed interiors. Use `/place template livingcities:fire_station ~-5 ~ ~3` on a clear test site. The display occupies 12 × 5 × 9 blocks along X, Y and Z. [Installation, controls and assembly](STAGE14.1-R23.ru.md).

## Stage 14.1 R22.1
Riverside adds two working lockers for patrol officers and firefighters and updates the existing armory locker in place. All three fit together in the same world and have 36 slots each. Use `/place template livingcities:riverside ~-4 ~ ~3` on a clear test site. [Installation and commands](STAGE14.1-R22.1.ru.md).

## Stage 14.1 R22
Police stations gain a dispatch counter, duty terminals, cameras, radios, investigation boards and equipment storage. The school backpack is smaller and keeps its nine slots. The scale check in tools/artcheck/scale.py uses the game meshes directly. [Showcase templates and checks](STAGE14.1-R22.ru.md).

## Stage 14.1 R21
New schools have student desks, a separate teacher station, interactive chalkboards and a weekday bell. Pupils skip staff and cafeteria seats. Includes a science lab, lockers, backpacks, revised globes and books, and 12 new sound events with 25 original clips. [Showcase templates and checks](STAGE14.1-R21.ru.md).

## Stage 14.1 R20
Hospitals now have medical beds, IV stands, carts, bedside cabinets, animated monitors and X-ray viewers. Pharmacies sell bandages and first aid kits. Adds ten original sound events, including feedback for the medic shift. [Showcase templates and checks](STAGE14.1-R20.ru.md).

## Stage 14.1 R19
Cafés and bakeries now feature staffed counters, pastry cases, menu boards, serving trays, seating and pendant lights. Buy a croissant, a glazed donut or a takeaway coffee. Includes five new sound events with 12 original clips. [Showcase templates and checks](STAGE14.1-R19.ru.md).

## Stage 14.1 R18.1
Custom sound effects for shops, appliances, home interiors and leisure. Includes 75 new events with 130 original mono Vorbis clips and English and Russian subtitles. The optional generator and offline preview are in tools/soundgen. [Installation and audio checks](STAGE14.1-R18.1.ru.md).

## Stage 14.1 R18
Updated 16 shop items and grocery store interiors. The register opens the counter below it. Try livingcities:market for the shop and livingcities:market_finishes for the full selection. [Setup and verification](STAGE14.1-R18.ru.md).

## Stage 14.1 R17.1
Both TVs have a centered pedestal and a slimmer bezel. The fruit bowl now holds four solid fruits. Place livingcities:tv_bowl to try all three items. [Setup and verification](STAGE14.1-R17.1.ru.md).

## Stage 14.1 R17
Updated office furniture and electronics, including 25 item variants. Use livingcities:office for a furnished study or livingcities:workstations for all finishes and display states. [Setup and verification](STAGE14.1-R17.ru.md).

## Stage 14.1 R16
The bathroom update adds folding shower doors, a mosaic bathtub, a recessed sink, a shelf mirror, a toilet and a front-loading washer. Place livingcities:bathroom to try all six together. [Setup and verification](STAGE14.1-R16.ru.md).

## Stage 14.1 R15
New beds, wardrobes, nightstands, table lamps and floor lamps. Use livingcities:bedroom for a furnished display and livingcities:bedding to compare the finishes. [Setup and verification](STAGE14.1-R15.ru.md).

## Stage 14.1 R14
Redesigned sectional sofas, armchairs, TVs, media stands and dressers. Use livingcities:living_room for a furnished display and livingcities:upholstery to compare all eight colors. [Setup and verification](STAGE14.1-R14.ru.md).

## Stage 14.1 R13
Six cabinetry and shelf models in six finishes, with a matching countertop for the sink and dishwasher. Use the optional livingcities:cabinetry template to compare all 36 variants. [Setup and verification](STAGE14.1-R13.ru.md).

## Stage 14.1 R12
New stove, oven, range hood, dishwasher and sink models. The optional livingcities:kitchen template places a complete display kitchen. [Setup and verification](STAGE14.1-R12.ru.md).

## Stage 14.1 R11
New microwave, toaster and refrigerator models cover all nine existing finishes. [Setup and verification](STAGE14.1-R11.ru.md).

## Stage 14.1 R10
The countertop blender now has a graduated jug, fruit pieces, a handle and a control panel. [Setup and verification](STAGE14.1-R10.ru.md).

## Stage 14.1 R9
The electric kettle has a new spout, handle, lid and water gauge. [Setup and verification](STAGE14.1-R9.ru.md).

## Stage 14.1 R8
The countertop coffee machine has a new body, controls and cup in all three finishes. [Setup and verification](STAGE14.1-R8.ru.md).

## Stage 14.1 R7
The property agency board has a raised key and two pinned listings. [Setup and verification](STAGE14.1-R7.ru.md).

## Stage 14.1 R6
The original `trash_bin` ID uses the restored metal design. This includes bins saved in R5.
The three R5 finishes now belong to `wheeled_bin`. Newly generated streets select bins by district.
The street pass also updates paving, asphalt, drains and road markings. Update all LAN clients.
See [R6 setup and verification](STAGE14.1-R6.ru.md).

## Stage 14.1 R5
Four new shelter pieces are placed by modern street generation. Existing neighborhoods keep their previous
layout. To preview the pavilion, use `/place template livingcities:bus_shelter ~2 ~ ~2` on a clear, flat
6 x 2 plot with three free blocks of height. The timetable is decorative. All LAN clients should update.
See [R5 setup, resource generation and verification](STAGE14.1-R5.ru.md).

## Stage 14.1 R4
The traffic signal and modular steel pole are generated by `python tools/modelgen/signals.py`.
See [R4 installation and checks](STAGE14.1-R4.ru.md). This update changes client assets only.

## Stage 14.1 R3
Park and city benches share the bench POI and seat behavior. Wooden and blue mailboxes use the same
property storage. The new blocks have their own items and recipes. All LAN players should update to
0.14.1-r3 and disable any older preview packs. See [the R3 guide](STAGE14.1-R3.ru.md) for testing.
Generate furniture before running the four street generators listed there. The optional server suite
runs via `./gradlew -Pstage14Tests runGameTestServer`. Use a separate normal `build` for distribution.

## Stage 14.1 R2
This visual revision updates the street set, key, card and three furniture models in all six wood finishes.
It includes the earlier UV corrections. No additional content mods are required. See [the test guide](STAGE14.1-R2.ru.md)
for resource pack installation, in-game checks and the model generation order.

---

## Graphics pilot (Stage 14.1)

Five visual samples share the original item and block IDs. Install the release JAR alone or test the preview resource
pack on 0.14.0. The pack contains only changed client resources. Remove it before using the 0.14.1 JAR.
See [STAGE14.1.ru.md](STAGE14.1.ru.md) for placement commands and a manual checklist.

From the project root, using Python 3 and Pillow, run the following separately as needed. Back up hand edits
first. Regenerating furniture replaces the contents of the furniture model directory.

```text
python tools/modelgen/park_bench.py
python tools/modelgen/street_set.py
python tools/furnigen/generate_furniture.py
python tools/artcheck/audit_models.py --json audit.json --markdown MODEL_AUDIT.ru.md
python tools/artcheck/catalog.py --before ../Stage14/LivingCities --comparison comparison.png --output catalog.html
python tools/artcheck/blockbench.py out/blockbench
```

The catalogue's --before and --comparison options are optional. Provide the original project root and a comparison
board PNG to enable side-by-side previews. The audit checks local asset references, UV spans and a subset of
coplanar faces. Inspect candidate overlaps in the client before modifying geometry.

## Street conversations and outings (Stage 14)

Free walkers within 24 blocks of a player can pause for a two-line exchange. The server chooses a nearby
partner in sight and a topic based on the time, weather, location, age, mood and personality. Each turn lasts
three seconds at 20 TPS. The speaker gestures, the listener nods and their usual goals resume afterwards.
Right-click either citizen to take priority. Conversations do not occupy player dialogue slots or change
relationships. The transient line id travels in entity metadata. Use 0.14.0 on both LAN clients (protocol 14).

* On flat, open ground run `/lc citizen chat` with cheats to create two temporary passers-by three blocks ahead.
  This preview also works outside a city. The pair joins normal pedestrian cleanup after the exchange.
* In `livingcities-common.toml`, `citizens.streetChatChance` is the base chance of looking for a partner each
  second (0.32 by default, 0 to disable spontaneous conversations). `citizens.streetChatCooldown` is the minimum
  break in seconds (45 by default). These settings do not disable the preview.
* Each client may hide the bubbles via `hud.streetBubbles` in `livingcities-client.toml`. Speech is localized
  per viewer and never sent to the chat log. Bubbles fade out at 12 blocks.
* Off-duty residents can pause by park benches or visit squares. Lunch breaks favour nearby café chairs.
  The routine checks ground-floor seats against loaded blocks, occupancy and rain and falls back to local
  options when needed. These are ambient visits, with no charge or inventory transaction.
* A route change clears old navigation. Interrupting a shopping trip frees the counter. Street corners and
  bench stops now pause a pedestrian before the next stretch of sidewalk.

Run the GameTests separately from a normal build. The test property includes test sources and the plaza
template in the development run only when set. Omit it for `runData`, `runClient` and `build`.

## More furniture (Stage 13)

73 new furniture types (about 230 new blocks with all colours and woods) in the furniture store, the home edit mode
and the creative tab, and a new catalog section **Leisure & Hobby**. All models and textures are original
(`tools/furnigen/stage13_models.py`, `tools/furnigen/furniture_textures.py`).

* **Decorative:** rocking chair, bean bag, ottoman, gaming chair, side and round tables, crib, toy box, vanity table,
  dressing mirror, coat rack, shoe rack, kitchen island, blender, fruit bowl, spice rack, dishwasher, bath mat,
  toilet paper holder, bathroom cabinet, dryer, laundry basket, game console, TV stand, chandelier, candle holder,
  vases, globe, photo frames, stack of books, aquarium, wall calendar, wall shelf, statue, safe, corkboard, server
  rack, shopping cart, magazine rack, mannequin, pool table, easel, picnic table, planter, garden gnome, bicycle,
  doghouse, garden lamp. Many have storage (toy box, vanity, dishwasher, safe…) or light.
* **Working pieces** (right-click):

| Piece | What it does |
|---|---|
| Workbench | 3×3 crafting grid |
| Sewing machine / Drafting table | Loom / cartography table |
| Stove, microwave, built-in oven, grill (lit), fire pit (lit) | Right-click with raw food to cook it (smoker/campfire recipes); short wait `cookCooldownTicks` |
| Kitchen and bathroom sinks, bird bath / water cooler | Fill a bucket or a glass bottle with water / a bottle |
| Coffee machine / Kettle | Coffee: Speed + Haste; tea: Regeneration (+1 food) |
| Vending machine / Gumball machine | Buy a random snack / sweet berries (cash first, then your own debit card) |
| Arcade machine | Paid game with a score; a high score gives experience |
| Dartboard | Throw three darts, see the score |
| Treadmill, exercise bike / punching bag, dumbbell rack | Training: costs food, gives Speed / Strength |
| Piano, guitar, drum kit | Play notes; the pitch follows where you click (drums: bass, snare, hi-hat by height) |
| Radio (switch on) | Plays music disc songs one after another until switched off or broken |
| Grandfather clock, wall clock / wall calendar | Shows the time and weekday / the day and days until the weekend |
| Kitchen bin, paper shredder | Opens a bin; whatever is inside when you close it is destroyed |
| Fireplace, fire pit (switch on) | Flames and smoke; players within `warmthRadius` thaw and heal slowly |
| Bookshelf, tall bookcase | Power an enchanting table like a vanilla bookshelf |

Balance values are in the `furniture` section of `livingcities-common.toml`: `snackPrice`, `gumballPrice`,
`arcadePrice`, `arcadePrizeChance`, `arcadePrizeXp`, `cookCooldownTicks`, `coffeeSeconds`, `teaSeconds`,
`workoutSeconds`, `workoutExhaustion`, `warmthRadius`, `warmthHealing`.

**City generation (version 3).** Cities generated from 0.13.0 on (`GEN_VERSION = 3`) use the new pieces: bedrooms get
vanities, mirrors, coat racks, rocking chairs, guitars, easels, toy boxes and cribs; living rooms fireplaces, aquariums,
pianos, grandfather clocks, game corners and chandeliers; kitchens dishwashers, coffee machines, kettles, blenders,
fruit bowls and spice racks; bathrooms bath mats, cabinets and laundry; walls clocks, shelves, calendars, dartboards and
corkboards next to the paintings; offices water coolers, shredders, printers, safes and server racks; police and fire
stations gyms, arcade and pool tables; receptions, schools, cafés, shops and gas stations vending and gumball machines,
magazine racks, shopping carts and mannequins; gardens picnic tables, fire pits, planters, gnomes, bird baths,
doghouses, bicycles and garden lamps. The furniture store showroom shows the new set too. Cities that already exist
keep their version (1 or 2) and are built exactly as before, also in chunks generated later.

## City architecture (Stage 12)

Cities generated from version 0.12.0 on use a new, modern style (generation version 2). Cities that already exist in a
world keep their original style – also in chunks generated later – so old saves load unchanged.

* **Height gradient** – glass and frame towers downtown, mid-rise apartments and hotels around them, shops and
  pocket parks in the commercial ring, low-rise houses with flat orange roofs on the outskirts.
* **Building variants** – every building type has at least three clearly different designs, picked per plot and by plot
  size: apartments (balcony slab, rounded corner, brick, cornice, terraced, podium tower), hotels, skyscrapers
  (podium glass, stepped, frame grid, rounded glass, slim towers), schools, hospitals (with helipad), police and fire
  stations, city hall, bank, job center and real estate agency; shops and cafés (glass box, corner, pavilion,
  brick front). Facades have frames, glass bands, piers, balconies, fins and cornices; ground floors have shop windows,
  colonnades or lobbies with canopies, porticos or pavilions; roofs have parapets, machinery, vents, antennas,
  water tanks, spires and sometimes a roof garden.
* **Observation tower** – some cities get a landmark tower in a park; a spiral staircase inside leads to the round
  observation deck.
* **Streets** – a continuous sidewalk, a planting strip with street trees, flower beds, lamps, benches, bins,
  hydrants, ATMs and bus shelters, curbs, crosswalks and traffic lights; paved walkways between plots downtown;
  city and pocket parks. Where a city borders water a **waterfront promenade** with a quay wall, railing, lamps,
  benches and trees runs along the edge.
* All interiors, apartments, jobs, shops and properties work as before.

### Stage 12 commands (cheats, permission level 2)

| Command | Effect |
|---|---|
| `/lc city scan <radius>` | Plan the cities in the regions around 0,0 (style, waterfront sides, landmark) without generating them |
| `/lc city audit <number> [plot]` | Check a city's buildings (bounds, overlaps, reachable entrances/beds/jobs/floors) and compare them with the world; with a plot – write slices of it |
| `/lc city preview <number> [angle] [plot]` | Save an isometric PNG of the city or a plot |

Reports and pictures are written to `livingcities-debug/` in the server (or world) folder. **Find a new city:**
create a new world (or travel to unexplored land), run `/locate structure livingcities:city` and teleport to the
coordinates; once its first chunk is generated the city appears in `/lc city list` and `/lc city tp <name>` works.

## Smartphone (Stage 11)

Press **P** to open the phone (also answers a ringing call). Every player gets a **Smartphone Lite** on first join
(`phone.starterPhone`). The screen is a modern phone: home screen with wallpaper, app icons with badges, status bar
with battery, smooth page transitions.

* **Models and cases** – *Lite*, *Plus* and *Pro* differ in battery life, charging speed, photo size, gallery size
  and express delivery (Pro). Craft them or order them in the online shop ($299 / $699 / $1299; the gas station sells the
  Lite and chargers). Cases come in 8 colours ($15; some at the clothing store); put one on in *Settings* – it colours the phone in the hand and on screen.
* **Battery** – drains while the phone is open (faster during calls) and a little in standby; at 0 % the phone turns
  off. Put it into a **Phone Charger** block (right-click) to charge; the phone is shown in the dock.
* **Phone** – contacts: police, ambulance, taxi, family, citizens you know (acquaintance or closer) and LAN players.
  Calls to citizens (chat, invite to meet, quests), players (ringing, answer/decline, missed calls), **taxi** (pick a
  destination – home, job, pins, cities – and ride there), **police** (pay a fine, send a patrol), **ambulance**
  (paramedic heals you and players nearby; `ambulanceFee`, cooldown).
* **Messages** – texts from citizens (small talk, quests, invitations to meet at a place and time), family messages,
  shop/bank/city notices, and chat with LAN players (also offline – delivered on login); share your location or invite
  a friend home.
* **Bank** – balances and history, savings in/out, loan and repayment, paying fines, transfers to players (offline
  players get the money on login).
* **Online Shop** – store catalogues with `onlineMarkupPercent` extra; delivery by courier to your door or into the
  mailbox of your home after `deliveryTicks`.
* **Real Estate / Jobs / Business** – your homes and the agency remotely (`remoteRealEstate`); jobs, shifts, earnings, the way to
  work and the job center; your businesses, today's sales, staff and job offers.
* **Map** – city map with plots, your homes and jobs, pins, waypoints with a navigation line in the world, friends who
  share their location with you.
* **News** – daily city news (weather, events, sales, the property market), friends' achievements (a home, a wedding,
  a baby, a promotion, a quest, a business) and status posts.
* **Camera / Gallery** – photos are saved on the client (`livingcities/photos/<world>`); use one as wallpaper.
* **Settings** – wallpaper, ringtone, phone language (EN/RU or the game's), notifications, sounds, case.
* **Saved data** – `data/livingcities_phone.dat` (schema `PHONE=1`). **Config** – sections `phone` (server) and
  `smartphone` (client).

### Stage 11 commands (cheats, permission level 2)

| Command | Effect |
|---|---|
| `/lc phone status` | Your phone, number, conversations and orders |
| `/lc phone give <lite\|plus\|pro>` | A new phone |
| `/lc phone charge <percent>` | Set the battery |
| `/lc phone text [chat\|quest\|invite]` | Your best citizen friend texts you now |
| `/lc phone news` | Generate today's city news again |
| `/lc phone deliver` | Online orders arrive now |
| `/lc phone selftest` | Check the phone systems (also from the console) |

## Family (Stage 10)

Citizens can become your family. Press **U** to open the family screen (tabs *Household*, *Children*, *Wedding*,
*Friends*); "Family matters" in a conversation with a family member opens it too.

* **Proposal** – raise a relationship to *partner* with friendship and romance of at least `family.proposeFriendship` /
  `family.proposeRomance` (90), buy an **Engagement Ring** (clothing store, $250, or craft it: diamond over a gold
  ring of gold ingots) and choose *Propose* in a conversation while holding it. A citizen in a bad mood or angry with
  you says no (the ring is kept); a "yes" uses up the ring and makes you engaged.
* **Wedding** – on the *Wedding* tab pick guests among the online players (LAN), then *Start the wedding here*. The
  cost (`family.weddingCost`, $500) is charged from the checking account; an officiant, citizen guests and your
  fiancé(e) gather around you and invited players get an invitation with a *Join* button (they are teleported to the
  ceremony and become friends of the family). After `weddingGatherSeconds` the fiancé(e) says the vows; right-click
  them to say "I do". The officiant pronounces you married, guests cheer, fireworks fly. Cancelling (or the vows
  timing out) refunds the cost.
* **Moving in** – the spouse leaves the city roster and moves into your first own or rented house/apartment (change it
  with *Change home*); each family member claims a free bed in it. The spouse keeps their job
  (`family.spouseKeepsJob`) and follows their own daily routine (work, home, sleep). Without a home you get a reminder.
* **Children** – *Have a baby* (needs a spouse with mood ≥ `babyMinMood`; the baby arrives after `babyDays` days and its
  skin and hair are a blend of the spouse and the colours sampled from your own skin when you open the screen) or
  *Adopt* one of the waiting children (`adoptionFee`, $1000; new candidates every day). Up to `maxChildren` children.
  Children grow by one year every `daysPerYear` in-game days, are drawn smaller when young, go to the nearest school
  of the home's city from `schoolAge` on weekdays (`schoolStartHour`–`schoolEndHour`, a chair in a classroom) and
  become adults at 18.
* **Needs** – every member has *food*, *fun* and *attention* (0–100) shown on the *Household* tab. Each day the family
  eats from the pantry (`foodAdult`/`foodChild` points); with *Auto-buy* an adult buys groceries for `groceryDays` days
  at `groceryPrice` per point from your account; you can also buy them yourself or put held food into the pantry.
  Talking raises attention, *Play together* fun, *Help with homework* (school children) attention, *Eat together*
  food. Low needs lower the mood and the member tells you about it.
* **Chores** – with *Chores* on, family members tidy dropped items into a chest with room, empty trash bins and cook
  dinner in the evening (uses pantry food, raises the needs) and comment on it.
* **Family dialogue** – own greetings, small talk, hunger/boredom/loneliness lines, welcome-home lines, wedding vows.
* **Friends (LAN)** – on the *Friends* tab invite an online player to visit: they get a waypoint and may enter your
  family home for `visitDays` days. Wedding guests and visitors become friends of the family; family members greet
  friends by name (and mention you), and ask strangers in the home who they are. Remove a friend with *Forget*.
* **Bank** – transactions `wedding`, `adoption`, `groceries`.
* **Saved data** – `data/livingcities_family.dat` (schema `FAMILY=1`); citizens schema `CITIZENS=5` (family owner).
* **Config** – section `family` (all values above, needs decay, chore interval, greeting cooldown, catch-up days).

### Stage 10 commands (cheats, permission level 2)

| Command | Effect |
|---|---|
| `/lc family status` | Your family in one line |
| `/lc family engage` | The nearest adult citizen (8 blocks) becomes your fiancé(e), no ring needed |
| `/lc family wedding` | Start the wedding where you stand |
| `/lc family marry` | Marry the fiancé(e) (or the nearest citizen) at once, without a ceremony |
| `/lc family adopt` | A 6-year-old child joins the family without the fee |
| `/lc family baby` | The baby arrives now (needs a spouse) |
| `/lc family grow <years>` | All children grow older |
| `/lc family day [n]` | Live n family days now (meals, groceries, needs, baby) |
| `/lc family needs <0-100>` | Set every need of every member |
| `/lc family home` | Move the family into the home again and hand out beds |
| `/lc family selftest` | Check the family rules on a free home of a generated city (also from the console) |

## Businesses (Stage 9)

Every shop, cafe, gas station or office bought or rented at a real estate agency (filter *Business*) becomes a running
business owned by the player. Press **N** (or sneak + right-click the counter of your business) to manage it.

* **Counter** – the shop counter of the plot sells from the business stock at the business prices; everything players
  and walking citizens pay goes to the business account, goods players sell to it are paid from that account.
  Without staff the counter is closed to customers.
* **Daily simulation** – at midnight the day is settled: customers (type × district × staff skill × weekend × event,
  limited by what the staff can serve), sales from stock (a customer accepts the price with 90 % at the standard price,
  falling with the square of the markup), goods bought from players resold to wholesalers, wages, auto-restock at the
  wholesale price, licence fee and profit tax, random events (sales boom, slow day, inspection with a fine, robbery,
  staff illness) and the payout of a share of the profit to the owners. Missed days (time skips) are caught up to
  `business.maxCatchUpDays`; money for offline players waits until they log in.
* **Staff** – hire citizen applicants (skill 1–5, daily wage; new ones every day) and fire them (one day's severance).
  If the account stays negative for `bankruptcyDays` days the staff quits.
* **Goods & prices** – price per offer from 50 % to 300 % of the standard price, order stock now or let auto-restock
  fill it every night. Offices sell a service fee instead of goods.
* **Finances** – last 14 days with income, expenses, profit and event; hover a row for the breakdown.
* **Partners (LAN)** – the owner invites online players as **co-owner** (shares the payouts equally, manages staff,
  goods and prices, may deposit but not withdraw) or **employee** with a daily wage, paid for every game day they spend
  at least `workMinutes` real minutes inside the business. Both get access to the building. Somebody of the business
  being there also scares robbers away and helps with inspections.
* **Ownership** – selling the property to another player pays the business account to the old owner and hands the shop
  with staff and stock to the new one; giving it up closes the business and returns the account to the owner.
* **Bank** – transactions `business_deposit`, `business_withdrawal`, `business_payout`, `business_wage`.
* **Saved data** – `data/livingcities_business.dat` (schema `BUSINESS=1`).
* **Config** – section `business` (customers per type, office fee, customer budget, wholesale/resale percent, tax,
  licence fee, staff wages, max staff and partners, price limits, default payout, work minutes, event chance,
  inspection fine, robbery loss, bankruptcy days, catch-up days, customer multiplier).

### Stage 9 commands (cheats, permission level 2)

| Command | Effect |
|---|---|
| `/lc business list [player]` | Businesses a player owns, co-owns or works at |
| `/lc business info` | The business where you stand (or your first one): account, staff, partners, last day |
| `/lc business open` | Open its business screen |
| `/lc business day [n]` | Work off n business days now |
| `/lc business cash <dollars>` | Add (negative: take) money on the business account |
| `/lc business event <sales_boom\|slow_day\|inspection_passed\|robbery\|staff_sick>` | Force the event of the next business day |
| `/lc business presence <minutes>` | Count yourself as having been inside for that long today |
| `/lc business selftest` | Check the business bookkeeping on a free shop and office of a generated city (also from the console) |

## Furniture and home editing (Stage 8)

**284 blocks** in their own creative tab *LivingCities: Furniture*: 68 furniture types in colour / wood /
finish variants (266 blocks) and 18 interior materials (0.8.1 added a second set of 17 types / 86 blocks). Every model is an original Blockbench-format JSON model
(`models/block/furniture/`, generated by `tools/furnigen/generate_furniture.py`) with original textures
(`textures/block/furniture/`, `tools/furnigen/furniture_textures.py`).

| Category | Pieces |
|---|---|
| Seating | sofa (joins into 2–3 seat sofas and corners with its neighbours), armchair, chair, stool, office chair, bar stool — **right-click to sit** |
| Tables | dining table, coffee table, desk (drawer) |
| Bedroom | bed (2 blocks, you can sleep and set your spawn), nightstand, wardrobe (2 blocks high, 27 slots), dresser, bookshelf, storage cabinet (18 slots) |
| Kitchen | counter, wall cabinet, sink, stove, fridge (2 high, 27 slots), microwave, counter with drawers, toaster (on/off), range hood (wall, on/off with light), cutting board, storage jar (9 slots) |
| Bathroom | toilet (sit), sink, bathtub (2 long), shower (2 high), mirror, washing machine, towel rack (wall, 8 towel colours) |
| Electronics | TV, computer, laptop — right-click to switch on/off (the screen glows) |
| Lighting | floor lamp, table lamp, ceiling lamp, wall lamp, ceiling fan with a lamp (6 woods) — right-click on/off, real light |
| Decor | rug, curtains (right-click to open/close, you walk through them), potted plants (6 kinds), paintings (8 pictures), wall clock, door mat, recycling bin (9 slots) |
| Garden & Patio | barbecue grill (on/off, glowing coals), cooler box (9 slots), deck chair (sit), patio umbrella (2 high), trampoline (**bounces you up**, sneak to land softly) |
| Office | office desk, filing cabinet, water cooler, whiteboard, printer, cubicle partition |
| Shop | display shelf, cash register, clothes rack, glass display case, shop freezer, wooden crate (18 slots) |
| Materials | 8 wallpapers, 4 floor tiles, 6 parquets (plus ~40 vanilla blocks usable for renovation) |

Pieces with storage (wardrobe, fridge, dresser, desk, nightstand, cabinets, washing machine…) open a chest-like
inventory. Two-block pieces place and break as one.

* **Edit mode (key H)** – works only inside a home you own, rent or share, or one you hold a key to. The HUD shows
  the home, the selection and the keys. **B** opens the catalog (categories, everything in the home's
  furniture storage, prices); click a piece to select it: a **translucent preview** shows where it goes
  with a green outline when it fits (red when it does not). **RMB** places it, **LMB** puts the piece looked at back into the storage, **MMB** selects the
  piece looked at, **R** rotates (the selection or the piece looked at), **V** / **Shift+V** changes the variant
  (of the selection: one you have; of a placed piece: re-covering it for `variantChangePercent` % of its price).
  Edit mode never breaks other blocks. In creative mode everything is available without storage.
* **Renovation** – pick a material in the *Materials* tab and right-click a wall, floor or ceiling: the whole
  connected surface of the same block inside the home (up to `maxSurfaceBlocks`) is replaced for
  `materialCostPerBlock` per block (paid by card, else cash).
* **Furniture storage** – every home has an invisible storage of furniture pieces (saved data). Deliveries arrive
  there; *Store carried furniture* in the catalog moves furniture items from your inventory into it, and a
  right click in the catalog gives a piece to your inventory. When everybody moves out the storage is returned to
  the holder's inventory.
* **Furniture store** – every new city has one (next to the gas station). Right-click the **catalog stand**
  (or talk to the shopkeeper's counter, which also sells a few decor pieces): choose a piece and variant,
  quantity, card or cash, and either *Take it with me* or one of your homes as the **delivery** address — it arrives
  in the home's storage after `deliveryDelayTicks` (default 1 in-game minute ≈ 60 s) and you get a message.
* **Generated interiors** – Stage 5 buildings now furnish their furniture slots with these blocks (beds, sofas,
  wardrobes, kitchens, bathrooms, TVs, offices, lamps, rugs, paintings…). Since 0.8.1 kitchens also get drawers,
  toasters, cutting boards, jars and range hoods, living rooms a ceiling fan, bathrooms towels, offices recycling
  bins, home desks laptops, shops crates, and house back gardens a patio row (grill, cooler, deck chairs, umbrella,
  sometimes a trampoline). Only newly generated chunks change.
* **Co-op (LAN)** – friends with a key or roommates can switch on edit mode in the same home at the same time;
  they share its storage, every change is visible to everybody and synced live.
* **Saved data** – `data/livingcities_furniture.dat` (schema `FURNITURE=1`: storage per property, deliveries).
* **Config** – section `furniture` (`priceMultiplier`, `deliveryDelayTicks`, `materialCostPerBlock`,
  `maxSurfaceBlocks`, `variantChangePercent`, `editReach`).

### Stage 8 commands (cheats, permission level 2)

| Command | Effect |
|---|---|
| `/lc furniture list` | Number of furniture types and blocks |
| `/lc furniture edit` | Toggle edit mode (like key H) |
| `/lc furniture store` | Open the furniture store screen anywhere |
| `/lc furniture deliver` | All your deliveries arrive now |
| `/lc furniture storage list` / `clear` | Furniture storage of the home where you stand |
| `/lc furniture storage add <id> [count]` | Put pieces into that storage, e.g. `sofa_red 3` |

## Real estate (Stage 7)

Every house, apartment and business of a generated city is a **property** with a price, district, size (m²),
floors, beds and an owner. Homes where citizens live are not on the market; everything else is.

* **Real Estate Agency** – the **Property Board** block (a thin aluminium advertising panel with real estate posters,
  hung on a wall at eye level in every agency; craftable: planks, a map, a stick) or the
  real estate agent (*Ask about properties*) opens the agency screen. Tabs:
  * *On the market* – filters (type, district, sort order, price limit), the list, details (price, daily rent,
    area, floors, beds, distance) and a simple top-down **plan** of each floor (walls, doors, windows, beds,
    furniture, yard, mailbox; hover a cell for its name). *Buy*, *Rent*, *Route* (waypoint).
    A new route replaces the old one, pressing *Route* again for the same place turns it off, and the route
    disappears when you arrive (within 4 blocks).
  * *My property* – everything you own, rent or share: key copies, new locks, unpaid rent, roommates, selling to
    another player, selling back to the city / ending the lease, moving out; incoming offers (*Buy* / *Decline*).
  * *City map* – plots coloured by status (city building, citizens live here, on the market, yours, you live
    here, another player, open space) with the owners' names in the tooltip.
  Buying, renting and selling to the city only work within 8 blocks of an agency; the rest also works from a key.
* **Prices** – `property.<kind>PricePerBlock` × area × (1 + `extraFloorPercent` per extra floor) × the district
  multiplier × `priceMultiplier`. Rent per in-game day is `dailyRentPercent` of the price. The city buys back at
  `sellBackPercent` of what you paid.
* **Rent** – charged from the bank account every in-game day (the first day when signing). Offline days are
  charged at the next login (at most `economy.maxCatchUpDays`). Missing money becomes a debt; it is paid
  automatically when money arrives, or with *Pay debt*. After `property.evictionDays` days of debt everybody is
  evicted and the tenant gets back everything from the containers inside and from the mailbox (into the inventory,
  the rest is dropped at the feet; offline players get it at the next login).
* **Keys** – buying or renting gives a **House Key**. *Key copy* (`keyCopyPrice`) makes another one for a friend;
  *New locks* (`lockChangePrice`) makes every old key useless and gives a new one. Right-click a key to open
  *My property*.
* **Roommates** – the owner or tenant adds online players (up to `maxRoommates`). Roommates open doors and
  containers, build, use the mailbox and share the rent equally; they can move out at any time.
* **Selling to a friend** – choose a player, type a price and *Offer to the player*: the buyer gets a yes/no window
  (and the offer in *My property*). The sale happens when the buyer confirms and both are online; the money goes
  from bank to bank, the buyer gets a new key and the locks change. Whatever is left in the chests stays in the house for the buyer (empty them
  first); the mailbox goes back to the seller.
* **Protection** – inside a held property only the owner/tenant, roommates and key holders may build, break, open
  doors, trapdoors and gates and use containers (doors of shops stay open). City buildings nobody holds are protected
  from building and breaking while `property.protectCityBuildings` is on (default); players on a shift may still
  work at their workplace. Explosions do not touch them. Creative mode bypasses everything.
* **Mailbox** – a block by the gate of every generated house (apartments and businesses get one inside, next to
  the entrance, when they are taken; you can also place your own inside your property). Only residents can open it.
  Deliveries (Stage 11 shopping) go here; it is emptied back to you when you leave the property.
* **Map data** – `PropertyService.cityMap` gives the status and owners of every plot (also for a future phone map).
* **Saved data** – `data/livingcities_property.dat` (schema `PROPERTY=1`).

### Stage 7 commands (cheats, permission level 2)

| Command | Effect |
|---|---|
| `/lc property list [player]` | Everything a player owns, rents or shares |
| `/lc property info` | The property where you stand: price, rent, holder, roommates, debt, lock |
| `/lc property buy` / `rent` | Buy or rent the property where you stand (charged, no agency needed) |
| `/lc property release` | Return the property where you stand to the market |
| `/lc property evict` | Evict the tenants of the rented property where you stand |
| `/lc property days <n>` | Pretend n in-game days passed for your rentals (rent and eviction run now) |
| `/lc property agency` | Open the agency screen here, as if at an agency |
| `/lc property mail` | Put a test letter into the mailbox of your first property |

## Jobs (Stage 6)

Players can take real jobs in the cities. Every job is a datapack entry (`data/<ns>/livingcities/job/<id>.json`,
registry `livingcities:job`, synced to clients) with a name, description, icon, workplace plot types, the citizen
roles that hire for it, a shift (start/end hour and weekdays), a task, 1–10 ranks (title, hourly wage, experience
and completed shifts needed), requirements (city reputation, no unpaid fine, shifts worked, a rank in another job)
and interview questions with scored answers. The ten default jobs:

| Job | Workplace | Shift | Task |
|---|---|---|---|
| Cashier | shop, cafe, gas station | 08–16 Mon–Sat | cash register: type the correct change |
| Cook | cafe | 10–18 Tue–Sun | cooking: add the recipe ingredients in order |
| Bank Clerk | bank | 09–17 Mon–Fri | count a bundle of coins and notes |
| Teacher | school | 08–15 Mon–Fri | lessons: answer the students' questions |
| Medic | hospital | 07–15 every day | examine patients and choose the treatment |
| Police Officer | police station | 14–22 every day | patrol route through checkpoints (team) |
| Courier | warehouse, factory | 08–16 Mon–Sat | parcel delivery route to addresses (team) |
| Construction Worker | factory, warehouse, parking lot | 07–15 Mon–Fri | place the issued bricks at the marked spots (team) |
| Janitor | school, hospital, city hall, hotel, job centre… | 16–24 Mon–Sat | collect litter on the streets (team) |
| Farmer | park allotments / any farmland nearby | 06–14 every day | harvest ripe crops (they are replanted) |

* **Getting hired** – the **Job Board** block (in every Job Centre, craftable: planks, paper, stick) opens the Job
  Centre screen: vacancies, ranks and wages, shift hours, requirements (✔/✘), workplaces with distance and the
  friends already working there, and an *Apply* button. Or talk to a business owner (shopkeeper, banker, teacher,
  doctor, police officer…) → *Ask for a job*: with enough experience or friendship ≥ 50 you are hired at once,
  otherwise there is a short interview; a failed interview can be retried after `jobs.interviewCooldownDays`.
  A job counselor in the Job Centre shows the vacancies (*Ask about vacancies*).
* **Work screen** – key **K**: your jobs with rank, experience, shifts, warnings, schedule and earnings; *Clock in*,
  *Clock out*, *Show way*, *Quit* (asks for confirmation). Desk tasks are answered here (buttons or an amount field).
* **Shifts** – follow the in-game clock (06:00 is the start of the in-game day; Monday is day 0). Clock in at the
  workplace from `jobs.clockInEarlyHours` before the start. Time counts only while you are at the workplace (or
  doing a route). At the end you get the hourly wage for the time worked plus task payments to your bank account
  (history: "Salary"). A shift counts as completed after `jobs.minShiftFraction` of it.
* **HUD** – while on shift the top-left corner shows the job, time worked, task progress and an arrow to the next
  task point.
* **Visitors** – desk jobs are served to real people: every `jobs.customerIntervalTicks` a passer-by from the
  street (or someone arriving out of sight) walks in and stands across the counter (shop counter, lectern, desk or
  counter furniture next to you; otherwise two blocks in front of you); others queue behind (`jobs.customerQueue`).
  Visitors walk in through the entrance, then to the counter; one who cannot get any closer is served where they stand, and right-clicking the first in line starts at once. The visitor greets you in chat and their purchase / order / cash / question (students are children) / symptoms
  becomes the task in the work screen; right-clicking the visitor opens it too. They wait `jobs.customerPatienceTicks`
  (shown as "Patience"), twice as long in the queue, then leave unhappy. Served right: thanks, sometimes a tip
  (`jobs.customerTipChance`), the visitor takes the goods (a cook's guest sits down to eat). Without passers-by for a
  while, tasks appear without visitors as before. World jobs get visitors every `jobs.visitorIntervalTicks`: citizens
  report incidents to police officers (choose the reaction), show the janitor a mess (extra litter), a supplier brings
  the construction material for the next stage, buyers ask the farmer for crops harvested on the shift, and at every
  delivery address the recipient comes to the door – right-click them to hand over the parcel.
* **Ranks** – experience comes from tasks and completed shifts (`jobs.xpPerShift`); a promotion raises the wage.
* **Missed shifts** – a reminder comes shortly before the start; if you are online and do not clock in within
  `jobs.lateGraceHours`, you get a warning at the end of the shift. `jobs.strikesToFire` warnings → fired (you can
  return after `jobs.rehireCooldownDays`). `jobs.strikeForgivenessShifts` clean shifts remove one warning.
  **Offline days never count**, and skipping time with `/time set` or sleeping does not cause missed shifts.
* **LAN / team work** – friends can work the same job at the same workplace on the same shift. Team tasks (delivery
  and patrol routes, construction, cleaning) are shared: every player is paid for their own part, and everyone gets a
  `jobs.teamBonusPercent` bonus when the batch is finished. Players see who is on shift with them.
* **Limits** – up to `jobs.maxActiveJobs` jobs whose shifts do not overlap; `jobs.quitCooldownTicks` after quitting.
* **Saved data** – `data/livingcities_jobs.dat` (schema `JOBS=1`).

### Stage 6 commands (cheats, permission level 2)

| Command | Effect |
|---|---|
| `/lc job list` | All loaded jobs with task and shift |
| `/lc job status [player]` | Held jobs (rank, xp, shifts, warnings, earnings, workplace) and the current shift |
| `/lc job hire <job> [player]` | Hire at the nearest workplace, skipping requirements |
| `/lc job quit <job>` | Quit a job |
| `/lc job clockin <job>` | Start a shift now, ignoring the clock and the place |
| `/lc job clockout` | End the current shift (and get paid) |
| `/lc job level <job> <rank>` | Set the rank (1 = first) |
| `/lc job xp <job> <amount>` | Add experience (may promote) |
| `/lc job strike <job>` | Add a warning (fires at the limit) |
| `/lc job task` | Finish the current task (desk task or team batch) |
| `/lc job center` | Open the Job Centre screen here |
| `/lc job visitor` | Send the next visitor right away |

## Cities (Stage 5)

Large procedural cities generate in new chunks of the overworld (structure `livingcities:city`, structure set
`livingcities:cities`). Find the nearest one with `/locate structure livingcities:city` (the result is close to the
city centre; it can take a few seconds) or, once a city exists, `/lc city tp <city>`.

* **Placement** – the world is split into regions of `city.regionSizeChunks` chunks (fixed per world when it is first
  loaded, enlarged automatically so the configured city size fits). A region holds at most one city
  (`city.generationChance`), always at least 256 blocks away from the next one, never closer than
  `city.minDistanceFromSpawn` to (0, 0), only on dry land with at most `city.maxTerrainVariation` blocks of height
  difference. Villages keep 16 chunks away from cities (the mod overrides `minecraft:worldgen/structure_set/villages`
  with an `exclusion_zone`).
* **Size** – `city.sizeBlocks` (default 400, up to 1536). The city is a grid of city blocks (48 blocks pitch,
  11-block streets) split into tiles of 3×3 city blocks; every tile and plot is a structure piece that is rebuilt from
  the deterministic plan only in the chunk being generated, so a city costs about as much as normal terrain and never
  blocks the server thread. The plan of a city is computed once per region on a world generation thread.
* **Streets** – asphalt, white and yellow lane lines, crosswalks with stop lines, sidewalks, curbs, street lamps,
  traffic lights (synchronised cycle, red/yellow/green), bus stops with benches, trash bins (empty, half full or overflowing; they fill up slowly and a right click empties them), fire hydrants and street
  ATMs in busy districts. The terrain is levelled to the city ground height and blended into the landscape.
  Trash bins are galvanized steel cans with side handles, rust and a pile of garbage on top.
* **No wild vegetation inside cities** – natural features (trees, grass, flowers, mushrooms, pumpkins…) are not placed
  inside the city grid (mixin into `ConfiguredFeature.place`, see `CityFeatureFilter`), and leftovers above the ground
  are cleared, so nothing floats over the streets. Ores, caves and snow are untouched. Only newly generated chunks.
* **Districts** – downtown (skyscrapers up to `city.maxBuildingFloors`, offices, hotel, bank), commercial (shops,
  cafes, gas station, apartments), residential (small/medium/large houses with yards and gardens, apartment
  buildings), industrial (warehouses, factories), public services (school, hospital, police and fire station, city
  hall, job centre, real estate agency) plus parks, a central square and parking lots.
* **Interiors** – every building is furnished from vanilla blocks (beds, kitchens, bathrooms, desks, shelves …) and
  records its furniture slots, apartments/rooms/offices and work spots in the city data (for later stages).
* **Shops** – shop buildings contain Shop Counters bound to datapack shops: `general_store`, `hardware_store`,
  `grocery`, `clothing_store`, `pharmacy`, `bakery`, `cafe`, `gas_station`. The bank has ATMs inside.
* **Styles** – temperate, desert, snowy, savanna and tropical (jungle) variants (materials and roofs) chosen from the biomes.
* **Names** – every city gets a unique English/Russian name pair (e.g. "Fort Oakwick" / "Форт-Оукуик"). Players see
  the name as a title when entering a city (`city.entryTitle`) and a message when leaving.
* **Residents** – up to `city.maxResidentsPerCity` residents are planned from the beds of homes and get jobs at city
  workplaces in the order of `city/CityStaffing`: every shop counter first, then one post in every building before a
  second post anywhere, alternating floors inside a building (cities from older saves are re-staffed once). They exist as records and are spawned only within `citizens.spawnRadius` of a
  player (at most `citizens.maxLoadedPerCity` per city), despawned beyond `citizens.despawnDistance` and not saved as
  entities. A home whose resident died is taken by a newcomer after `city.residentReplacementDays`.
* **Passers-by** – on top of the residents, the sidewalks around every player in a city are busy with passers-by
  (`citizens.pedestrians`, default 28 within `citizens.pedestrianRadius` 64 blocks; fewer at night –
  `citizens.pedestrianNightFactor` – in the evening and in rain). They appear out of sight, stroll along the
  sidewalks, stop, sit on benches, sometimes walk in pairs (`citizens.pedestrianGroupChance`) or carry something, and
  disappear out of sight again. They are temporary: not saved and not counted in the citizen limit.
* **Young women** – women from 18 to `citizens.youngWomenMaxAge` (30) wear one of 96 complete drawn looks (shaded
  hair with volume, big eyes, blush, layered outfits; `citizens.youngWomenLooks`, `citizens.youngWomenLookChance`),
  generated by `tools/texgen/generate_young_women.py` (`--preview` writes a sheet to `build/`).
* **Monsters** – do not spawn naturally inside cities (`city.preventMonsterSpawns`).
* **Saved data** – `data/livingcities_cities.dat` (schema `CITIES=1`: cities, plots, units, furniture slots, work
  spots, residents). Citizen records gained `city` and `city_resident` (schema `CITIZENS=3`; `CITIZENS=4` adds the
  `passerby` flag).

### Stage 5 commands (cheats, permission level 2)

| Command | Effect |
|---|---|
| `/lc city list` | All generated cities (click an entry to teleport) |
| `/lc city info [city]` | Name, area, style, districts, plot types, units, furniture slots, jobs, shops, residents, staffed workplaces and buildings, workers at their posts now (without argument: the city you are in) |
| `/lc city tp <city>` | Teleport to a city centre (`<city>` = number, id or name) |
| `/lc city pedestrians` | How many passers-by exist right now |

## Dialogues, relationships and quests (Stage 4)

Right-click a citizen to open the **dialogue screen**: Talk, Ask for directions, Trade (shopkeepers at work),
Offer help, Give a gift (item in your main hand), Flirt (adults only), Invite for a walk, Ask to be partners,
Pay the fine (police). A citizen talks to one player at a time; others see "Busy talking" above its head.

* **Dialogue files** – datapack registry `livingcities:dialogue` (`data/<ns>/livingcities/dialogue/*.json`).
  Each entry has a `context`, optional `priority`, `weight`, `conditions` (relationship, friendship, romance, mood,
  traits, not_traits, age, gender, occupation, activity, hour, weekend, raining, flag, reputation, random, has_home,
  has_workplace, times_talked) and `effects` (friendship, romance, mood, set_flag, clear_flag, reputation). Lines are
  translation keys: `%1$s` player, `%2$s` citizen, `%3$s`… extras. Built-in files: greetings, small_talk,
  directions, help, gifts, romance, walks, quests, crime, farewells (about 280 EN/RU lines).
* **Relationships** – per player and citizen (`data/livingcities_social.dat`, schema 1): stranger → acquaintance →
  friend → close friend → partner (spouse is reserved for a later stage). Talking, gifts (tags
  `livingcities:gifts/loved|liked|disliked|child_loved`), walks and quests raise friendship; flirting raises romance.
* **Reputation** – per player and city (generated cities since Stage 5; outside cities everything counts as "Outside the cities").
* **Quests** – datapack registry `livingcities:quest` (`data/<ns>/livingcities/quest/*.json`), objective types
  `delivery`, `fetch`, `lost_pet`, `fix`, `escort`; rewards: money (to the bank account), reputation, friendship,
  items. 17 built-in quests. Quest log: **J**. The tracked quest is shown as a HUD marker (`hud.questMarker`).
* **Co-op** – share a quest from the quest log with players within `quests.shareRadius`; they accept the invitation,
  progress is shared and every member gets the full reward (offline members receive it when they log in).
* **Crime** – hitting or killing citizens, stealing from a Shop Counter (sneak + right-click with an empty hand) and
  breaking city blocks (`livingcities:city_blocks`) in sight of citizens: witnesses flee or get angry, reputation
  drops, a fine is set and police officers (occupation Police, blue uniform) chase you. Talk to an officer to pay the
  fine; the bank charges it from your checking account (then as loan debt). Values: `crime` section of the config.

### Stage 4 commands (cheats, permission level 2)

| Command | Effect |
|---|---|
| `/lc relationship get [id]` | Relationship with a citizen (without id: the one you look at) |
| `/lc relationship friendship <value> [id]` / `romance <value> [id]` | Set friendship (-100..100) / romance (0..100) |
| `/lc relationship partner [id]` / `reset [id]` | Make a partner / forget the relationship |
| `/lc reputation get` / `set <value>` / `add <value>` | Reputation in the current city |
| `/lc quest ids` / `list` | Built-in quest ids / your active quests |
| `/lc quest start <quest> [id]` | Start a quest with a citizen as the giver (without id: the nearest citizen) |
| `/lc quest complete` / `clear` | Complete / remove all your active quests |
| `/lc crime fine <cents>` / `crime clear` | Set / clear your fine and chases |
| `/lc police spawn` | Post a police officer at your position |

## Citizens (Stage 3)

Citizens are persistent NPCs with the player model (wide or slim arms). Children are smaller, the elderly walk
slower. Every citizen has a record in the world save (`data/livingcities_citizens.dat`, schema version 1) keyed by
its `CitizenId`: name indices, gender, age, traits, home, workplace, mood and last known position. Records survive
chunk unloading; citizens never despawn.

* **Looks** – composed on the client from 64x64 layers in `assets/livingcities/textures/entity/citizen/`.
  Only a 53-bit appearance code is synced. Regenerate the layers with
  `python3 tools/texgen/generate_citizen_textures.py` (add `--preview` for `build/citizen_preview.png`).
  Grey pixels of hair, brows, beard, tops and bottoms are tinted at runtime. Resource packs can replace layers.
* **Names** – datapack registry `livingcities:name_pool` (`data/<ns>/livingcities/name_pool/*.json`). A citizen
  stores indices only, so English players see an English name and Russian players a Russian one.
* **Daily routine** – sleep, commute, work, lunch, shopping (Shop Counters), banking (ATMs), walks and rests on
  benches/stairs, going home. Doors are opened, paths and pavements are preferred. Hours are in the
  `citizens` section of `livingcities-common.toml`.
* **Shops** – a Shop Counter with an assigned shopkeeper is open only while the shopkeeper stands behind it
  (`citizens.shopkeeperRequired`). Shopping citizens buy from the stock.
* **At work (0.9.3)** – a citizen works at a *post*: shopkeepers stand exactly behind their counter facing the
  customers, desk workers sit on the office chair at their desk and type, bank/agency/reception staff stand behind
  their counter; they keep still, cannot be pushed away, look at players who come close and now and then busy their
  hands. Officers, factory and warehouse workers walk around their post. Working hours are `citizens.workStartHour` –
  `workEndHour`; shops, cafés, banks, agencies, hospitals and police also work on weekends
  (`citizens.servicesOpenOnWeekends`), counter staff eat at the counter instead of leaving it for lunch
  (`citizens.lunchAtPost`). City residents appear where their routine has them (at the post during working hours,
  at home at night), and long trips that no player can notice are skipped.
* **Not getting stuck (0.9.3)** – benches, furniture, street furniture and mailboxes collide like a fence for mobs and
  the path finder (`util/MobBlocking`; players keep the real shape), so citizens walk around them instead of climbing
  on top. `citizen/ai/CitizenUnstuck` frees a citizen standing on such a block and one that does not move although it
  has a path (new path → sidestep onto the next path node → new plan). Walking citizens slip past each other instead
  of pushing each other back and forth; getting up from a seat never puts a citizen on top of it.
* **Citizen Marker** (creative/cheats) – right-click a citizen to select it, then right-click a bed (home) or a block
  (workplace; a Shop Counter makes it the shopkeeper). Sneak + right-click the air switches the mode, sneak +
  right-click a citizen clears the current assignment.
* **Park Bench** – players and citizens can sit on it.

### Commands (cheats, permission level 2)

| Command | Effect |
|---|---|
| `/lc citizen spawn [count] [child\|adult\|elder]` | Spawn up to 20 citizens around you |
| `/lc citizen list [page]` | All citizens (green id = loaded); click an id for details |
| `/lc citizen info [id]` | Details of a citizen (without id: the one you look at, within 8 blocks) |
| `/lc citizen remove <id\|all>` | Delete citizens |

Ids are the first 8 hex digits of the `CitizenId` (any unique prefix works). The total number of citizens is
limited by `citizens.maxCitizens` (default 150).

## Economy (Stage 2)
- **Money** is stored in cents (`long`). Cash: coins 1/5/10/25 ¢ and bills $1/5/10/20/50/100.
- **Debit Card**: craft it (paper + gold nugget + iron nugget) and right-click to link it to yourself.
- **ATM**: a two-block-tall kiosk (needs a free block above when placed); right-click either half with your card in the inventory — cash, transfers to online players, savings, loan, history.
- **Commands** (cheats / permission level 2): `/money balance [player]`, `/money give|take|set <players> <amount>`.
  Amounts accept `100`, `12.50` or `12,50`.

### Shops (datapack)
Shop types live in `data/<namespace>/livingcities/shop/<name>.json`. Built-in: `livingcities:general_store`,
`livingcities:hardware_store`. Every loaded shop appears in the LivingCities creative tab as a pre-configured
Shop Counter. Format (prices in cents):

```json
{
  "name": { "translate": "shop.livingcities.general_store" },
  "restock_interval_ticks": 24000,
  "offers": [
    { "item": { "id": "minecraft:bread", "count": 1 },
      "buy_price_cents": 250, "sell_price_cents": 80, "max_stock": 32, "restock_amount": 16 }
  ]
}
```
- `buy_price_cents` — what the player pays (0 = not sold); `sell_price_cents` — what the shop pays (0 = not bought).
- `max_stock` 1–10000 (default 64), `restock_amount` per cycle (default = `max_stock`).
- `restock_interval_ticks` 200–576000 (default 24000 = one in-game day). 1–64 offers per shop.
- Sold offers start full and refill each cycle; buy-only offers start empty and are shipped away each cycle.

## Stage 1 • Initial Prototype

Initial Minecraft 1.21.1 NeoForge mod setup, core registry, and early city foundation.
