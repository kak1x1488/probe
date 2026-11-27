package dev.kak1x.fx;

/** Хореография 3D-клона: одна и та же и в мире, и в меню. t — время в тиках (дробное = плавно). */
final class Pose {
    boolean visible = true, glow, hurt, wings;
    float lift, scale = 1f, spin, pitch;
    float death; // 0..1: анимация смерти (падение)

    /** Эффекты, где «душа» встаёт из тела: тело остаётся лежать, а второй клон-дух взлетает. */
    static boolean spirit(Effect e) {
        return e == Effect.ANGEL || e == Effect.SOUL_REAPER || e == Effect.GHOST
                || e == Effect.NOVA || e == Effect.BLACKHOLE;
    }

    private static float sm(float x) {
        x = Math.max(0f, Math.min(1f, x));
        return x * x * (3f - 2f * x);
    }

    void reset() {
        visible = true; glow = false; hurt = false; wings = false;
        lift = 0; scale = 1f; spin = 0; pitch = 0; death = 0;
    }

    static void eval(Effect e, float t, Pose o) {
        o.reset();
        if (t < 0) return;
        switch (e) {
            case SOUL_REAPER -> {
                o.visible = t < 31;
                o.lift = 1.6f * sm(t / 30f);
                o.scale = 1f - sm((t - 8f) / 22f) * 0.98f;
                o.glow = t > 6;
                o.spin = t * 9f;
            }
            case ANGEL -> {
                o.visible = t < 44;
                o.wings = t >= 3;
                o.glow = t >= 3;
                float up = sm((t - 8f) / 36f);
                o.lift = 11f * up * up;
                o.scale = 1f - 0.5f * sm((t - 30f) / 14f);
                o.pitch = o.wings ? -65f * sm((t - 3f) / 10f) : 0f;
                o.spin = t * 2.5f;
            }
            case THUNDER -> {
                o.visible = t < 9;
                o.hurt = t >= 6;
                o.glow = t >= 6;
            }
            case HELLFIRE -> {
                o.visible = t < 22;
                o.glow = t > 3;
                o.scale = 1f - sm((t - 12f) / 10f) * 0.95f;
                o.lift = 0.3f * sm(t / 22f);
            }
            case GLACIAL -> {
                o.visible = t < 14;
                o.glow = t > 1;
                o.scale = 1f + 0.08f * sm((t - 8f) / 6f);
            }
            case BLOOD -> {
                o.visible = t < 4;
                o.hurt = true;
                o.scale = 1f - sm(t / 4f) * 0.5f;
            }
            case NOVA -> {
                o.visible = t < 14;
                o.glow = true;
                o.lift = 1.2f * sm(t / 12f);
                o.scale = t < 8 ? 1f + 0.3f * sm(t / 8f) : 1.3f * (1f - sm((t - 8f) / 6f));
                o.spin = t * 24f;
            }
            case GHOST -> {
                o.visible = t < 34;
                o.glow = true;
                o.lift = 2.4f * sm(t / 34f);
                o.scale = 1f - 0.55f * sm((t - 10f) / 24f);
                o.spin = t * 6f;
            }
            case BLACKHOLE -> {
                o.visible = t < 20;
                float k = sm(t / 20f);
                o.lift = 2.2f * k;
                o.scale = 1f - k * 0.97f;
                o.spin = t * 30f;
            }
            case SHATTER -> o.visible = t < 1;
        }
        if (o.scale < 0.02f) o.scale = 0.02f;
    }
}
