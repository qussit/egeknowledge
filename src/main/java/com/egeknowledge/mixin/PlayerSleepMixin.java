package com.egeknowledge.mixin;

import com.egeknowledge.mod.EgeServer;
import com.mojang.datafixers.util.Either;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Unit;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Intercepts the moment the server would put a player to sleep. The decision
 * is delegated to {@link EgeServer#sleep} which shows the task screen instead
 * of sleeping, and {@code Either.left(OTHER_PROBLEM)} (which has no chat
 * message) is returned so vanilla stays quiet and never marks the bed occupied.
 */
@Mixin(Player.class)
public abstract class PlayerSleepMixin {

    @Inject(method = "startSleepInBed", at = @At("HEAD"), cancellable = true)
    private void egeknowledge$beforeSleep(BlockPos pos, CallbackInfoReturnable<Either<Player.BedSleepingProblem, Unit>> cir) {
        if (!((Object) this instanceof ServerPlayer self)) return;
        if (self.level().isClientSide) return;
        if (EgeServer.sleep == null) return;
        if (EgeServer.sleep.onSleepAttempt(self, pos)) {
            cir.setReturnValue(Either.left(Player.BedSleepingProblem.OTHER_PROBLEM));
        }
    }
}
