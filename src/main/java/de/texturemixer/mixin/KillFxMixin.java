package de.texturemixer.mixin;

import de.texturemixer.killfx.KillFx;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundEntityEventPacket;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPacketListener.class)
public class KillFxMixin {
    @Inject(method = "handleEntityEvent", at = @At("TAIL"))
    private void totemring$onEvent(ClientboundEntityEventPacket packet, CallbackInfo ci) {
        int id = packet.getEventId();
        if (id != 35 && id != 3) return; // 35 = Totem gepoppt, 3 = gestorben
        Minecraft client = Minecraft.getInstance();
        if (client.level == null) return;
        Entity entity = packet.getEntity(client.level);
        if (!(entity instanceof Player)) return;
        if (id == 35) {
            de.texturemixer.killfx.PopChams.capture((Player) entity);
            KillFx.spawn(entity.position());
        }
        else KillFx.strike(entity.position());
    }
}
