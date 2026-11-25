<p align="center"><img src="https://raw.githubusercontent.com/MechtaSnezhevna/Create-Patina/refs/heads/1.21.1/src/main/resources/logo.png" alt="Logo" width="128"></p>
<h1 align="center">Create: Patina</h1>

A Create addon introducing oxidized variants and oxidizing mechanisms of copper items & blocks.

**Download:** [Modrinth](https://modrinth.com/mod/create-patina) or [Github Releases](https://github.com/MechtaSnezhevna/Create-Patina/releases)

**Also check:** [Better Create Patina Pipes](https://modrinth.com/resourcepack/better-create-patina-pipes), [Touhou Little Maid: Patina](https://github.com/Billadom0123/MaidPatina)

**Read this in other languages:**
[English](README.md) | [简体中文](docs/i18n/README.zh-CN.md)

**What's new? See** [Changelog](CHANGELOG.md)

## Features

### New Blocks

Exposed, weathered, oxidized, waxed... 7 variants for **EVERY** Create block that contains copper components.

Therefore, the weathering function of vanilla Minecraft also applies to those blocks.

This provides a realistic and immersive machine-building experience!

### New Items

- **Patina Clock**: `Right-click` to advance an unwaxed block to the next weathering stage, `hold right-click` to select any weathering stage via a dashboard interface. It has `256` durability. Filling it with `100 mB of Water` then with `100 mB of Honey` helps restore `128` durability.

### New Recipes

- **Turning blocks into their next weathering stage** by `filling with water` or `bulk washing`.
- **Waxing blocks** by `filling with honey` or `bulk waxing (fan with honey fluid)`.
- **Unwaxing/Scraping blocks** by `using a deployer with an axe or sandpaper` or holding `sandpaper` in your hand and using it on them, just like polishing rough rose quartz.
- **Assembling the Patina Clock** by Sequenced Assembly: a `Deployer` installs a `Precision Mechanism`, `Copper Sheet` and `Honeycomb` onto a `Clock`, restoring durability by filling with water and honey.

### New Tags

Eight item tags classify every weathering copper part by its exact stage:

- `createpatina:unaffected`, `createpatina:exposed`, `createpatina:weathered`, `createpatina:oxidized` - unwaxed stages.
- `createpatina:waxed`, `createpatina:waxed_exposed`, `createpatina:waxed_weathered`, `createpatina:waxed_oxidized` - their waxed counterparts.

Vanilla copper blocks, Create's copper blocks and all Patina weathering variants are included.
- `createpatina:fan_processing_catalysts/honeying` - block & fluid tags for the bulk-waxing fan catalyst, mirroring Create's `create:fan_processing_catalysts/*`. Honey fluids are catalysts by default, and any ordinary block or other fluid can be added through the tags (e.g. `minecraft:honey_block` is included and fan-transparent).

## Configs

- **Collapse Similar Blocks in JEI**: If true, weathering variants will **not** be displayed separately. Hover your mouse over an unaffected item to browse its variants.
- **Enable Portable Fluid Interface Cross-Matching**: If true, portable fluid interfaces with different weathering states can be matched to each other.
- **Oxidize Whole Fluid Tank**: If true, natural weathering advances the entire fluid tank multiblock at once, so large tanks no longer split into separate weathered pieces.
- **Weather Whole Fluid Tank with Tools**: If true, waxing, de-waxing or scraping a fluid tank block with a honeycomb, axe or sandpaper (by hand or with a deployer) applies to the entire tank multiblock at once, so large tanks stay intact. Adjusting a fluid tank's weathering state with the Patina Clock applies to the whole multiblock as well.
- **Enable Random-Tick Weathering**: If false, unaffected copper blocks from Create and the weathering variants added by this mod no longer oxidize on random ticks, so their weathering state can only be changed with tools.
- **Enable Oxidized Component Stress Penalty**: If true, weathering variants of the Mechanical Pump consume more stress and push fluids less far, and weathering variants of the Steam Engine generate less stress, scaling with their oxidation stage. Per-stage values are stored in the server config, with the unaffected reference shown in each config tooltip.
