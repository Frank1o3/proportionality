# Proportionality

Proportionality lets players change their size while adjusting selected attributes to match. The server controls the allowed scale range, applies the changes, and saves each player's scale between sessions.

## Features

- Change your size with an in-game slider or reset it to normal.
- Adjust health, movement speed, jump strength, attack damage, reach, step height, fall distance, and knockback resistance with configurable scaling curves.
- Give moderators controls to set or freeze another online player's scale.
- Save scale data per world and restore it when players reconnect.

## Requirements

- Minecraft 26.4.1
- Fabric Loader 0.20.1 or newer
- Fabric API
- Java 25 or newer
- [FranklyLib 1.3.4 or newer](https://github.com/Frank1o3/franklylib/releases)

## Installation

Install Fabric Loader and Fabric API for Minecraft 26.4.1. Proportionality 1.2.4 requires FranklyLib 1.3.4. On a server, install Proportionality and FranklyLib on the server. Clients also need both mods to use the scale screen. Download both `.jar` files from [Proportionality Releases](https://github.com/Frank1o3/Proportionality/releases) and [FranklyLib Releases](https://github.com/Frank1o3/franklylib/releases) and place them in the instance's `mods` folder.

## Using Proportionality

Press **K** to open the scale screen. The key can be changed in Minecraft's **Controls** menu. The slider range comes from the server, and the server checks each requested change.

Moderators can switch to the **Admin** tab to look up an online player, set their scale, and freeze or unfreeze their ability to change it themselves.

Run `/scale reload` after editing the server configuration. This command requires moderator permissions.

See the [server configuration guide](https://github.com/Frank1o3/Proportionality/blob/main/docs/server-configuration.md) for available options and saved-data locations.

## Optional companion mod

AttributeFix is optional. It can remove vanilla attribute limits that otherwise restrict how small some scaled attributes can become.

## License

Proportionality is licensed under the [BSD 3-Clause License](https://github.com/Frank1o3/Proportionality/blob/main/LICENSE).
