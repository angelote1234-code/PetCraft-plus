package com.minepets.mixin;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Blocks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Mixin(targets="net.minecraft.world.entity.ai.goal.CatSitOnBlockGoal")
public abstract class CatChestMixin {
    @Inject(method="isValidTarget",at=@At("HEAD"),cancellable=true)
    private void minepets$noChests(LevelReader level,BlockPos pos,CallbackInfoReturnable<Boolean> cir){if(level.getBlockState(pos).is(Blocks.CHEST)||level.getBlockState(pos).is(Blocks.TRAPPED_CHEST))cir.setReturnValue(false);}
}
