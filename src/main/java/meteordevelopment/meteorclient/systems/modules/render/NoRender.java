package meteordevelopment.meteorclient.systems.modules.render;

import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorcompat.StandIns;
import net.ccbluex.liquidbounce.features.module.modules.render.DoRender;
import net.ccbluex.liquidbounce.features.module.modules.render.ModuleAntiBlind;

import static net.ccbluex.liquidbounce.features.module.modules.render.ModuleAntiBlind.canRender;

/** AntiBlind owns the flags. Meteor mixins can add their own options to these groups. */
public class NoRender extends Module {
    private final SettingGroup sgOverlay = settings.createGroup("Overlay");
    private final SettingGroup sgHUD = settings.createGroup("HUD");

    public NoRender() { super(StandIns.CATEGORY, "no-render", "LiquidBounce AntiBlind"); }

    public boolean noPortalOverlay() { return !canRender(DoRender.PORTAL_OVERLAY); }
    public boolean noSpyglassOverlay() { return !canRender(DoRender.SPYGLASS_OVERLAY); }
    public boolean noNausea() { return !canRender(DoRender.NAUSEA); }
    public boolean noPumpkinOverlay() { return !canRender(DoRender.PUMPKIN_BLUR); }
    public boolean noPowderedSnowOverlay() { return !canRender(DoRender.POWDER_SNOW_FOG); }
    public boolean noFireOverlay() { return ModuleAntiBlind.INSTANCE.getFireOpacityPercentage() == 0; }
    public boolean noInWallOverlay() { return !canRender(DoRender.WALL_OVERLAY); }
    public boolean noGuiBackground() { return !canRender(DoRender.GUI_BACKGROUND); }
    public boolean noTotemAnimation() { return !canRender(DoRender.FLOATING_ITEMS); }
    public boolean noEatParticles() { return !canRender(DoRender.EAT_PARTICLES); }
    public boolean noBossBar() { return !canRender(DoRender.BOSS_BARS); }
    public boolean noTitle() { return !canRender(DoRender.TITLE); }
    public boolean noWorldBorder() { return !canRender(DoRender.WORLD_BORDER); }
    public boolean noBlindness() { return !canRender(DoRender.BLINDING); }
    public boolean noDarkness() { return !canRender(DoRender.DARKNESS); }
    public boolean noEnchTableBook() { return !canRender(DoRender.ENCHANT_TABLE_BOOK); }
    public boolean noSignText() { return !canRender(DoRender.SIGN_TEXT); }
    public boolean noBlockBreakOverlay() { return !canRender(DoRender.BLOCK_BREAK_OVERLAY); }
    public boolean noBeaconBeams() { return !canRender(DoRender.BEACON_BEAMS); }
    public boolean noFallingBlocks() { return !canRender(DoRender.FALLING_BLOCKS); }
    public boolean noMapMarkers() { return !canRender(DoRender.MAP_MARKERS); }
    public boolean noMapContents() { return !canRender(DoRender.MAP_CONTENTS); }
    public boolean noArmor() { return !canRender(DoRender.ARMOR); }
    public boolean noMobInSpawner() { return !canRender(DoRender.MOB_IN_SPAWNER); }
}
