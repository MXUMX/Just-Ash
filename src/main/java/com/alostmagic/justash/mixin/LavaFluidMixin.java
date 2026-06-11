package com.alostmagic.justash.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes; // Import for smoke particles
import net.minecraft.server.level.ServerLevel;     // Import for server-side particle spawning
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(BlockBehaviour.class)
public class LavaFluidMixin {

    @Inject(method = "neighborChanged", at = @At("HEAD"), remap = false)
    private void onDestroyIfNeighborIsLava(BlockState state, Level level, BlockPos pos, Block neighborBlock, BlockPos neighborPos, boolean isMoving, CallbackInfo ci) {
        if (!level.isClientSide()) {
            if (level.getFluidState(neighborPos).is(FluidTags.LAVA)) {
                if (isFlammableAnyDirection(state, level, pos)) {
                    crumbleBlock(level, pos);
                }
            }
        }
    }

    @Inject(method = "onPlace", at = @At("HEAD"), remap = false)
    private void onDestroyOnPlaceNextToLava(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean isMoving, CallbackInfo ci) {
        if (!level.isClientSide()) {
            if (isFlammableAnyDirection(state, level, pos)) {
                for (Direction direction : Direction.values()) {
                    BlockPos neighborPos = pos.relative(direction);
                    if (level.getFluidState(neighborPos).is(FluidTags.LAVA)) {
                        crumbleBlock(level, pos);
                        break;
                    }
                }
            }
        }
    }

    // Helper to spawn smoke and delete the block
    private void crumbleBlock(Level level, BlockPos pos) {
        // 1. Spawn particles (Only works if we cast to ServerLevel)
        if (level instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(
                    ParticleTypes.LARGE_SMOKE, // Use LARGE_SMOKE for a better "crumble" effect
                    pos.getX() + 0.5,          // Center X
                    pos.getY() + 0.5,          // Center Y
                    pos.getZ() + 0.5,          // Center Z
                    15,                        // Count: 15 particles (a "bunch")
                    0.5,                       // Spread X (0.5 covers the whole block width)
                    0.5,                       // Spread Y
                    0.5,                       // Spread Z
                    0.05                       // Speed: Slight movement
            );
        }

        // 2. Destroy the block silently (false = no drops)
        level.destroyBlock(pos, false);
    }

    private boolean isFlammableAnyDirection(BlockState state, Level level, BlockPos pos) {
        return state.isFlammable(level, pos, Direction.UP)
                || state.isFlammable(level, pos, Direction.NORTH)
                || state.isFlammable(level, pos, Direction.DOWN);
    }
}
