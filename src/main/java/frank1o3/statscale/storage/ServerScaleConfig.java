package frank1o3.statscale.storage;

import com.frank1o3.franklylib.config.ConfigEntry;
import com.frank1o3.franklylib.config.Range;

public class ServerScaleConfig {
    // Default configuration values
    @ConfigEntry
    @Range(min = 0.01, max = 64.0)
    public double maxScaleLimit = 16.0f;

    /** Days an inactive player's scale entry is retained; 0 disables cleanup. */
    @ConfigEntry
    @Range(min = 0, max = 36500)
    public int scaleDataRetentionDays = 30;

    @ConfigEntry
    @Range(min = -4.0, max = 4.0)
    public double exponentMaxHealth = 1;

    @ConfigEntry
    @Range(min = -4.0, max = 4.0)
    public double exponentAttackDamage = 0.9;

    @ConfigEntry
    @Range(min = -4.0, max = 4.0)
    public double exponentReach = 0.8;

    @ConfigEntry
    @Range(min = -4.0, max = 4.0)
    public double exponentStepHeight = 0.85;

    @ConfigEntry
    @Range(min = -4.0, max = 4.0)
    public double exponentJumpStrength = 0.4;

    @ConfigEntry
    @Range(min = -4.0, max = 4.0)
    public double exponentMovementSpeed = 0.4;

    @ConfigEntry
    @Range(min = -4.0, max = 4.0)
    public double exponentFallDistance = 0.5;

    @ConfigEntry
    @Range(min = -4.0, max = 4.0)
    public double exponentKnockBackResistance = 0.25;
}
