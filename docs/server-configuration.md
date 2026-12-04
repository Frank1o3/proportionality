# Server Configuration

Proportionality reads its server settings from `config/statscale.json`. The file is created with defaults when the server starts. After editing it, run `/scale reload` as a moderator to apply the changes without restarting.

## Options

| Setting | Default | Description |
| --- | ---: | --- |
| `maxScaleLimit` | `16.0` | Maximum scale allowed by Proportionality. The effective maximum is also capped by Minecraft's scale attribute. |
| `scaleDataRetentionDays` | `30` | Days an inactive player's saved scale is kept. Set to `0` to disable cleanup. |
| `exponentMaxHealth` | `1.0` | Scaling exponent for maximum health. |
| `exponentAttackDamage` | `0.9` | Scaling exponent for attack damage. |
| `exponentReach` | `0.8` | Scaling exponent for entity and block interaction reach. |
| `exponentStepHeight` | `0.85` | Scaling exponent for step height. |
| `exponentJumpStrength` | `0.4` | Scaling exponent for jump strength. |
| `exponentMovementSpeed` | `0.4` | Scaling exponent for movement speed. |
| `exponentFallDistance` | `0.5` | Scaling exponent for safe fall distance. |
| `exponentKnockBackResistance` | `0.25` | Scaling exponent for knockback resistance. |

For each listed attribute, the multiplier is calculated as `player scale ^ exponent`. An exponent of `1.0` scales the attribute linearly with size; lower exponents soften the change. The player's scale itself is applied directly.

## Saved player scales

Player scale and moderator freeze state are stored in the world data file `data/proportionality_scales.json`. The server saves changes automatically and restores them when a player rejoins.

Moderators can manage online players from the **Admin** tab in the scale screen opened with **K**. A frozen player cannot change their own scale from the screen; moderators can still update their value from the Admin tab.
