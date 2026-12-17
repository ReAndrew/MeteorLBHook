package meteordevelopment.meteorclient.utils.entity.fakeplayer;

import com.mojang.authlib.GameProfile;
import net.ccbluex.liquidbounce.utils.world.WorldExtensionsKt;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.PlayerSkin;

import java.util.UUID;

/** A local entity in LiquidBounce's negative ID space, independent of the command's player list. */
public class FakePlayerEntity extends RemotePlayer {
    public boolean doNotPush;
    public boolean hideWhenInsideCamera;
    public boolean noHit;

    private final PlayerInfo info = new PlayerInfo(getGameProfile(), false) {
        @Override public PlayerSkin getSkin() { return DefaultPlayerSkin.get(getProfile()); }
    };

    public FakePlayerEntity(Player player, String name, float health, boolean copyInv) {
        super((ClientLevel) player.level(), new GameProfile(UUID.randomUUID(), name));
        setId(WorldExtensionsKt.nextLocalEntityId(level()));
        copyPosition(player);
        yRotO = getYRot();
        xRotO = getXRot();
        yHeadRotO = yHeadRot = player.yHeadRot;
        yBodyRotO = yBodyRot = player.yBodyRot;
        getAttributes().assignAllValues(player.getAttributes());
        setPose(player.getPose());
        setHealth(health);
        if (health > getHealth()) {
            float extra = health - getHealth();
            var limit = getAttribute(Attributes.MAX_ABSORPTION);
            if (limit != null && extra > getMaxAbsorption()) limit.setBaseValue(extra);
            setAbsorptionAmount(extra);
        }
        if (copyInv) {
            var from = player.getInventory();
            var to = getInventory();
            for (int i = 0; i < to.getContainerSize(); i++) to.setItem(i, from.getItem(i).copy());
            to.setSelectedSlot(from.getSelectedSlot());
        }
    }

    @Override public int getId() { return super.getId(); }
    @Override protected PlayerInfo getPlayerInfo() { return info; }

    public void spawn() {
        var mc = Minecraft.getInstance();
        if (!mc.isSameThread()) { mc.execute(this::spawn); return; }
        var world = mc.level;
        // ClientLevel.addEntity removes an existing occupant before adding the new entity.
        if (world != level() || getId() >= 0 || world.getEntity(getId()) != null) return;
        unsetRemoved();
        world.addEntity(this);
    }

    public void despawn() {
        var mc = Minecraft.getInstance();
        if (!mc.isSameThread()) { mc.execute(this::despawn); return; }
        var world = mc.level;
        if (world == level() && world.getEntity(getId()) == this)
            world.removeEntity(getId(), RemovalReason.DISCARDED);
    }

    @Override public boolean isPushable() { return !doNotPush && super.isPushable(); }
    @Override public boolean isPickable() { return !noHit && super.isPickable(); }
    @Override public boolean isAttackable() { return !noHit && super.isAttackable(); }
    @Override public boolean shouldRender(double x, double y, double z) {
        return (!hideWhenInsideCamera || !getBoundingBox().contains(x, y, z)) && super.shouldRender(x, y, z);
    }
}
