package com.crystalpractice.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
public class MinecraftMixin {
    @Shadow private int rightClickDelay;

    // Removes the place delay, only in your own world or LAN host
    @Inject(method = "tick", at = @At("HEAD"))
    private void fastPlace(CallbackInfo ci) {
        Minecraft mc = (Minecraft) (Object) this;
        if (mc.player == null || !mc.hasSingleplayerServer()) return;
        ItemStack held = mc.player.getMainHandItem();
        if (held.is(Items.END_CRYSTAL) || held.is(Items.RESPAWN_ANCHOR) || held.is(Items.GLOWSTONE)) {
            rightClickDelay = 0;
        }
    }
}
