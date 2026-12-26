<div align="center">

# LivingCities

**GTA RP-style living city sandbox for Minecraft 1.21.1**

[![Minecraft](https://img.shields.io/badge/Minecraft-1.21.1-62B47A?style=for-the-badge&logo=minecraft&logoColor=white)](https://www.minecraft.net/)
[![NeoForge](https://img.shields.io/badge/NeoForge-21.1.255-E67E22?style=for-the-badge)](https://neoforged.net/)
[![Java](https://img.shields.io/badge/Java-21-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white)](https://adoptium.net/)
[![Multiplayer](https://img.shields.io/badge/LAN-2--4%20Players-3498DB?style=for-the-badge)](#running-and-building)
[![Download](https://img.shields.io/badge/Download-Latest%20Release-2EA043?style=for-the-badge&logo=github&logoColor=white)](https://github.com/MARI00O/LivingCities/releases/latest)
[![License](https://img.shields.io/badge/License-All%20Rights%20Reserved-C0392B?style=for-the-badge)](LICENSE)

*Explore generated cities with scheduled residents, banking, smartphones, real estate, businesses, cafés, and interactive retail.*

[Showcase](#visual-showcase) • [Features](#key-features) • [Latest Changes](#whats-new-in-0150) • [Architecture](#system-architecture) • [Build & HotSwap](#running-and-building) • [Changelog](CHANGELOG.md) • [Roadmap](docs/ROADMAP.md)

<br>

<img src="docs/images/atelier.jpg" alt="LivingCities Tailor Atelier Showcase" width="100%">

</div>

---

## Visual Showcase

<table>
  <tr>
    <td align="center" width="50%">
      <img src="docs/images/rack.jpg" alt="Modular Garment Rails" width="100%"><br>
      <sub><b>Atelier Wardrobe & Modular Garment Rails</b> — 16 wearable styles, fitting & shoplifting</sub>
    </td>
    <td align="center" width="50%">
      <img src="docs/images/street.jpg" alt="Street Fixtures and ATM" width="100%"><br>
      <sub><b>Street Life & Terminals</b> — ATMs, vending machines, traffic lights & street furniture</sub>
    </td>
  </tr>
  <tr>
    <td align="center" width="50%">
      <img src="docs/images/counter.jpg" alt="Retail Counter and Card Reader" width="100%"><br>
      <sub><b>Retail & Card Payments</b> — City shops, player businesses & live style discounts</sub>
    </td>
    <td align="center" width="50%">
      <img src="docs/images/fitting.jpg" alt="Fitting Booth and Mannequin" width="100%"><br>
      <sub><b>Fitting Booths & Mannequins</b> — Interactive fitting curtains, mirrors & display outfits</sub>
    </td>
  </tr>
</table>

---

## Key Features

| System | Description |
| :--- | :--- |
| **Living Citizens** | Modular residents with daily schedules, jobs, moods (`AWFUL`–`GREAT`), gestures, and street/café conversations. |
| **Banking & Economy** | Checking & savings accounts, daily compound interest, loans, debit cards, ATMs, cash denominations, and fines. |
| **In-Game Smartphone** | Contacts, banking, shop apps, city services, and customizable phone cases. |
| **Shops & Businesses** | City cafés, bakeries, pharmacies, hardware & clothing stores, plus player-owned businesses with custom pricing. |
| **Atelier & Fashion** | 12 tops and 4 pairs of trousers, modular garment rails, style discounts, fitting, and shoplifting mechanics. |
| **Property & Furniture** | Buyable apartments/homes, interactive furniture editor, balconies, parks, hotels, gas stations, and warehouses. |
| **Jobs, Quests & Family** | City jobs, dynamic quests, relationship progression, and player family system. |

---

## What's New in 0.15.0

- **Dynamic Lobby Bulletin Board (`notice_case`, `FurnitureBlock`, `FurnitureUses`)**
  - Right-click for a live district digest: city & apartment info (`CityLookup`), date/time (`GameCalendar`), real-time weather, and a real **Job of the Day** from `JobService` (hourly wage, shift hours, phone number, nearest workplace distance).
  - `Shift + right-click` sets a live GPS waypoint (`WaypointPayload`) directly to the job's entrance (or opens the Job Center).
  - The 3D corkboard automatically swaps its mounted weather card (Clear / Rain / Thunderstorm) and **8 readable profession flyers** (`Janitor`, `Courier`, `Cook`, `Construction Worker`, `Cashier`, `Medic`, `Police Officer`, `Farmer`) via `BlockState` + `multipart`.
- **Workout Streak & Combo (`FurnitureUses`, `FurnitureService`)**
  - Server-side `5s` cooldown with live action-bar countdown, set counter (`#1`, `#2`, ...), `2 min` streak timer (`sets >= 3` grants Strength II / Speed II, golden `COMBO!` suffix, and `HAPPY_VILLAGER` particles), plus memory-leak cleanup on logout/stop.
- **Interactive Water Cooler (`water_cooler`)**
  - Right-click with an empty hand for a refreshing glass of cool spring water (`Regeneration` boost, drink sound, splash particles, `10s` cooldown); right-click with an empty bottle continues filling bottles.
- **Full Localization (`en_us` & `ru_ru`)**
  - All new workout, bulletin board, and water cooler strings and tooltips are localized in `LCLang`, `LCTranslations`, `en_us.json`, and `ru_ru.json`.
- **Style Discount, Atelier Shoplifting & 32×32 Euro Currency**
  - Wearing 1 atelier garment grants `-5%`, full outfit `-10%` at city shops/cafés; fitting sessions & shoplifting witness/camera fines; redesigned 32×32 Euro coins, matte engraved banknotes, and strict R39 intercom (`entry_panel`).
- **Style C Realistic 3D Models & HQ Textures (`zfight = 0`, compact `256×256` / `512×256` atlases)**
  - **Park & Playground:** full-scale `pull_up_bar` (aligned hitbox + rubber mat), `park_stepper`, 9-part animated `park_swing`, `sandpit`, `spring_pony`.
  - **Building, Office & Police:** `porch_light` (`OFF`/`ON`), `parcel_locker`, `air_unit` (`OFF`/`ON`), dynamic `notice_case`, `police_terminal` (`OFF`/`ON`), translucent `water_cooler`, `office_stamp` (`OFF`/`ON`).
  - **Retail & Workshop:** `harvest_crate`, `magazine_rack`, `pantry_rack`, `builder_bin`, `tool_cart`, `tool_wall`, `vise_bench`, and `workbench` (all 6 wood species with smooth `64×64` grain).
  - **Botanicals:** all **8 potted plants** redesigned with bespoke 3D foliage and pots (`plant_ficus`, `plant_monstera`, `plant_cactus`, `plant_palm`, `plant_fern`, `plant_flowers`, `citrus_planter`, `garden_cypress`).

---

## System Architecture

```mermaid
flowchart LR
    Player["Player"] -->|"Wears Garment.Clothing"| Shop["ShopMenu / ShopService"]
    Shop -->|"Style Discount (-5% / -10%)"| Bank["BankService & BankAccount"]
    Player -->|"Fits / Takes from Rail"| Rail["GarmentRailBlock"]
    Rail -->|"Tracks Fitting"| Guard["ShopliftingService"]
    Guard -->|"Line-of-Sight Check"| Citizen["CitizenEntity"]
    Guard -->|"1x / 2x Fine on Escape"| Bank
    Player -->|"Apps & Balance"| Phone["Smartphone UI"]
    Phone <--> Bank
```

---

## Running and Building

### Requirements
- **JDK 21** (recommended: **JetBrains Runtime 21** for enhanced HotSwap)
- **IntelliJ IDEA** (recommended) or VS Code

### Gradle Commands
```powershell
# Launch the development Minecraft 1.21.1 client
.\gradlew.bat runClient

# Build the release JAR (output: build/libs/)
.\gradlew.bat build

# Regenerate data & resources
.\gradlew.bat runData
```

### Live Code Reloading (HotSwap with JBR 21)
`build.gradle` already enables `-XX:+AllowEnhancedClassRedefinition` (safely ignored on non-JBR JVMs).
1. Select **JetBrains Runtime 21 (`jbr-21`)** as both **Project SDK** and **Gradle JVM** in IntelliJ IDEA.
2. Run the **`Client`** configuration in **Debug** mode (`Shift + F9` / `Alt + Shift + F9`).
3. Edit Java logic and press **Build Project** (`Ctrl + Shift + B` in VS Code keymap / `Ctrl + F9` in IDEA keymap) to reload classes directly into the running game.

---

## Quick Test Commands

<details>
<summary>Click to expand in-game commands for testing Atelier, Style Discount & Shoplifting</summary>

```mcfunction
# Give atelier garments & modular rack
/give @s livingcities:clothes_rack 3
/give @s livingcities:navy_hoodie
/give @s livingcities:green_cargo
/give @s livingcities:flannel_shirt

# Spawn the full Atelier sample building (face South / +Z on flat ground)
/place template livingcities:atelier ~-5 ~ ~3

# Switch to Survival to test fitting & shoplifting mechanics
/gamemode survival
```

</details>

---

## Documentation & Releases

- **[CHANGELOG.md](CHANGELOG.md)** — Full version history from Stage 1 through Stage 14.1 R41.
- **[docs/ROADMAP.md](docs/ROADMAP.md)** — Planned milestones (Social Life, City Look, Transport, Smartphone, Economy, Events).
- **[docs/PROJECT_CONTEXT.md](docs/PROJECT_CONTEXT.md)** — Architecture notes and technical constraints.
- **[docs/releases/](docs/releases/)** — Detailed release guides and per-version file changelogs (`Stage 14` – `R41`).
- **[LICENSE](LICENSE)** — All Rights Reserved (`Copyright (c) 2026 MARI00O`).
- **Releases** — Built `.jar` files and archived legacy builds are hosted under GitHub **Releases** to keep git history fast and lightweight.

