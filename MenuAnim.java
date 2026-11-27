package dev.kak1x.fx;

import net.minecraft.client.gui.DrawContext;

/**
 * Таймлайн превью в меню + лёгкие искры вокруг 3D-модели. Сама модель рисуется настоящим 3D
 * (клон со скином игрока, поза из Pose). Симуляция 60 Гц, скорость берётся из настроек,
 * пул частиц на примитивных массивах (без аллокаций в кадре).
 */
final class MenuAnim {
    static final int MAXP = 320, ALIVE = 54, LOOP = 330;

    private final float[] px = new float[MAXP], py = new float[MAXP], pvx = new float[MAXP], pvy = new float[MAXP],
            pg = new float[MAXP], pl = new float[MAXP], pm = new float[MAXP], ps = new float[MAXP];
    private final int[] pc = new int[MAXP];
    private int pn;

    private Effect fx = Effect.ANGEL;
    private int steps, ks, stage;
    private float acc, flash, T = -1f;
    private float stL, stR, stTop, stBottom, stCx, ground;
    private final float[] bx = new float[14], by = new float[14];
    private int bn;

    boolean done() { return steps >= LOOP; }
    /** Время эффекта в тиках; отрицательное до момента убийства (там идёт падение). */
    float time() { return T; }

    void reset(Effect e, float l, float t, float r, float b) {
        fx = e;
        stL = l; stTop = t; stR = r; stBottom = b;
        stCx = (l + r) / 2f;
        ground = b - 14;
        steps = 0; ks = 0; stage = 0; acc = 0; flash = 0; T = -ALIVE / 3f; pn = 0; bn = 0;
    }

    private void sp(float x, float y, float vx, float vy, float g, int life, float size, int col) {
        if (pn >= MAXP) return;
        int i = pn++;
        px[i] = x; py[i] = y; pvx[i] = vx; pvy[i] = vy; pg[i] = g;
        pl[i] = life; pm[i] = life; ps[i] = size; pc[i] = col;
    }

    private int q(int n) { return Math.max(1, Math.round(n * Config.I.qmul())); }

    private void burst(int n, float x, float y, float speed, int life, float size, int col, float g) {
        for (int i = 0, m = q(n); i < m; i++) {
            sp(x, y, Rng.r(speed), Rng.r(speed), g, life + (int) Rng.range(0, 14), size, col);
        }
    }

    void advance(float dtSec) {
        acc += dtSec * 60f * Math.max(0.1f, Config.I.speed);
        int guard = 0;
        while (acc >= 1f && guard++ < 8) {
            acc -= 1f;
            step();
        }
        T = (steps - ALIVE + acc) / 3f; // отрицательное до убийства
    }

    private void step() {
        steps++;
        if (steps >= ALIVE) {
            ks = steps - ALIVE;
            float t = ks / 3f;
            if (ks % 3 == 0) Snd.schedule(fx, ks / 3, 0, 0, 0, true);
            events(t);
        }
        for (int i = 0; i < pn; ) {
            pvy[i] += pg[i];
            px[i] += pvx[i];
            py[i] += pvy[i];
            if (--pl[i] <= 0) {
                int l = --pn;
                px[i] = px[l]; py[i] = py[l]; pvx[i] = pvx[l]; pvy[i] = pvy[l];
                pg[i] = pg[l]; pl[i] = pl[l]; pm[i] = pm[l]; ps[i] = ps[l]; pc[i] = pc[l];
            } else i++;
        }
        if (flash > 0) flash = Math.max(0, flash - 0.05f);
    }

    private void events(float t) {
        float midY = ground - 54f;
        int col = 0xFF000000 | fx.color;
        if (stage == 0) {
            stage = 1;
            burst(36, stCx, midY, 1.6f, 38, 2.5f, col, 0f);
            flash = 0.35f;
        }
        // фоновые искры цвета эффекта
        if (ks % 2 == 0 && t < 40f) {
            sp(stCx + Rng.r(34f), midY + Rng.r(60f), Rng.r(.15f), -Rng.range(.2f, .7f), 0, 34, 2, col);
        }
        switch (fx) {
            case THUNDER -> {
                if (t >= 6 && stage == 1) {
                    stage = 2;
                    flash = 0.9f;
                    makeBolt();
                    burst(60, stCx, midY, 3f, 30, 2, 0xBFD4FF, 0f);
                }
            }
            case ANGEL -> {
                if (t >= 30 && stage == 1) { stage = 2; burst(40, stCx, midY - 30, 2.4f, 40, 3, 0xFFF8DC, 0f); }
                if (t <= 34 && ks % 3 == 0) sp(stCx + Rng.r(46f), stTop + 10, Rng.r(.1f), .3f, 0, 70, 2, 0xFFFFFFFF);
            }
            case SOUL_REAPER -> {
                if (t >= 31 && stage == 1) { stage = 2; burst(70, stCx, midY - 40, 2.2f, 40, 3, 0xFFA855F7, 0f); flash = 0.5f; }
            }
            case GLACIAL -> {
                if (t >= 14 && stage == 1) { stage = 2; burst(80, stCx, midY, 2.8f, 50, 3, 0xFFBDEFFF, 0.05f); flash = 0.4f; }
            }
            case BLOOD -> {
                if (stage == 1) { stage = 2; burst(90, stCx, midY, 2.6f, 55, 3, 0xFFC81414, 0.1f); }
            }
            case SHATTER -> {
                if (stage == 1) { stage = 2; burst(110, stCx, midY, 3f, 55, 4, 0xFFE5E7EB, 0.08f); }
            }
            case NOVA -> {
                if (t <= 14 && ks % 2 == 0) {
                    float R = t * 5f;
                    for (int i = 0, m = q(20); i < m; i++) {
                        float an = i * 6.283f / m;
                        sp(stCx + (float) Math.cos(an) * R, midY + (float) Math.sin(an) * R, (float) Math.cos(an) * .8f, (float) Math.sin(an) * .8f, 0, 26, 3, 0xFF3DFFE0);
                    }
                }
            }
            case BLACKHOLE -> {
                if (t >= 20 && stage == 1) { stage = 2; burst(90, stCx, midY - 50, 2.6f, 45, 3, 0xFFE9D5FF, 0f); flash = 0.9f; }
            }
            case HELLFIRE -> {
                if (t <= 20) {
                    for (int i = 0, m = q(2); i < m; i++)
                        sp(stCx + Rng.r(22f), ground - Rng.f() * 30, Rng.r(.2f), -Rng.range(.5f, 1.2f), 0, 28, 3, Rng.pick(0xFFFF4500, 0xFFFF8C00, 0xFFFFD166));
                }
            }
            case GHOST -> {
                if (ks % 2 == 0) sp(stCx + Rng.r(18f), midY + Rng.r(50f), 0, -.4f, 0, 34, 2, Rng.pick(0xFFFFFFFF, 0xFFFF9AE6, 0xFFFFFFFF));
            }
        }
    }

    private void makeBolt() {
        bn = 14;
        float y0 = stTop, y1 = ground - 54f;
        for (int i = 0; i < bn; i++) {
            float f = i / (float) (bn - 1);
            bx[i] = stCx + Rng.r(10f);
            by[i] = y0 + (y1 - y0) * f;
        }
        bx[bn - 1] = stCx;
    }

    private static int argb(float a, int rgb) {
        int al = (int) (Math.max(0f, Math.min(1f, a)) * 255f);
        return (al << 24) | (rgb & 0xFFFFFF);
    }

    private void line(DrawContext c, float x0, float y0, float x1, float y1, int sz, int col) {
        float dx = x1 - x0, dy = y1 - y0;
        int n = (int) (Math.max(Math.abs(dx), Math.abs(dy)) / Math.max(1, sz * 0.8f)) + 1;
        for (int i = 0; i <= n; i++) {
            float f = i / (float) n;
            int x = Math.round(x0 + dx * f), y = Math.round(y0 + dy * f);
            c.fill(x, y, x + sz, y + sz, col);
        }
    }

    /** Искры/молния/вспышка поверх 3D-модели. */
    void render(DrawContext c) {
        for (int i = 0; i < pn; i++) {
            int x = Math.round(px[i]), y = Math.round(py[i]);
            if (x < stL || x > stR || y < stTop || y > stBottom) continue;
            int s = Math.max(1, Math.round(ps[i]));
            c.fill(x, y, x + s, y + s, argb(Math.min(1f, pl[i] / Math.max(1f, pm[i]) * 1.6f), pc[i]));
        }
        if (fx == Effect.THUNDER && T >= 6f && T <= 9.5f && bn > 1) {
            for (int i = 0; i < bn - 1; i++) line(c, bx[i], by[i], bx[i + 1], by[i + 1], 4, argb(0.6f, 0x9FB4FF));
            for (int i = 0; i < bn - 1; i++) line(c, bx[i], by[i], bx[i + 1], by[i + 1], 2, 0xFFFFFFFF);
        }
        if (flash > 0f) {
            c.fill(Math.round(stL), Math.round(stTop), Math.round(stR), Math.round(stBottom), argb(flash * 0.6f, 0xFFFFFF));
        }
    }
}
