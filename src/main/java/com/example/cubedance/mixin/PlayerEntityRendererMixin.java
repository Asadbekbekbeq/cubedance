package com.example.cubedance.mixin;

import com.example.cubedance.Dance;
import com.example.cubedance.Pose;
import com.example.cubedance.client.DanceClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.Vec3f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Whole-body hops and spins. */
@Mixin(PlayerEntityRenderer.class)
public abstract class PlayerEntityRendererMixin {
    @Inject(method = "setupTransforms(Lnet/minecraft/client/network/AbstractClientPlayerEntity;"
            + "Lnet/minecraft/client/util/math/MatrixStack;FFF)V", at = @At("TAIL"))
    private void cubedance$transform(AbstractClientPlayerEntity player, MatrixStack matrices,
            float animationProgress, float bodyYaw, float tickDelta, CallbackInfo ci) {
        Dance dance = DanceClient.danceOf(player.getUuid());
        if (dance == null) {
            return;
        }
        Pose p = new Pose();
        dance.animator.animate(p, DanceClient.ticksOf(player.getUuid(), tickDelta) / 20f * dance.bpm / 60f);
        matrices.translate(0, p.hop, 0);
        matrices.multiply(Vec3f.POSITIVE_Y.getDegreesQuaternion(p.spin));
    }
}
