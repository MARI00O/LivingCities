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

[Showcase](#visual-showcase) • [Features](#key-features) • [Latest Changes](#whats-new-in-r42-dev) • [Architecture](#system-architecture) • [Build & HotSwap](#running-and-building) • [Changelog](CHANGELOG.md) • [Roadmap](docs/ROADMAP.md)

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

## What's New in R42 (Dev)

- **Style Discount (`Garment`, `ShopService`, `ShopMenu`, `ShopScreen`)**
  - Wearing **1** atelier garment gives **5% off** at city shops and cafés; wearing a **full outfit** (top + trousers) gives **10% off**.
  - Live green discount badge (`-5%` / `-10%`) in the shop header and strikethrough original price in buy tooltips, with built-in anti-dupe protection against buy/sell arbitrage.
- **Atelier Fitting & Shoplifting (`ShopliftingService`, `GarmentRailBlock`, `FurnitureService`)**
  - Taking a garment from a city store rail starts a **fitting session** (limit: 1 unpaid item at a time); hanging it back closes the session cleanly.
  - Leaving the store (> 10 blocks) or logging out triggers shoplifting resolution: line-of-sight witness stops & confiscates the item (`1x` fine, or `2x` if hidden/dropped), otherwise a `60%` security camera check (`2x` fine) vs. clean getaway.
- **LC Bank 32×32 Euro Currency Redesign (`textures/item/coin_*`, `banknote_*`)**
  - Redesigned all 4 coins (`1`, `5`, `10`, `25`) as a 3D milled-edge Euro set (copper, gold, bimetallic `10` & `25`) and all 6 banknotes (`1`–`100`) with unique architectural engravings in the matte `LC Bank` / Riverside palette.
- **Strict R39-Style Intercom Panel (`entry_panel`, `tools/furnigen/entry.py`)**
  - Refreshed the outdoor intercom (`entry_panel` / `entry_panel_on`) to match the stricter R39 industrial graphite aesthetic: brushed dark aluminum chassis, compact optical lens + speaker grille, OLED status screen, anti-vandal keypad, contactless NFC reader, and brass/emerald call button.
- **Workout Cooldown & Set Counter (`FurnitureUses`)**
  - Added per-player server-side rate limiting (`5s` / `100` ticks cooldown with live countdown in the action bar) and workout set counter (`#1`, `#2`, ...) for gym equipment (`STRENGTH` & `CARDIO`).
- **Style C Realistic Outdoor, Lobby & Retail Redesign**
  - Redesigned **8 urban & retail models** with isolated, memory-optimized high-detail atlases (`256×256` / `512×128` / `512×256`) in a clean, natural modern-city aesthetic:
    - **Park & Fitness:** full-scale `pull_up_bar` (with workout base mat), `park_stepper` (hydraulic pistons & monochrome solar LCD), and 9-part animated `park_swing` (oak timber seat & 3D chain links).
    - **Building & Lobby:** `porch_light` (`OFF` / `2700K ON`), `parcel_locker` (smart European street kiosk), `air_unit` (`OFF` / spinning `ON` AC with condenser & insulated pipes), and `notice_case` (cork lobby board with posters & tear-off flyers).
    - **Retail:** `harvest_crate` (stepped oak produce stand with individual 3D apples, carrots, pears, oranges & chalkboard price tags).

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

