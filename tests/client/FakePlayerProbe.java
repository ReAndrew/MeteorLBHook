package test.mcl;

import com.mojang.authlib.GameProfile;
import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.utils.entity.fakeplayer.FakePlayerEntity;
import net.ccbluex.liquidbounce.utils.world.WorldExtensionsKt;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.UUID;

/** All profiles, items and entity IDs are synthetic. Only the clone enters the local client level. */
final class FakePlayerProbe extends FakePlayerEntity {
    private FakePlayerProbe(RemotePlayer source) {
        super(source, "MclSample", 24, true);
    }

    static void check(Minecraft mc) {
        if (!mc.hasSingleplayerServer() || !mc.isSameThread()) throw new AssertionError("Local world required");
        var world = mc.level;
        var source = new RemotePlayer(world, new GameProfile(UUID.randomUUID(), "MclSource"));
        source.setId(WorldExtensionsKt.nextLocalEntityId(world));
        source.setPos(mc.player.position().add(0, 2, 0));
        source.setYRot(42);
        source.setPose(Pose.CROUCHING);
        source.getInventory().setItem(2, new ItemStack(Items.APPLE, 3));
        source.getInventory().setSelectedSlot(2);
        var clone = new FakePlayerProbe(source);
        var other = new FakePlayerEntity(source, "MclOther", 12, false);
        int id = clone.getId(), otherId = other.getId();
        if (id >= 0 || otherId >= 0 || id == otherId || world.getEntity(id) != null)
            throw new AssertionError("Local entity IDs");
        if (!clone.position().equals(source.position()) || clone.getYRot() != 42 || clone.getPose() != source.getPose()
                || clone.getHealth() + clone.getAbsorptionAmount() != 24 || other.getHealth() != 12)
            throw new AssertionError("Clone pose or health");
        if (clone.getInventory().getSelectedSlot() != 2 || clone.getInventory().getItem(2).getCount() != 3
                || !other.getInventory().getItem(2).isEmpty()) throw new AssertionError("Clone inventory");
        clone.getInventory().getItem(2).shrink(1);
        if (source.getInventory().getItem(2).getCount() != 3) throw new AssertionError("Shared item stack");
        if (!clone.getPlayerInfo().getProfile().equals(clone.getGameProfile())
                || !clone.getSkin().equals(DefaultPlayerSkin.get(clone.getUUID())))
            throw new AssertionError("Local player information");
        clone.noHit = clone.doNotPush = clone.hideWhenInsideCamera = true;
        if (clone.isPickable() || clone.isAttackable() || clone.isPushable()
                || clone.shouldRender(clone.getX(), clone.getY() + 0.2, clone.getZ()))
            throw new AssertionError("Clone flags");
        try {
            clone.spawn();
            clone.spawn();
            other.setId(id);
            other.spawn();
            other.despawn();
            if (world.getEntity(id) != clone || clone.isRemoved()) throw new AssertionError("ID collision");
            clone.despawn();
            clone.despawn();
            if (world.getEntity(id) != null || !clone.isRemoved()) throw new AssertionError("Despawn");
            clone.spawn();
            if (world.getEntity(id) != clone || clone.isRemoved()) throw new AssertionError("Respawn");
        } finally {
            other.despawn();
            clone.despawn();
        }
        if (world.getEntity(id) != null) throw new AssertionError("Local entity leaked");
        MeteorClient.LOG.info("MCL TEST local fake player, inventory copy and ID collision passed");
    }
}
