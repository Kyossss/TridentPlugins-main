# TridentLands Feature Guide

This file documents the currently implemented feature set in `TridentLands`, including commands, permissions, GUIs, and key config toggles.

## Quick Start

- Main command: `/lands`
- Aliases: `/land`, `/tridentlands`
- Config files:
  - `config.yml`
  - `gui.yml`
  - `messages.yml`
  - `lang/en_US.yml`, `lang/es_ES.yml`, `lang/de_DE.yml`

## Core Systems Included

- Chunk-based claims with in-memory chunk cache
- Claim trust roles and protection controls (trust list persisted in `lands_claim_trusts`; survives restarts)
- Claim entry/exit detection and messaging
- Claim home teleport
- Async SQLite/MySQL storage
- Config reload (`/lands reload`)
- GUI-driven admin and claim settings

## Premium/Advanced Systems Included

- Claim flags (PVP, explosions, redstone, etc.)
- Claim upgrades
- Tax/upkeep and abandoned claims
- Marketplace (sell/buy/cancel)
- Claim logs
- Claim map GUI
- Multi-world claim allowlist
- Alliances
- Claim naming and icons
- Snapshot/restore
- Anti-grief detection
- Power/vulnerability mode (optional)
- Achievement UI/progress backend
- Land events (toggleable multipliers)
- Developer API (`TridentLandsAPI`)
- Border renderer modes
- Backup/list/restore
- Migration/version metadata framework
- Diagnostics (`debug/stats/profile`)

---

## Commands

### Player Commands

- `/lands claim`  
  Claim current chunk.
- `/lands claim radius <size>`  
  Claim chunks around current chunk.
- `/lands unclaim`  
  Unclaim current chunk.
- `/lands expand <north|south|east|west> <amount>`  
  Expand claims directionally.
- `/lands show`  
  Render border preview.
- `/lands home`  
  Teleport to claim home.
- `/lands sethome`  
  Set claim home.
- `/lands trust [builder|admin|visitor] <player>`  
  Trust a player in current claim.
- `/lands untrust <player>`  
  Remove trust from player.
- `/lands settings`  
  Open claim settings GUI.
- `/lands upgrades`  
  Open claim upgrade GUI.
- `/lands rename <name>`  
  Rename your current claim.
- `/lands icon <id>`  
  Set claim icon (`icons.available` in `config.yml`).
- `/lands map`  
  Open claim chunk map GUI.
- `/lands logs`  
  Show latest claim activity logs.
- `/lands achievements`  
  Open achievements GUI.

### Marketplace Commands

- `/lands sell <price>`  
  List current claim for sale.
- `/lands buy`  
  Buy listed claim at your current position.
- `/lands cancel`  
  Cancel sale listing for your current claim.

### Alliance Commands

- `/lands ally invite <player>`  
  Invite another claim owner to alliance.
- `/lands ally accept`  
  Accept pending alliance invite.
- `/lands ally remove <player>`  
  Remove alliance.

### Admin/Staff Commands

- `/lands admin`  
  Open admin GUI.
- `/lands admin settings`  
  Open advanced admin settings GUI.
- `/lands adminclaim`  
  Create admin claim in current chunk.
- `/lands inspect`  
  Toggle claim inspection tool mode.
- `/lands bypass`  
  Toggle protection bypass mode.
- `/lands snapshot create`  
  Create claim snapshot.
- `/lands snapshot restore`  
  Restore claim snapshot.
- `/lands backup create`  
  Create backup.
- `/lands backup list`  
  List backups.
- `/lands backup restore <id>`  
  Restore backup.
- `/lands event <name> <on|off>`  
  Toggle configured land event.
- `/lands debug`  
  Show diagnostic report.
- `/lands stats`  
  Show stats report.
- `/lands profile`  
  Show profiling summary.
- `/lands reload`  
  Reload config/runtime services.

---

## Permissions

- `tridentlands.admin` - Full administrative access
- `tridentlands.admin.settings` - Access admin settings GUI
- `tridentlands.bypass` - Bypass protection checks
- `tridentlands.autoclaim` - Auto-claim while moving
- `tridentlands.settings` - Access claim settings
- `tridentlands.market` - Access marketplace commands
- `tridentlands.ally` - Access alliance commands
- `tridentlands.snapshot` - Use snapshot commands
- `tridentlands.events` - Manage event toggles

Note: limit overrides are also supported by pattern:
- `tridentlands.limit.chunks.<number>`
- `tridentlands.limit.claims.<number>`

---

## GUI Menus

Configured in `gui.yml`.

### Global GUI Options

- `gui.filler` for default filler item
- Menu item options support:
  - `slot`
  - `material`
  - `name`
  - `lore`
  - `custom-model-data`

### Included Menus

- `claim-menu` (base claim actions)
- `claim-settings-menu` (flag toggles, rename, icon)
- `upgrade-menu` (claim upgrade flow)
- `admin-menu` (core admin config tuning)
- `admin-settings-menu` (tax/market/flag/economy tuning)

---

## Localization

- Default language set by `lang.default` in `config.yml`
- Built-in language bundles:
  - `lang/en_US.yml`
  - `lang/es_ES.yml`
  - `lang/de_DE.yml`
- Legacy-compatible `messages.yml` is also supported.

---

## Important Config Sections

`config.yml` currently includes:

- `database` (SQLite/MySQL)
- `claims`, `teleport`, `protection`, `visual`
- `flags`, `economy`, `tax`, `abandon`
- `marketplace`, `map`, `worlds`
- `upgrades`, `events`, `power`
- `names`, `icons`, `antigrief`
- `border`, `lang`, `backup`, `debug`

---

## Notes for Server Owners

- Use `/lands reload` after manual config edits.
- If you restore backup on SQLite, restart server for clean state.
- MySQL mode supports runtime operations, but backup restore is currently SQLite-focused.
- Dynmap/BlueMap integration is auto-detected and can be toggled in `config.yml`.
- SQLite uses WAL mode for safer concurrent access. Async startup failures disable the plugin and log the cause.
- Radius claim and expand run claims **in order** (not all at once), so limits and economy charges stay consistent.

