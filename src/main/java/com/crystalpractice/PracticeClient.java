package com.crystalpractice;

import java.util.ArrayList;
import java.util.List;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RespawnAnchorBlock;
import net.minecraft.world.level.block.state.BlockState;

public class PracticeMod implements ModInitializer {
    private record Pending(ServerLevel level, BlockPos pos, ServerPlayer player) {}
    private final List<Pending> pending = new ArrayList<>();

    @Override
    public void onInitialize() {
        UseBlockCallback.EVENT.register((player, world, hand, hit) -> {
            if (world instanceof ServerLevel level && player instanceof ServerPlayer sp
                    && sp.getItemInHand(hand).is(Items.RESPAWN_ANCHOR)) {
                BlockPos clicked = hit.getBlockPos();
                if (!level.getBlockState(clicked).is(Blocks.RESPAWN_ANCHOR)) {
                    BlockPos side = clicked.relative(hit.getDirection());
                    if (!level.getBlockState(side).is(Blocks.RESPAWN_ANCHOR)) {
                        pending.add(new Pending(level, side, sp));
                    }
                    pending.add(new Pending(level, clicked, sp));
                }
            }
            return InteractionResult.PASS;
        });

        ServerTickEvents.END_SERVER_TICK.register(server -> {
            pending.forEach(this::charge);
            pending.clear();
            server.getPlayerList().getPlayers().forEach(this::refillTotem);
        });
    }

    private void charge(Pending p) {
        BlockState state = p.level().getBlockState(p.pos());
        if (!state.is(Blocks.RESPAWN_ANCHOR) || state.getValue(RespawnAnchorBlock.CHARGE) != 0) return;
        if (!p.player().isCreative() && take(p.player(), Items.GLOWSTONE).isEmpty()) return;
        p.level().setBlock(p.pos(), state.setValue(RespawnAnchorBlock.CHARGE, 1), 3);
        p.level().playSound(null, p.pos(), SoundEvents.RESPAWN_ANCHOR_CHARGE, SoundSource.BLOCKS, 1f, 1f);
    }

    private void refillTotem(ServerPlayer player) {
        if (!player.isAlive() || player.isSpectator() || !player.getOffhandItem().isEmpty()) return;
        ItemStack totem = take(player, Items.TOTEM_OF_UNDYING);
        if (!totem.isEmpty()) player.setItemInHand(InteractionHand.OFF_HAND, totem);
    }

    private ItemStack take(ServerPlayer player, Item item) {
        Inventory inv = player.getInventory();
        for (int i = 0; i < 36; i++) {
            if (inv.getItem(i).is(item)) return inv.removeItem(i, 1);
        }
        return ItemStack.EMPTY;
    }
}
