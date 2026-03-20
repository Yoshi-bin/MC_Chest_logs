# MCChestLogs

A Paper Minecraft plugin (1.21.1) that logs all interactions with containers: chests, barrels, shulker boxes, to daily log files.

---

## Features

- Logs who opened, closed, or moved items in/out of containers
- Writes daily log files (global + per-player)
- In-game inspection with a golden hoe — right-click any container to view its history

---

## Requirements

- Java 21+
- Maven 3.9.14 (build mvn)
- Paper 1.21.1

---

## Installation

1. Build the plugin: "mvn clean package"
2. Copy `target/MCChestLogs-1.0.0.jar` to your server's `plugins/` folder.
3. Start or restart the server.
4. Edit `plugins/MCChestLogs/config.yml` as needed, then run `/chestlogs reload`.

---

## Commands

| Command              | Description                        | Permission          |
|----------------------|------------------------------------|---------------------|
| `/chestlogs reload`  | Reload the configuration file      | `MCChestLogs.admin` |
| `/chestlogs info`    | Show plugin version and log path   | `MCChestLogs.admin` |
| `/chestlogs help`    | Show available commands            | `MCChestLogs.admin` |

---

## Permissions

| Permission            | Default | Description                                  |
|-----------------------|---------|----------------------------------------------|
| `MCChestLogs.admin`   | OP      | Access to all `/chestlogs` commands          |
| `MCChestLogs.inspect` | OP      | Use the golden hoe to inspect containers     |

---

## Inspection Tool

Hold a **Golden Hoe** and **right-click** any supported container to see the last 7 days of item activity in chat.

- Only item actions (took / put / dropped).
- Page size and days back are configurable.
- The tool material can be changed in `config.yml`.

---

## Log Files

Logs are saved in `plugins/MCChestLogs/logs/`:

```
logs/
├── 2025-03-19.log          ← global daily log
└── players/
    └── Steve/
        └── 2025-03-19.log  ← per-player daily log
```

Example log entry:
```
[2025-03-19 14:32:01] took | Player: Steve | Type: CHEST | World: world | X: 100 Y: 64 Z: 200 | Item: DIAMOND x1
```

---

## Configuration

```yaml
log-open: true            # Log container opens
log-close: true           # Log container closes
log-items: true           # Log item take/put actions

log-types:
  chest: true
  barrel: true
  shulker-box: true
  ender-chest: false

inspect-tool: GOLDEN_HOE  # Tool used for inspection
inspect-permission: "MCChestLogs.inspect"
inspect-page-size: 10     # Entries shown per inspection
inspect-days-back: 7      # Days of history to search

log-retention-days: 7     # Auto-delete logs older than N days (0 = disabled)

trusted-players:          # Full access without permission nodes
  - "PlayerName"
```

---

## Tracked Container Types

- Chest (normal and trapped)
- Barrel
- Shulker Box (all colors)
- Ender Chest
