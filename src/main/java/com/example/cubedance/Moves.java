package com.example.cubedance;

/** The dance choreography. Pure math: each method fills a Pose for a time in beats. */
public final class Moves {
    private static final float PI = (float) Math.PI;

    private Moves() {}

    private static float sin(float x) { return (float) Math.sin(x); }

    /** 0..1 pulse, one per beat. */
    private static float bounce(float beat) { return Math.abs(sin(beat * PI)); }

    /** Snappy -1..1 swing that changes side once per beat. */
    private static float snap(float beat) {
        return Math.max(-1f, Math.min(1f, sin(beat * PI) * 1.8f));
    }

    public static void gangnam(Pose p, float t) {
        boolean lasso = t % 32 >= 16;
        float b = bounce(t * 2);
        p.hop = b * 0.12f;
        p.body.set(0.12f + b * 0.08f, 0, 0);
        p.head.set(b * 0.12f, 0, 0);
        // Wide horse stance with the R, L, R, R / L, R, L, L kick pattern.
        boolean[] rightKicks = {true, false, true, true, false, true, false, false};
        boolean right = rightKicks[(int) (t % 8)];
        float kick = bounce(t);
        p.rightLeg.set(right ? -0.7f * kick : 0, 0, 0.28f);
        p.leftLeg.set(right ? 0 : -0.7f * kick, 0, -0.28f);
        float rein = sin(t * 2 * PI) * 0.2f;
        p.leftArm.set(-1.3f + rein, 0.55f, 0);
        if (lasso) {
            p.rightArm.set(-2.8f + sin(t * 2 * PI) * 0.3f, 0, 0.3f + (float) Math.cos(t * 2 * PI) * 0.35f);
        } else {
            p.rightArm.set(-1.45f + rein, -0.55f, 0);
        }
    }

    public static void takeTheL(Pose p, float t) {
        float s = snap(t);
        float b = bounce(t);
        p.hop = b * 0.18f;
        p.hips = s * 1.2f;
        p.rightArm.set(-2.35f, -0.75f, 0);           // the "L" held at the forehead
        p.leftArm.set(0.1f, 0, -0.35f - b * 0.3f);
        p.rightLeg.set(-0.15f * b, 0, s > 0 ? s * 0.8f : 0);
        p.leftLeg.set(-0.15f * b, 0, s < 0 ? s * 0.8f : 0);
        p.head.set(0, 0, s * 0.2f);
    }

    public static void floss(Pose p, float t) {
        float side = snap(t);                        // +1: arms to the right
        float depth = snap((t + 0.5f) * 0.5f);       // front/back changes at the far side
        float pitch = depth * 0.55f;
        p.rightArm.set(pitch, 0, side * 0.75f);
        p.leftArm.set(pitch, 0, side * 0.75f);
        p.hips = -side * 2.2f;
        p.head.set(0, 0, side * 0.08f);
    }

    public static void orangeJustice(Pose p, float t) {
        float b = bounce(t);
        float s = snap(t);
        float knees = bounce(t) * 0.25f;
        p.hop = b * 0.08f;
        p.hips = s;
        if (t % 16 < 8) {                            // cross in front, then fling wide
            float open = sin(t * PI);
            p.rightArm.set(-0.9f, open < 0 ? open * 0.7f : 0, open > 0 ? open * 1.5f : 0);
            p.leftArm.set(-0.9f, open < 0 ? -open * 0.7f : 0, open > 0 ? -open * 1.5f : 0);
        } else {                                     // alternating overhead pumps
            p.rightArm.set(s > 0 ? -2.8f : -0.6f, 0, 0.25f + b * 0.3f);
            p.leftArm.set(s < 0 ? -2.8f : -0.6f, 0, -0.25f - b * 0.3f);
        }
        p.rightLeg.set(0, 0, 0.1f + knees);
        p.leftLeg.set(0, 0, -0.1f - knees);
        p.body.set(0.1f, s * 0.2f, 0);
        p.head.set(b * 0.2f, -s * 0.2f, 0);
    }

    public static void shuffle(Pose p, float t) {
        float s = sin(t * PI);
        float b = bounce(t);
        p.hop = b * 0.15f;
        p.body.set(0.15f, s * 0.15f, 0);
        if (t % 16 < 8) {                            // running man
            p.rightLeg.set(s > 0 ? -1.2f * s : -0.5f * s, 0, 0);
            p.leftLeg.set(s < 0 ? 1.2f * s : 0.5f * s, 0, 0);
            p.rightArm.set(s * 1.1f - 0.4f, 0, 0.15f);
            p.leftArm.set(-s * 1.1f - 0.4f, 0, -0.15f);
        } else {                                     // T-step
            float v = snap(t * 2);
            p.hips = sin(t * PI / 2) * 2.5f;
            p.rightLeg.set(-0.2f * b, v * 0.6f, 0.3f * b);
            p.leftLeg.set(-0.2f * (1 - b), v * 0.6f, -0.3f * (1 - b));
            p.rightArm.set(-0.5f, 0, 1.1f + v * 0.3f);
            p.leftArm.set(-0.5f, 0, -1.1f + v * 0.3f);
        }
    }

    public static void funny(Pose p, float t) {
        float s = snap(t);
        float b = bounce(t);
        float phrase = t % 16;
        p.hop = b * 0.1f;
        p.hips = s * 1.5f;
        p.head.set(0, 0, s * 0.3f);
        if (phrase < 8) {                            // noodle arms
            float w = sin(t * PI * 2);
            p.rightArm.set(-2.6f, 0, 0.5f + w * 0.5f);
            p.leftArm.set(-2.6f, 0, -0.5f + w * 0.5f);
        } else if (phrase < 12) {                    // disco point
            p.rightArm.set(s > 0 ? -2.6f : -0.7f, 0, s > 0 ? 0.6f : -0.5f);
            p.leftArm.set(0, 0, -0.7f);
        } else {                                     // spin
            p.spin = (phrase - 12) / 4f * 360f;
            p.rightArm.set(0, 0, 1.6f);
            p.leftArm.set(0, 0, -1.6f);
        }
        p.rightLeg.set(0, 0, s > 0 ? 0.35f * b : 0);
        p.leftLeg.set(0, 0, s < 0 ? -0.35f * b : 0);
    }
}
