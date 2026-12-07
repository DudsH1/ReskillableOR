# Reskillable 'OR' Condition

**An independent addon for Reskillable Reimagined that introduces AND/OR skill requirements.**

Developed by **DudsH**.

## Features

- Adds alternative skill requirements using `OR`.
- Supports mandatory requirements using `AND`.
- Allows combining both operators.
- Maintains backward compatibility with the original Reskillable JSON array format.
- Adds explanatory labels and color-coded requirements to item tooltips.
- Automatically synchronizes server configurations with connected clients.
- Supports English (`en_us`) and Brazilian Portuguese (`pt_br`).

## Compatibility

| Component | Version |
|---|---|
| Minecraft | 1.21.1 |
| NeoForge | 21.1.265 (tested) |
| Java | 21 |
| Reskillable Reimagined | 4.1.6-1.21.1 (tested) |

**Required dependency:** [Reskillable Reimagined](https://www.curseforge.com/minecraft/mc-mods/reskillable-reimagined)

This is an independent companion addon and is not an official part of Reskillable Reimagined.

## Installation

1. Install Minecraft 1.21.1 with NeoForge.
2. Install Reskillable Reimagined.
3. Download Reskillable 'OR' Condition.
4. Place both mod JAR files inside your Minecraft `mods` folder.
5. Make sure the addon is installed on both the client and server.

## Configuration

The addon extends the original Reskillable configuration files located in:

`config/reskillable/`

### Original format (AND)

The original format remains supported. Every listed requirement must be fulfilled.

```json
{
  "skillLocks": {
    "minecraft:iron_sword": [
      "attack:5",
      "defense:5"
    ]
  }
}
```

### Alternative requirements (OR)

Use `any` when the player only needs to satisfy one of the listed requirements.

```json
{
  "skillLocks": {
    "minecraft:diamond_sword": {
      "any": [
        "attack:15",
        "defense:15"
      ]
    }
  }
}
```

The player needs Attack 15 OR Defense 15.

### Combined requirements (AND + OR)

Use `all` for mandatory requirements and `any` for alternatives.

```json
{
  "skillLocks": {
    "minecraft:netherite_sword": {
      "all": [
        "attack:30"
      ],
      "any": [
        "defense:20",
        "magic:20"
      ]
    }
  }
}
```

The player needs:

- Attack 30.
- AND either Defense 20 OR Magic 20.

### Supported configuration files

| File | Purpose |
|---|---|
| `skill_locks.json` | Item and block skill restrictions |
| `craft_skill_locks.json` | Crafting restrictions |
| `attack_skill_locks.json` | Entity attack restrictions |

**Validation status:** AND/OR requirements have been tested for item usage, crafting, and entity attacks with Reskillable Reimagined 4.1.6-1.21.1 on NeoForge 21.1.265.

## Server Synchronization

The addon automatically synchronizes Reskillable configurations from the server to connected clients when they join.

This includes both original skill restrictions and custom AND/OR rules.

Server configurations are authoritative, so administrators do not need to manually maintain identical configuration files on every client.

**Important:** The addon must be installed on both the server and the client.

## Tooltip Features

Custom tooltip labels and color coding are currently implemented for item-use requirements.

The addon distinguishes between mandatory and alternative requirements:

| Requirement status | Color |
|---|---|
| Fulfilled requirement | Green |
| Unfulfilled mandatory requirement (`AND`) | Red |
| Unfulfilled alternative requirement (`OR`) | Yellow |

Alternative requirements are evaluated individually. Once one alternative is fulfilled, it appears green, while the remaining unfulfilled alternatives stay yellow.

### Tooltip localization

The addon provides localized requirement labels:

**English (`en_us`)**
- Meet all requirements:
- Meet at least one requirement:

**Português (Brasil) (`pt_br`)**
- Atenda a todos os requisitos:
- Atenda a um dos requisitos:

## Building from Source

Requirements:

- Java Development Kit 21.
- Gradle wrapper included in the project.

Build the addon using:

```powershell
.\gradlew.bat build
```

The resulting JAR will be generated in:

`build/libs/`

## Credits

**Addon developer:** DudsH

**Original mod:** [Reskillable Reimagined](https://github.com/Bandit-bytes/reskillable_Reimagined) by Bandit_Bytes.

This addon builds upon the existing Reskillable functionality and requires the original mod to operate.

## License

This project is licensed under the MIT License. See the `LICENSE` file for details.