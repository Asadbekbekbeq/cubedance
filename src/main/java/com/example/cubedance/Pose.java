package com.example.cubedance;

/**
 * One animation frame. Angles are radians in Minecraft model space.
 * Negative pitch swings a limb forward. Positive roll on the right arm/leg and
 * negative roll on the left arm/leg move it away from the body.
 */
public final class Pose {
    public final Limb head = new Limb(), body = new Limb();
    public final Limb rightArm = new Limb(), leftArm = new Limb();
    public final Limb rightLeg = new Limb(), leftLeg = new Limb();
    /** Upward hop in blocks. */
    public float hop;
    /** Whole-player turn in degrees. */
    public float spin;
    /** Hip sway in pixels, positive toward the player's right. */
    public float hips;

    public static final class Limb {
        public float pitch, yaw, roll;

        public void set(float pitch, float yaw, float roll) {
            this.pitch = pitch;
            this.yaw = yaw;
            this.roll = roll;
        }
    }
}
