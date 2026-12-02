<a id="readme-top"></a>

<div align="center">

# ⚡ RoyAutoRestart

### Next-Gen, Timezone-Accurate & Zero-Lag Auto Restart Engine for Minecraft

<p>
  <a href="https://www.spigotmc.org/resources/%E2%9A%A1-royautorestart-smooth-safe-auto-restart-1-18-26-3.124361/">
    <img src="https://img.shields.io/badge/Download-SpigotMC-ED8106?style=for-the-badge&logo=spigotmc&logoColor=white" alt="Download on SpigotMC" />
  </a>
  <a href="https://github.com/thanhcuon/RoyAutoRestart">
    <img src="https://img.shields.io/badge/Version-2.0.0-00C853?style=for-the-badge&logo=github" alt="Version 2.0.0" />
  </a>
  <img src="https://img.shields.io/badge/Minecraft-1.18%20--%2026.3-62B47A?style=for-the-badge&logo=minecraft&logoColor=white" alt="Minecraft 1.18 - 26.3" />
  <img src="https://img.shields.io/badge/Java-17%2B-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white" alt="Java 17+" />
  <img src="https://img.shields.io/badge/Platform-Bukkit%20%7C%20Spigot%20%7C%20Paper%20%7C%20Purpur%20%7C%20Leaf%20%7C%20Folia-00B0FF?style=for-the-badge" alt="Supported Platforms" />
</p>

<p>
  <a href="https://discord.gg/zNpkXGFQRS">
    <img src="https://dcbadge.limes.pink/api/server/zNpkXGFQRS" alt="Join Discord" />
  </a>
</p>

> **Smooth. Safe. Predictable.**  
> Automate your server restarts on **your exact local clock**, protect world data, transfer players to Lobby seamlessly, and keep your Discord community informed in real time.

</div>

---

## 🧭 Table of Contents

- [✨ Why RoyAutoRestart?](#-why-royautorestart)
- [🚀 Quick Start for Beginners](#-quick-start-for-beginners)
- [💻 Commands](#-commands)
- [🔐 Permissions](#-permissions)
- [🧩 PlaceholderAPI](#-placeholderapi)
- [📂 Configuration Files (Spoilers)](#-configuration-files-spoilers)
- [📊 Live bStats Metrics](#-live-bstats-metrics)
- [💬 Community, Support & Source Code](#-community-support--source-code)

---

## ✨ Why RoyAutoRestart?

| Feature | What It Means for Your Server |
| :--- | :--- |
| 🌍 **Timezone-Accurate Engine** | Set `timezone: "Asia/Ho_Chi_Minh"`, `"America/New_York"`, `"Europe/London"`, or `"GMT+7"`. Restarts always trigger on **your** local clock — even if your VPS is hosted across the globe. |
| ⏰ **Daily & Weekly Schedules** | Mix daily (`DAILY;12:00`) and weekday (`MONDAY;06:00`) schedules effortlessly in 24-hour format. |
| 🛡️ **Safe Shutdown Sequence** | Automatically saves all loaded worlds, executes optional pre-restart console commands, transfers players to your BungeeCord/Velocity Lobby, and safely disconnects remaining players before stopping. |
| ⚡ **Universal Platform & Folia Ready** | Runs natively on **Bukkit, Spigot, Paper, Purpur, Leaf, and Folia** (`1.18` – `26.3`) with region-safe async/global task scheduling. |
| 🎨 **Unified Rich Text Engine** | Freely mix **MiniMessage** (`<gradient:...>`, `<rainbow>`, `<click:...>`, `<hover:...>`), **HEX** (`&#FFAA00`), and **Legacy** (`&a`, `&l`) in the **same line** — works identically even on Spigot/Bukkit! |
| 🔄 **Comment-Preserving Auto-Updater** | Updating the plugin automatically inserts any new config keys into `config.yml`, `discord.yml`, and `lang/*.yml` **without** overwriting your values or stripping comments. |
| 🏷️ **Dynamic Command Aliases** | Customize command shortcuts in `config.yml` (`command-aliases`) with conflict protection and instant `/rar reload` support. |
| 🔔 **Full Discord Webhooks** | Customize per-event embeds, role/user mentions (`allowed_mentions`), thread names, and flags — sent asynchronously with rate-limit handling, retries, and zero URL logging. |
| 🔍 **Async Update Checker** | Run `/rar version` anytime to check for new SpigotMC releases with a clickable download link. |

<div align="right"><a href="#readme-top">⬆ Back to Top</a></div>

---

## 🚀 Quick Start for Beginners

1. **Download** the latest JAR from [SpigotMC](https://www.spigotmc.org/resources/%E2%9A%A1-royautorestart-smooth-safe-auto-restart-1-18-26-3.124361/).
2. **Drop** `RoyAutoRestart-2.0.0.jar` into your server's `plugins/` folder and **restart** the server once to generate configuration files.
3. **Configure** `plugins/RoyAutoRestart/config.yml`:
   - Set your `timezone` (e.g., `"Asia/Ho_Chi_Minh"` or `"America/New_York"`).
   - Set your `restart-schedule` (e.g., `'DAILY;12:00'`, `'DAILY;00:00'`).
   - *(Optional)* Enable Discord alerts in `plugins/RoyAutoRestart/discord.yml` by pasting your Webhook URL and setting `enabled: true`.
4. **Apply changes** without restarting by running `/rar reload`!

<div align="right"><a href="#readme-top">⬆ Back to Top</a></div>

---

## 💻 Commands

Main command: `/royautorestart` *(Default aliases: `/rar`, `/autorestart` — fully customizable in `config.yml`)*

| Command | Aliases | Description | Permission |
| :--- | :--- | :--- | :--- |
| `/rar help` | — | Displays the interactive command help menu. | *None* |
| `/rar infotime` | `info`, `next` | Shows the next scheduled restart time and remaining countdown. | `royautorestart.infotime` |
| `/rar start <seconds> [message] [delay]` | — | Starts a manual restart countdown with optional custom message and delay. | `royautorestart.start` |
| `/rar cancel` | `stop` | Cancels an active restart countdown and notifies players + Discord. | `royautorestart.cancel` |
| `/rar reload` | — | Cleanly reloads `config.yml`, `discord.yml`, `lang/*.yml`, and command aliases. | `royautorestart.reload` |
| `/rar version` | `ver` | Checks your running version against the latest SpigotMC release. | `royautorestart.version` |

<div align="right"><a href="#readme-top">⬆ Back to Top</a></div>

---

## 🔐 Permissions

| Permission Node | Description | Default |
| :--- | :--- | :--- |
| `royautorestart.admin` | Grants full access to all RoyAutoRestart commands. | `op` |
| `royautorestart.reload` | Allows reloading plugin configuration and language files. | `op` |
| `royautorestart.start` | Allows initiating a manual server restart. | `op` |
| `royautorestart.cancel` | Allows cancelling an ongoing restart countdown. | `op` |
| `royautorestart.infotime` | Allows checking when the next scheduled restart will occur. | `true` *(Everyone)* |
| `royautorestart.version` | Allows checking for plugin updates via `/rar version`. | `op` |

<div align="right"><a href="#readme-top">⬆ Back to Top</a></div>

---

## 🧩 PlaceholderAPI

Install **[PlaceholderAPI](https://www.spigotmc.org/resources/placeholderapi.6245/)** to display live restart countdowns in scoreboards, tablists, action bars, or holograms:

| Placeholder | Description | Example Output |
| :--- | :--- | :--- |
| `%royrestart_time%` | Formatted remaining time until the next restart. | `2 hours 15 minutes 30 seconds` |
| `%royrestart_remaining%` | Alias for `%royrestart_time%`. | `2 hours 15 minutes 30 seconds` |
| `%royrestart_day%` | Localized day name of the next scheduled restart. | `ᴍᴏɴᴅᴀʏ` / `Thứ Hai` |
| `%royrestart_hour%` | Hour of the next scheduled restart (24-hour, 2 digits). | `12` |
| `%royrestart_minute%` | Minute of the next scheduled restart (2 digits). | `00` |
| `%royrestart_total_seconds%` | Total seconds remaining until the next restart. | `8130` |
| `%royrestart_is_restarting%` | Whether a restart countdown is currently active. | `true` / `false` |

<div align="right"><a href="#readme-top">⬆ Back to Top</a></div>

---

## 📂 Configuration Files (Spoilers)

Click any section below to expand the complete default configuration file:

<details>
<summary><b>📄 config.yml</b> — Core settings, timezone, schedules, aliases, BungeeCord, safe-restart & sound</summary>

```yaml
# ==============================================================================
#                      ROYAUTORESTART CONFIGURATION FILE
# ==============================================================================
# Automatic, safe, and smooth server restart plugin for Minecraft.
# Supported platforms: Spigot, Bukkit, Paper, Leaf, Purpur, Folia (1.18.x - 26.x)
# Author: athanh (RoyMC)
# ==============================================================================

# ------------------------------------------------------------------------------
# Language Settings
# ------------------------------------------------------------------------------
# Purpose: Sets the display language for all plugin messages.
#          Language files are stored in the 'plugins/RoyAutoRestart/lang/' folder.
# Valid values:
#   - "en_us" : English (Default)
#   - "vi_vn" : Vietnamese
#   - Or any custom YAML file name placed in 'lang/' (e.g., "zh_cn", "ja_jp")
# Default: "en_us"
language: "en_us"

# ------------------------------------------------------------------------------
# Command Aliases
# ------------------------------------------------------------------------------
# Purpose: Registers custom shortcut commands for '/royautorestart'.
#          Aliases that conflict with another plugin are automatically skipped.
# Valid values: List of lowercase command names without a leading '/'
# Default: ["rar", "autorestart"]
# Example: ["rar", "autorestart", "rs"]
command-aliases:
  - "rar"
  - "autorestart"

# ------------------------------------------------------------------------------
# Update Checker
# ------------------------------------------------------------------------------
# Purpose: Checks SpigotMC for newer plugin versions on startup and via '/rar version'.
update-checker:
  # Valid values: true | false
  # Default: true
  enabled: true

# ------------------------------------------------------------------------------
# Timezone Configuration
# ------------------------------------------------------------------------------
# Purpose: Sets the timezone used for 'restart-schedule' so restarts run on your
#          local clock even if your VPS/dedicated host is in another region.
# Valid values:
#   - IANA region/city IDs: "Asia/Ho_Chi_Minh", "Asia/Tokyo", "Asia/Singapore",
#     "Europe/London", "Europe/Berlin", "America/New_York", "America/Los_Angeles"
#   - GMT/UTC offsets: "GMT+7", "UTC+7", "+07:00", "GMT-5"
#   - OS system clock: "SYSTEM"
# Default: "Asia/Ho_Chi_Minh"
timezone: "Asia/Ho_Chi_Minh"

# ------------------------------------------------------------------------------
# Restart Schedule
# ------------------------------------------------------------------------------
# Purpose: Defines when the server automatically restarts (in 24-hour format).
# Valid formats:
#   - 'DAILY;HH:mm'   : Restarts every day at HH:mm (Example: 'DAILY;12:00')
#   - 'WEEKDAY;HH:mm' : Restarts on a specific day (Example: 'MONDAY;06:00')
#     Valid weekdays: MONDAY, TUESDAY, WEDNESDAY, THURSDAY, FRIDAY, SATURDAY, SUNDAY
# Default:
#   - 'DAILY;12:00'
#   - 'DAILY;00:00'
#   - 'MONDAY;06:00'
#   - 'FRIDAY;18:00'
restart-schedule:
  - 'DAILY;12:00'
  - 'DAILY;00:00'
  - 'MONDAY;06:00'
  - 'FRIDAY;18:00'

# Purpose: Countdown milestones (in seconds) before the server restarts.
#          At each milestone, chat, title, action bar, sound, and Discord alerts fire.
# Valid values: List of positive integers (seconds)
# Default: [60, 30, 10, 5, 4, 3, 2, 1]
countdown-times:
  - 60
  - 30
  - 10
  - 5
  - 4
  - 3
  - 2
  - 1

# ------------------------------------------------------------------------------
# BungeeCord / Velocity Lobby Transfer
# ------------------------------------------------------------------------------
# Purpose: Automatically sends online players to a lobby server before shutdown
#          so they stay connected to your network.
bungeecord:
  # Enable or disable lobby transfer before restart (true | false). Default: true
  enabled: true

  # Target lobby server name as configured in BungeeCord / Velocity. Default: "lobby"
  lobby-server: "lobby"

  # Delay in ticks (20 ticks = 1 second) after sending players to lobby
  # before kicking remaining players and stopping the server. Default: 20
  send-delay-ticks: 20

# ------------------------------------------------------------------------------
# Safe Restart Mechanism
# ------------------------------------------------------------------------------
# Purpose: Protects world data and player inventories during shutdown.
safe-restart:
  # Save all loaded worlds before shutting down (true | false). Default: true
  save-worlds: true

  # Safely kick any remaining players before shutdown (true | false). Default: true
  kick-players-before-shutdown: true

  # Console command executed to restart the server.
  # Common values: "restart" (Spigot/Paper) or "stop" (for auto-restart shell loops)
  # Default: "restart"
  restart-command: "restart"

  # Optional list of console commands to run right before restarting.
  # Example: ["save-all", "authme save"]
  # Default: []
  commands-before-restart: []

# ------------------------------------------------------------------------------
# Sound Effects
# ------------------------------------------------------------------------------
# Purpose: Plays a sound effect to online players on each countdown milestone.
sound:
  # Enable or disable countdown sounds (true | false). Default: true
  enabled: true

  # Minecraft sound name (compatible with 1.18 - 26.x).
  # Examples: "BLOCK_NOTE_BLOCK_PLING", "ENTITY_EXPERIENCE_ORB_PICKUP", "UI_BUTTON_CLICK"
  # Default: "BLOCK_NOTE_BLOCK_PLING"
  name: "BLOCK_NOTE_BLOCK_PLING"

  # Sound volume (0.0 - 2.0+). Default: 1.0
  volume: 1.0

  # Sound pitch (0.5 - 2.0). Default: 1.2
  pitch: 1.2
```

</details>

<details>
<summary><b>🔔 discord.yml</b> — Full Discord Webhook settings, embeds, mentions, flags & per-event alerts</summary>

```yaml
# ==============================================================================
#                  ROYAUTORESTART - DISCORD WEBHOOK CONFIGURATION
# ==============================================================================
# Automatically send server restart notifications to a Discord channel via Webhook.
# All requests are sent asynchronously with rate-limit handling and retries so
# they never lag your server.
#
# ------------------------------------------------------------------------------
# HOW TO CREATE A DISCORD WEBHOOK (STEP-BY-STEP):
#   1. Open Discord and go to the server where you want notifications.
#   2. Right-click the target text channel (e.g. #server-status) -> Edit Channel.
#   3. Click "Integrations" in the left sidebar -> "Webhooks" -> "New Webhook".
#   4. Give the webhook a name (e.g. "Server Status") and optional avatar.
#   5. Click "Copy Webhook URL".
#   6. Paste that URL into `webhook-url` below (keep the quotes!), and set
#      `enabled: true`.
#   7. Run `/rar reload` in-game or from console.
#
# SECURITY NOTE:
#   Treat your Webhook URL like a password! Anyone with the URL can post to
#   that channel. RoyAutoRestart never prints your webhook URL to console/logs.
#
# AVAILABLE PLACEHOLDERS:
#   %time%      - Remaining countdown seconds (available in countdown event)
#   %time_now%  - Current formatted date & time in your configured timezone
#   %timezone%  - Configured timezone ID (e.g. Asia/Ho_Chi_Minh)
#   %version%   - Current RoyAutoRestart plugin version
# ==============================================================================

enabled: false
webhook-url: ""
username: "RoyAutoRestart"
avatar-url: ""
tts: false
thread-name: ""

flags:
  suppress-embeds: false
  suppress-notifications: false

allowed-mentions:
  parse:
    - "roles"
    - "users"
  roles: []
  users: []

notify-intervals:
  - 60
  - 30
  - 10
  - 5

embed-defaults:
  author:
    name: "RoyAutoRestart System"
    url: ""
    icon-url: ""
  footer:
    text: "RoyAutoRestart v%version% • %time_now% (%timezone%)"
    icon-url: ""

events:
  countdown:
    enabled: true
    content: ""
    embed:
      enabled: true
      title: "⏳ Scheduled Server Restart"
      url: ""
      description: "The server will restart in **%time%** seconds. Please wrap up your current activities!"
      color: "#FFAA00"
      timestamp: true
      author:
        name: ""
        url: ""
        icon-url: ""
      footer:
        text: ""
        icon-url: ""
      thumbnail:
        url: ""
      image:
        url: ""
      fields:
        - name: "Time Remaining"
          value: "%time%s"
          inline: true
        - name: "Server Time"
          value: "%time_now%"
          inline: true

  restarting-now:
    enabled: true
    content: ""
    embed:
      enabled: true
      title: "🔄 Server Restarting Now"
      url: ""
      description: "Saving worlds and restarting the server now. We will be back online shortly!"
      color: "#FF5555"
      timestamp: true
      author:
        name: ""
        url: ""
        icon-url: ""
      footer:
        text: ""
        icon-url: ""
      thumbnail:
        url: ""
      image:
        url: ""
      fields: []

  completed:
    enabled: true
    content: ""
    embed:
      enabled: true
      title: "✅ Server Online"
      url: ""
      description: "The server has restarted successfully and is ready for players!"
      color: "#55FF55"
      timestamp: true
      author:
        name: ""
        url: ""
        icon-url: ""
      footer:
        text: ""
        icon-url: ""
      thumbnail:
        url: ""
      image:
        url: ""
      fields:
        - name: "Plugin Version"
          value: "v%version%"
          inline: true
        - name: "Timezone"
          value: "%timezone%"
          inline: true

  cancelled:
    enabled: true
    content: ""
    embed:
      enabled: true
      title: "❌ Restart Cancelled"
      url: ""
      description: "The pending server restart has been cancelled by an administrator."
      color: "#AAAAAA"
      timestamp: true
      author:
        name: ""
        url: ""
        icon-url: ""
      footer:
        text: ""
        icon-url: ""
      thumbnail:
        url: ""
      image:
        url: ""
      fields: []

  failed:
    enabled: true
    content: ""
    embed:
      enabled: true
      title: "⚠️ Restart Alert"
      url: ""
      description: "The server did not complete its restart within the expected time. Please check the console."
      color: "#AA0000"
      timestamp: true
      author:
        name: ""
        url: ""
        icon-url: ""
      footer:
        text: ""
        icon-url: ""
      thumbnail:
        url: ""
      image:
        url: ""
      fields: []
```

</details>

<details>
<summary><b>🌐 lang/en_us.yml</b> — Default English language file (GenZ Smallcaps style)</summary>

```yaml
day-names:
  DAILY: 'ᴅᴀɪʟʏ'
  MONDAY: 'ᴍᴏɴᴅᴀʏ'
  TUESDAY: 'ᴛᴜᴇѕᴅᴀʏ'
  WEDNESDAY: 'ᴡᴇᴅɴᴇѕᴅᴀʏ'
  THURSDAY: 'ᴛʜᴜʀѕᴅᴀʏ'
  FRIDAY: 'ꜰʀɪᴅᴀʏ'
  SATURDAY: 'ѕᴀᴛᴜʀᴅᴀʏ'
  SUNDAY: 'ѕᴜɴᴅᴀʏ'

time-units:
  days: 'ᴅᴀʏѕ'
  hours: 'ʜᴏᴜʀѕ'
  minutes: 'ᴍɪɴᴜᴛᴇѕ'
  seconds: 'ѕᴇᴄᴏɴᴅѕ'

title:
  enabled: true
  title: '<gradient:#FF416C:#8A2387>&lѕᴇʀᴠᴇʀ ʀᴇѕᴛᴀʀᴛ</gradient>'
  subtitle: '&#f1c40fʙʀʙ ɪɴ &#e74c3c%time%&#f1c40f ѕᴇᴄѕ, ʜᴏʟᴅ ᴛɪɢʜᴛ!'
  fade-in: 10
  stay: 25
  fade-out: 10

actionbar:
  enabled: true
  message: '&#f39c12⚡ ɴᴀᴘ ᴛɪᴍᴇ ɪɴ &#e74c3c%time%&#f39c12ѕ — ᴡʀᴀᴘ ᴜᴘ ʏᴏᴜʀ ѕᴛᴜꜰꜰ!'

messages:
  chat-countdown: '&#e74c3c&l[ѕᴇʀᴠᴇʀ] &#ffffffʏᴏ, ѕᴇʀᴠᴇʀ ɪѕ ʀᴇѕᴛᴀʀᴛɪɴɢ ɪɴ &#f1c40f%time% &#ffffffѕᴇᴄᴏɴᴅѕ! ɴᴏ ᴘᴀɴɪᴄ!'
  saving: '&#f39c12&l[ѕᴇʀᴠᴇʀ] &#ffffffѕᴀᴠɪɴɢ ᴀʟʟ ᴡᴏʀʟᴅ ᴅᴀᴛᴀ, ʟᴇᴛ ɪᴛ ᴄᴏᴏᴋ...'
  saved: '&#2ecc71&l[ѕᴇʀᴠᴇʀ] &#ffffffᴀʟʟ ᴡᴏʀʟᴅѕ ѕᴀᴠᴇᴅ ѕᴀꜰᴇʟʏ! ᴡᴇ ɢᴏᴏᴅ!'
  kick-lobby: '&#e74c3c&l[ѕᴇʀᴠᴇʀ ʀᴇѕᴛᴀʀᴛɪɴɢ]\n&#f1c40fʏᴇᴇᴛɪɴɢ ʏᴏᴜ ᴛᴏ ᴛʜᴇ ʟᴏʙʙʏ ꜰᴏʀ ᴀ ѕᴇᴄ...'
  kick-shutdown: '&#e74c3c&l[ѕᴇʀᴠᴇʀ ʀᴇѕᴛᴀʀᴛ]\n\n&#ffffffѕᴇʀᴠᴇʀ ɪѕ ᴛᴀᴋɪɴɢ ᴀ ǫᴜɪᴄᴋ ʀᴇʙᴏᴏᴛ ɴᴀᴘ.\n&#f1c40fʜᴏᴘ ʙᴀᴄᴋ ɪɴ 1-2 ᴍɪɴᴜᴛᴇѕ, ʙᴇѕᴛɪᴇ!'

  infotime:
    header: '&#f1c40f⌚ &lɴᴇxᴛ ѕᴄʜᴇᴅᴜʟᴇᴅ ʀᴇѕᴛᴀʀᴛ:'
    time: '&#7f8c8d➥ &#2ecc71ᴛɪᴍᴇ: &#ffffff%hour%:%minute%'
    day: '&#7f8c8d➥ &#2ecc71ᴅᴀʏ: &#ffffff%day%'
    remaining: '&#7f8c8d➥ &#2ecc71ʀᴇᴍᴀɪɴɪɴɢ: &#ffffff%days% %hours% %minutes% %seconds%'
    not-found: '&#e74c3cɴᴏ ѕᴄʜᴇᴅᴜʟᴇᴅ ʀᴇѕᴛᴀʀᴛ ꜰᴏᴜɴᴅ ɪɴ ᴄᴏɴꜰɪɢ! ᴄʜɪʟʟ ᴍᴏᴅᴇ ᴏɴ.'

  commands:
    no-permission: '&#e74c3cɴᴀʜ ꜰᴀᴍ, ʏᴏᴜ ᴅᴏɴ''ᴛ ʜᴀᴠᴇ ᴘᴇʀᴍɪѕѕɪᴏɴ ꜰᴏʀ ᴛʜᴀᴛ!'
    invalid-time: '&#e74c3cᴛɪᴍᴇ ᴍᴜѕᴛ ʙᴇ ᴀ ᴘᴏѕɪᴛɪᴠᴇ ᴡʜᴏʟᴇ ɴᴜᴍʙᴇʀ (ѕᴇᴄᴏɴᴅѕ)!'
    invalid-delay: '&#e74c3cᴅᴇʟᴀʏ ᴍᴜѕᴛ ʙᴇ ᴀ ᴘᴏѕɪᴛɪᴠᴇ ᴡʜᴏʟᴇ ɴᴜᴍʙᴇʀ (ѕᴇᴄᴏɴᴅѕ)!'
    invalid-command: '&#e74c3cᴡʀᴏɴɢ ᴠɪʙᴇ! ᴛʀʏ: &#ffffff/%label% <reload|start|cancel|infotime|version>'
    already-restarting: '&#e74c3cᴀ ʀᴇѕᴛᴀʀᴛ ᴄᴏᴜɴᴛᴅᴏᴡɴ ɪѕ ᴀʟʀᴇᴀᴅʏ ʀᴜɴɴɪɴɢ!'
    not-restarting: '&#e74c3cɴᴏ ᴀᴄᴛɪᴠᴇ ʀᴇѕᴛᴀʀᴛ ᴛᴏ ᴄᴀɴᴄᴇʟ ʀɪɢʜᴛ ɴᴏᴡ!'
    cancel-success: '&#2ecc71ʀᴇѕᴛᴀʀᴛ ᴄᴀɴᴄᴇʟʟᴇᴅ! ᴄʀɪѕɪѕ ᴀᴠᴇʀᴛᴇᴅ, ᴋᴇᴇᴘ ɢʀɪɴᴅɪɴɢ!'
    reload-success: '&#2ecc71ᴄᴏɴꜰɪɢ & ʟᴀɴɢ ꜰɪʟᴇѕ ʀᴇʟᴏᴀᴅᴇᴅ! ꜰʀᴇѕʜ ᴀѕ ᴇᴠᴇʀ!'
    start-success: '&#2ecc71ʟᴇᴛ''ѕ ɢᴏ! ѕᴇʀᴠᴇʀ ʀᴇѕᴛᴀʀᴛ ѕᴛᴀʀᴛᴇᴅ ꜰᴏʀ %time% ѕᴇᴄᴏɴᴅѕ!'
    version:
      checking: '&#f1c40f🔍 ᴄʜᴇᴄᴋɪɴɢ ꜰᴏʀ ᴜᴘᴅᴀᴛᴇѕ ᴏɴ ѕᴘɪɢᴏᴛᴍᴄ...'
      up-to-date: '&#2ecc71✔ ʏᴏᴜ''ʀᴇ ᴠɪʙɪɴɢ ᴏɴ ᴛʜᴇ ʟᴀᴛᴇѕᴛ ᴠᴇʀѕɪᴏɴ (&#ffffff%current%&#2ecc71)!'
      outdated: '&#f39c12✨ ɴᴇᴡ ᴜᴘᴅᴀᴛᴇ ᴅʀᴏᴘᴘᴇᴅ! ᴄᴜʀʀᴇɴᴛ: &#e74c3c%current% &#7f8c8d→ &#2ecc71ʟᴀᴛᴇѕᴛ: %latest% <click:open_url:''%url%''><hover:show_text:''&#2ecc71ᴄʟɪᴄᴋ ᴛᴏ ᴏᴘᴇɴ ѕᴘɪɢᴏᴛᴍᴄ!''>&#55ffff&n[ᴅᴏᴡɴʟᴏᴀᴅ]</hover></click>'
      ahead: '&#55ffff🚀 ᴏʜᴏ! ʏᴏᴜ''ʀᴇ ᴏɴ ᴀ ᴅᴇᴠ/ʙᴇᴛᴀ ʙᴜɪʟᴅ (&#ffffff%current%&#55ffff vs ᴘᴜʙʟɪᴄ &#ffffff%latest%&#55ffff)!'
      error: '&#e74c3c❌ ᴄᴏᴜʟᴅɴ''ᴛ ʀᴇᴀᴄʜ ѕᴘɪɢᴏᴛᴍᴄ ʀɪɢʜᴛ ɴᴏᴡ. ᴛʀʏ ᴀɢᴀɪɴ ʟᴀᴛᴇʀ!'
    help:
      - '&#7f8c8d&m-----------------&r <gradient:#f39c12:#f1c40f>&l[ ʀᴏʏᴀᴜᴛᴏʀᴇѕᴛᴀʀᴛ ]</gradient> &#7f8c8d&m-----------------'
      - '&#2ecc71/%label% reload &#7f8c8d- &#ffffffʀᴇʟᴏᴀᴅ ᴄᴏɴꜰɪɢ ᴀɴᴅ ʟᴀɴɢᴜᴀɢᴇ ꜰɪʟᴇѕ'
      - '&#2ecc71/%label% start <seconds> [message] [delay] &#7f8c8d- &#ffffffѕᴛᴀʀᴛ ᴀ ᴍᴀɴᴜᴀʟ ʀᴇѕᴛᴀʀᴛ'
      - '&#2ecc71/%label% cancel &#7f8c8d- &#ffffffᴄᴀɴᴄᴇʟ ᴛʜᴇ ᴄᴜʀʀᴇɴᴛ ʀᴇѕᴛᴀʀᴛ ᴄᴏᴜɴᴛᴅᴏᴡɴ'
      - '&#2ecc71/%label% infotime &#7f8c8d- &#ffffffᴄʜᴇᴄᴋ ɴᴇxᴛ ѕᴄʜᴇᴅᴜʟᴇᴅ ʀᴇѕᴛᴀʀᴛ ᴛɪᴍᴇ'
      - '&#2ecc71/%label% version &#7f8c8d- &#ffffffᴄʜᴇᴄᴋ ᴘʟᴜɢɪɴ ᴠᴇʀѕɪᴏɴ & ᴜᴘᴅᴀᴛᴇѕ'
      - '&#7f8c8d&m----------------------------------------------------'
```

</details>

<details>
<summary><b>🌐 lang/vi_vn.yml</b> — Vietnamese language file</summary>

```yaml
day-names:
  DAILY: 'Hàng ngày'
  MONDAY: 'Thứ Hai'
  TUESDAY: 'Thứ Ba'
  WEDNESDAY: 'Thứ Tư'
  THURSDAY: 'Thứ Năm'
  FRIDAY: 'Thứ Sáu'
  SATURDAY: 'Thứ Bảy'
  SUNDAY: 'Chủ Nhật'

time-units:
  days: 'ngày'
  hours: 'giờ'
  minutes: 'phút'
  seconds: 'giây'

title:
  enabled: true
  title: '<gradient:#FF416C:#8A2387>&lKHỞI ĐỘNG LẠI</gradient>'
  subtitle: '&#f1c40fMáy chủ sẽ khởi động lại sau &#e74c3c%time%&#f1c40f giây'
  fade-in: 10
  stay: 25
  fade-out: 10

actionbar:
  enabled: true
  message: '&#f39c12⚠️ Máy chủ khởi động lại trong &#e74c3c%time% &#f39c12giây...'

messages:
  chat-countdown: '&#e74c3c&l[Hệ thống] &#ffffffMáy chủ sẽ khởi động lại sau &#f1c40f%time% &#ffffffgiây!'
  saving: '&#f39c12&l[Hệ thống] &#ffffffĐang tiến hành lưu toàn bộ dữ liệu thế giới, vui lòng chờ...'
  saved: '&#2ecc71&l[Hệ thống] &#ffffffĐã lưu an toàn toàn bộ dữ liệu thế giới!'
  kick-lobby: '&#e74c3c&l[Máy chủ đang khởi động lại]\n&#f1c40fĐang kết nối bạn về máy chủ Lobby, vui lòng đợi giây lát...'
  kick-shutdown: '&#e74c3c&l[KHỞI ĐỘNG LẠI MÁY CHỦ]\n\n&#ffffffMáy chủ đang được bảo trì / khởi động lại theo lịch.\n&#f1c40fVui lòng kết nối lại sau 1-2 phút!'

  infotime:
    header: '&#f1c40f⌚ &lLỊCH KHỞI ĐỘNG LẠI KẾ TIẾP:'
    time: '&#7f8c8d➥ &#2ecc71Thời gian: &#ffffff%hour%:%minute%'
    day: '&#7f8c8d➥ &#2ecc71Ngày: &#ffffff%day%'
    remaining: '&#7f8c8d➥ &#2ecc71Còn lại: &#ffffff%days% %hours% %minutes% %seconds%'
    not-found: '&#e74c3cKhông tìm thấy lịch khởi động lại nào trong cấu hình!'

  commands:
    no-permission: '&#e74c3cBạn không có quyền thực hiện lệnh này!'
    invalid-time: '&#e74c3cThời gian đếm ngược phải là số nguyên dương hợp lệ (giây)!'
    invalid-delay: '&#e74c3cThời gian chờ (delay) phải là số nguyên dương hợp lệ (giây)!'
    invalid-command: '&#e74c3cCú pháp không hợp lệ! Sử dụng: &#ffffff/%label% <reload|start|cancel|infotime|version>'
    already-restarting: '&#e74c3cMáy chủ đã và đang trong tiến trình đếm ngược khởi động lại!'
    not-restarting: '&#e74c3cHiện tại không có tiến trình khởi động lại nào đang diễn ra để hủy!'
    cancel-success: '&#2ecc71Đã hủy bỏ tiến trình khởi động lại máy chủ thành công!'
    reload-success: '&#2ecc71Đã tải lại cấu hình và file ngôn ngữ thành công!'
    start-success: '&#2ecc71Đã bắt đầu tiến trình khởi động lại máy chủ trong %time% giây!'
    version:
      checking: '&#f1c40f🔍 Đang kiểm tra phiên bản mới trên SpigotMC...'
      up-to-date: '&#2ecc71✔ Bạn đang sử dụng phiên bản mới nhất (&#ffffff%current%&#2ecc71)!'
      outdated: '&#f39c12✨ Đã có bản cập nhật mới! Hiện tại: &#e74c3c%current% &#7f8c8d→ &#2ecc71Mới nhất: %latest% <click:open_url:''%url%''><hover:show_text:''&#2ecc71Nhấn để mở trang SpigotMC!''>&#55ffff&n[Tải xuống]</hover></click>'
      ahead: '&#55ffff🚀 Bạn đang chạy bản thử nghiệm/dev (&#ffffff%current%&#55ffff so với bản công khai &#ffffff%latest%&#55ffff)!'
      error: '&#e74c3c❌ Không thể kết nối tới SpigotMC lúc này. Vui lòng thử lại sau!'
    help:
      - '&#7f8c8d&m-----------------&r <gradient:#f39c12:#f1c40f>&l[ ROYAUTORESTART ]</gradient> &#7f8c8d&m-----------------'
      - '&#2ecc71/%label% reload &#7f8c8d- &#ffffffTải lại toàn bộ cấu hình và file ngôn ngữ'
      - '&#2ecc71/%label% start <giây> [tin nhắn] [delay] &#7f8c8d- &#ffffffBắt đầu khởi động lại thủ công'
      - '&#2ecc71/%label% cancel &#7f8c8d- &#ffffffHủy bỏ tiến trình khởi động lại đang đếm ngược'
      - '&#2ecc71/%label% infotime &#7f8c8d- &#ffffffXem thông tin thời gian khởi động lại kế tiếp'
      - '&#2ecc71/%label% version &#7f8c8d- &#ffffffKiểm tra phiên bản plugin và bản cập nhật'
      - '&#7f8c8d&m----------------------------------------------------'
```

</details>

<div align="right"><a href="#readme-top">⬆ Back to Top</a></div>

---

## 📊 Live bStats Metrics

<div align="center">
  <a href="https://bstats.org/plugin/bukkit/RoyAutoRestart/35856">
    <img src="https://bstats.org/signatures/bukkit/RoyAutoRestart.svg" alt="bStats Metrics" />
  </a>
</div>

<div align="right"><a href="#readme-top">⬆ Back to Top</a></div>

---

## 💬 Community, Support & Source Code

<div align="center">

<a href="https://discord.gg/zNpkXGFQRS">
  <img src="https://invidget.switchblade.xyz/zNpkXGFQRS" alt="RoyMC Discord Server" />
</a>

<br/><br/>

<a href="https://www.spigotmc.org/resources/%E2%9A%A1-royautorestart-smooth-safe-auto-restart-1-18-26-3.124361/">
  <img src="https://img.shields.io/badge/Download%20on-SpigotMC-ED8106?style=for-the-badge&logo=spigotmc&logoColor=white" alt="Download on SpigotMC" />
</a>
<a href="https://github.com/thanhcuon/RoyAutoRestart">
  <img src="https://img.shields.io/badge/Source%20Code-GitHub-181717?style=for-the-badge&logo=github" alt="GitHub Repository" />
</a>

<br/><br/>

If **RoyAutoRestart** helps keep your server running smoothly, please consider leaving a **⭐ 5-star review** on [SpigotMC](https://www.spigotmc.org/resources/%E2%9A%A1-royautorestart-smooth-safe-auto-restart-1-18-26-3.124361/) and starring this repository!

</div>

<div align="right"><a href="#readme-top">⬆ Back to Top</a></div>
