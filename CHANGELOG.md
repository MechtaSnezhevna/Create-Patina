# Changelog

All notable changes to this project will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.0.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## Unreleased

### Added

#### Sounds

- **Weathered steam whistle sounds**: Steam whistles variants now use stage-specific whistle audio.

#### Configs

- **Enable Oxidized Component Stress Penalty**: If true, weathering variants of the Mechanical Pump consume more stress and push fluids less far, and weathering variants of the Steam Engine generate less stress, scaling with their oxidation stage. Per-stage values are stored in the server config, with the unaffected reference shown in each config tooltip.

#### Tags

- **Fan processing catalyst tags**: `#createpatina:fan_processing_catalysts/honeying` (block and fluid tags) now drive bulk-waxing fan detection, mirroring Create's `#create:fan_processing_catalysts/*`. Honey fluids are still catalysts by default; ordinary blocks such as `minecraft:honey_block` (also added to `#create:fan_transparent`) and other fluids can now act as catalysts through the tags.

### Changed

#### Items

- **Patina Clock starts empty and is recharged by filling**: Fill it with `100 mB of Water` then with `100 mB of Honey` helps restore `128` durability.

#### Configs

- **Deduplicated oxidation-penalty tooltips**: the per-stage tooltip text for the pump stress/head and steam engine stress values now comes from shared comment templates, so the repeated "applies only while Enable Oxidized Component Stress Penalty is true" reminder is maintained in one place.

### Fixed

#### Blocks

- When `Weather Whole Fluid Tank with Tools` is on, breaking a big fluid tank scraped from a big exposed fluid tank causes texture bug, which is now fixed.

#### Interactions

- Stock links can now interact normally with packager.

## 1.1.2 - 2026-09-09

### Added

#### Configs

- **Oxidize Whole Fluid Tank**: If true, natural weathering advances the entire fluid tank multiblock at once, so large tanks no longer split into separate weathered pieces.
- **Weather Whole Fluid Tank with Tools**: If true, waxing, de-waxing or scraping a fluid tank block with a honeycomb, axe or sandpaper (by hand or with a deployer) applies to the entire tank multiblock at once, so large tanks never split apart.
- **Enable Random-Tick Weathering**: If false, unaffected copper blocks from Create and the weathering variants added by this mod no longer oxidize on random ticks, so their weathering state can only be changed with tools.

#### Ponder

- Ponders for bulk-waxing and weathering machanism is added. (Thanks, @Shio796)

#### Tooltip

- Add tooltip for patina clock and backtanks. (Thanks, @Shio796)

#### Tags

- **8 weathering-stage item tags**: `#createpatina:unaffected`, `#createpatina:exposed`, `#createpatina:weathered`, `#createpatina:oxidized`, `#createpatina:waxed`, `#createpatina:waxed_exposed`, `#createpatina:waxed_weathered` and `#createpatina:waxed_oxidized` now include every weathering copper part - vanilla, Create and Patina items - grouped by its current stage, ready for advancements, recipes and other content packs.

#### Jade

- **Encased fluid pipe weathering states shown in Jade**: with Jade installed, looking at encased fluid pipe variants now shows both `Pipe State` and `Casing State`, so you can tell the inner pipe's and the copper casing's weathering stages apart.

### Changed

#### Items

- **Patina Clock is now craftable in Survival**: assemble it with a `Deployer` (Sequenced Assembly) by installing a `Precision Mechanism`, `Copper Sheet` and `Honeycomb` onto a `Clock`. It now has `256` durability (1 point per applied state change, not consumed in Creative) and no longer shows the enchantment glint.

#### Interactions

- **Patina Clock adjusts whole fluid tanks**: when the **Weather Whole Fluid Tank with Tools** config is enabled, advancing a large tank or setting it to any weathering/waxed state with the Patina Clock applies to the entire tank multiblock at once, so the tank no longer splits apart.
- **Patina Clock on copper table cloths**: a plain `right-click` now places the clock onto the table (Create's default table behaviour); `shift + right-click` or holding the right button still advances weathering or opens the stage selector.

### Fixed

#### JEI

- **Wearable backtank variants now collapse in JEI**: the **Collapse Similar Blocks in JEI** config previously left wearable backtank variants listed separately and showed no variant panel when hovering the unaffected Copper Backtank; they now collapse like every other copper set and stay displayed with a full tank, matching the creative tab.

#### Interactions

- **Backtank air kept when filled by a Spout**: passing a backtank with stored air under a `Spout` that fills it with water or honey (oxidizing or waxing the tank) used to clear the stored air; the remaining air is now carried over to the output tank.

## 1.1.1 - 2026-09-02

### Added

#### Blocks

- **Weathering Stock Link** & **Weathering Display Link**: Thanks for reminding us that there are copper coils on them. (Stock Ticker **won't** be added as there's a glass cover outside the coil)

#### Interactions

- **Polishing oxidized/waxed blocks by hand**: holding `sandpaper` in your hand and using it on items, just like polishing rough rose quartz.
- **Wearable backtank weathering**: wearable backtank items support the full weathering cycle — hand/deployer sandpaper polishing, honeycomb/honey waxing, axe/sandpaper de-waxing and scraping, water/honey spout filling, and fan washing — with the stored air carried over. These interactions apply only to the wearable item form.

### Fixed

#### Interactions

- **Item Drain tool interactions**: right-clicking a weathering item drain with an `axe` or `sandpaper` now scrapes/de-waxes the drain block, and using `honeycomb` waxes it, instead of the right-click being consumed with no effect.
- **Backtank air kept when processing**: stored air now survives every backtank processing step (polishing, waxing, water/honey filling, fan washing) instead of resetting to empty.

## 1.1.0 - 2026-08-14

### Added

#### Items

- **Patina Clock**: (**CREATIVE GAMEMODE ONLY**) `Right-click` to advance an unwaxed block to the next weathering stage, `hold right-click` to select any weathering stage via a dashboard interface.

#### Recipes

- **Turning blocks into their next weathering stage** by `filling with water` or `bulk washing`.
- **Waxing blocks** by `filling with honey` or `bulk waxing (fan with honey fluid)`.
- **Unwaxing/Scraping blocks** by `using a deployer with an axe or sandpaper`.

#### Config

- **Collapse Similar Blocks in JEI**: If true, weathering variants will **not** be displayed separately. Hover your mouse over an unaffected item to browse its variants.

## 1.0.0 - 2026-07-31

First release of the mod!

### Added

#### Blocks & Items

- Weathering variants for all copper blocks of Create

#### Config

- **Enable Portable Fluid Interface Cross-Matching**: If true, portable fluid interfaces with different weathering states can be matched to each other.

