package com.example.cubedance.mixin;

import com.example.cubedance.Dance;
import com.example.cubedance.Pose;
import com.example.cubedance.client.DanceClient;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerEntityModel.class)
public abstract class PlayerEntityModelMixin<T extends LivingEntity> extends BipedEntityModel<T> {
    @Shadow @Final public ModelPart leftSleeve;
    @Shadow @Final public ModelPart rightSleeve;
    @Shadow @Final public ModelPart leftPants;
    @Shadow @Final public ModelPart rightPants;
    @Shadow @Final public ModelPart jacket;

    /** Vanilla values from before we posed, because one model is shared by all players. */
    @Unique private final float[] cubedance$saved = new float[36];
    @Unique private boolean cubedance$posed;

    private PlayerEntityModelMixin() {
        super(0);
    }

    @Unique
    private ModelPart[] cubedance$parts() {
        return new ModelPart[] {head, body, rightArm, leftArm, rightLeg, leftLeg};
    }

    @Inject(method = "setAngles(Lnet/minecraft/entity/LivingEntity;FFFFF)V", at = @At("HEAD"))
    private void cubedance$restore(T entity, float limbAngle, float limbDistance, float age,
            float headYaw, float headPitch, CallbackInfo ci) {
        if (!cubedance$posed) {
            return;
        }
        int i = 0;
        for (ModelPart part : cubedance$parts()) {
            part.pivotX = cubedance$saved[i++];
            part.pivotY = cubedance$saved[i++];
            part.pivotZ = cubedance$saved[i++];
            part.pitch = cubedance$saved[i++];
            part.yaw = cubedance$saved[i++];
            part.roll = cubedance$saved[i++];
        }
        cubedance$posed = false;
    }

    @Inject(method = "setAngles(Lnet/minecraft/entity/LivingEntity;FFFFF)V", at = @At("TAIL"))
    private void cubedance$pose(T entity, float limbAngle, float limbDistance, float age,
            float headYaw, float headPitch, CallbackInfo ci) {
        if (!(entity instanceof PlayerEntity)) {
            return;
        }
        // All-zero inputs mean the first-person hand is being drawn: leave it alone.
        if (limbAngle == 0 && limbDistance == 0 && age == 0) {
            return;
        }
        MinecraftClient client = MinecraftClient.getInstance();
        Dance dance = DanceClient.danceOf(entity.getUuid());
        if (dance == null) {
            return;
        }
        float ticks = DanceClient.ticksOf(entity.getUuid(), client.getTickDelta());
        Pose p = new Pose();
        dance.animator.animate(p, ticks / 20f * dance.bpm / 60f);
        float blend = Math.min(1f, ticks / 5f);

        int i = 0;
        for (ModelPart part : cubedance$parts()) {
            cubedance$saved[i++] = part.pivotX;
            cubedance$saved[i++] = part.pivotY;
            cubedance$saved[i++] = part.pivotZ;
            cubedance$saved[i++] = part.pitch;
            cubedance$saved[i++] = part.yaw;
            cubedance$saved[i++] = part.roll;
        }
        cubedance$posed = true;

        // The head keeps the look direction and adds the dance on top.
        head.pitch += p.head.pitch * blend;
        head.yaw += p.head.yaw * blend;
        head.roll += p.head.roll * blend;
        cubedance$apply(body, p.body, blend);
        cubedance$apply(rightArm, p.rightArm, blend);
        cubedance$apply(leftArm, p.leftArm, blend);
        cubedance$apply(rightLeg, p.rightLeg, blend);
        cubedance$apply(leftLeg, p.leftLeg, blend);

        // Sway the hips but keep the feet planted; bend at the waist without detaching the legs.
        float shift = -p.hips * blend;
        head.pivotX += shift;
        body.pivotX += shift;
        rightArm.pivotX += shift;
        leftArm.pivotX += shift;
        float legShift = shift - 12f * (float) Math.sin(body.roll);
        float legBack = 12f * (float) Math.sin(body.pitch);
        for (ModelPart leg : new ModelPart[] {rightLeg, leftLeg}) {
            leg.pivotX += legShift;
            leg.pivotZ += legBack;
            leg.roll += legShift / 12f;
        }

        hat.copyTransform(head);
        jacket.copyTransform(body);
        rightSleeve.copyTransform(rightArm);
        leftSleeve.copyTransform(leftArm);
        rightPants.copyTransform(rightLeg);
        leftPants.copyTransform(leftLeg);
    }

    @Unique
    private static void cubedance$apply(ModelPart part, Pose.Limb limb, float blend) {
        part.pitch += (limb.pitch - part.pitch) * blend;
        part.yaw += (limb.yaw - part.yaw) * blend;
        part.roll += (limb.roll - part.roll) * blend;
    }
}
