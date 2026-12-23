package com.hyrulecreatures.client;

import com.hyrulecreatures.*;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.*;
import net.minecraft.client.model.ArmedModel;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/** One model for every species. Hunched stance + exaggerated keyframed attacks (rigid lean about the hip). */
public class CreatureModel extends EntityModel<HyruleBiped> implements ArmedModel {
    private final ModelPart root;
    private final Map<String, ModelPart> p = new HashMap<>();
    private final float hunch, hipY, splay, crouch;
    private final Map<String, Integer> minRank;

    public CreatureModel(ModelPart root, Spec spec) {
        this.root = root; this.hunch = spec.hunch; this.splay = spec.splay; this.crouch = spec.crouch; this.hipY = spec.hipY(); this.minRank = spec.minRanks();
        for (String n : spec.names()) {
            String par = spec.parentOf(n);
            p.put(n, (par == null ? root : p.get(par)).getChild(n));
        }
    }

    @Override public void translateToHand(HumanoidArm arm, PoseStack ps) {
        p.getOrDefault(arm == HumanoidArm.RIGHT ? "rightArm" : "leftArm", p.get("body")).translateAndRotate(ps);
    }
    public float tr = 1, tg = 1, tb = 1; // biome tint set by the renderer
    @Override public void renderToBuffer(PoseStack ps, VertexConsumer vc, int light, int overlay, float r, float g, float b, float a) {
        root.render(ps, vc, light, overlay, r * tr, g * tg, b * tb, a);
    }

    private void add(String n, float x, float y, float z) {
        ModelPart m = p.get(n);
        if (m != null) { m.xRot += x; m.yRot += y; m.zRot += z; }
    }

    /** Rotate torso+head+arms rigidly about the hip (forward lean th, twist psi) and sink them by dip px. */
    private void lean(float th, float psi, float dip) {
        float ct = Mth.cos(th), st = Mth.sin(th), cp = Mth.cos(psi), sp = Mth.sin(psi);
        for (String n : new String[]{"body", "head", "rightArm", "leftArm"}) {
            ModelPart m = p.get(n);
            if (m == null) continue;
            float y = m.y - hipY, z = m.z, x = m.x;
            float y1 = y * ct - z * st, z1 = y * st + z * ct;
            m.x = x * cp + z1 * sp; m.z = -x * sp + z1 * cp; m.y = y1 + hipY + dip;
            m.xRot += th; m.yRot += psi;
        }
    }

    // keyframe channels
    static final int RAX = 0, RAY = 1, RAZ = 2, LAX = 3, LAY = 4, LAZ = 5, BX = 6, BY = 7, HX = 8, HY = 9, RL = 10, LL = 11, DIP = 12, N = 13;
    private static final Map<AttackKind, float[][]> KF = new EnumMap<>(AttackKind.class);
    private static float[] f(float... v) { return v; }
    private static float[] neg(float[] v) { float[] o = v.clone(); for (int i = 0; i < o.length; i++) o[i] = -o[i]; return o; }
    private static float[][] mk(int n, Object... kv) {
        float[][] a = new float[N][n];
        for (int i = 0; i < kv.length; i += 2) a[(Integer) kv[i]] = (float[]) kv[i + 1];
        return a;
    }
    private static final float[][] CAST = mk(4, RAX, f(0, -2.8f, -2.4f, 0), RAZ, f(0, 0, 0, 0), LAX, f(0, -2.8f, -2.4f, 0), LAZ, f(0, .3f, .3f, 0), BX, f(0, -.5f, .35f, 0), HX, f(0, -.3f, .2f, 0), DIP, f(0, -1, 1, 0));
    private static final float[][] BOW = mk(4, RAX, f(0, -1.5f, -1.55f, 0), RAY, f(0, -.15f, -.15f, 0), LAX, f(0, -1.5f, -1.5f, 0), LAY, f(0, .25f, .2f, 0),
            BX, f(0, -.05f, .1f, 0), BY, f(0, .3f, .25f, 0), HY, f(0, .1f, .1f, 0), RL, f(0, .1f, .1f, 0), LL, f(0, -.1f, -.1f, 0));
    private static final float[][] THROW = mk(4, RAX, f(0, -2.9f, -.4f, 0), RAZ, f(0, -.3f, .2f, 0), LAX, f(0, -.8f, -.2f, 0), BX, f(0, -.5f, .6f, 0),
            BY, f(0, .6f, -.8f, 0), RL, f(0, .5f, -.5f, 0), LL, f(0, -.5f, .5f, 0), DIP, f(0, 1, 3, 0));
    static {
        KF.put(AttackKind.SMASH, mk(4, RAX, f(0, -3.4f, .6f, 0), RAZ, f(0, -.3f, 0, 0), LAX, f(0, -3.4f, .6f, 0), LAZ, f(0, .3f, 0, 0),
                BX, f(0, -.8f, .95f, 0), HX, f(0, -.4f, .5f, 0), RL, f(0, .7f, -.7f, 0), LL, f(0, -.7f, .7f, 0), DIP, f(0, -1, 3.5f, 0)));
        KF.put(AttackKind.CHOP, mk(4, RAX, f(0, -2.9f, .3f, 0), RAZ, f(0, -.25f, .1f, 0), LAX, f(0, .6f, -.5f, 0), LAZ, f(0, -.5f, -.3f, 0),
                BX, f(0, -.5f, .7f, 0), BY, f(0, .3f, -.3f, 0), HX, f(0, -.3f, .4f, 0), RL, f(0, .5f, -.5f, 0), LL, f(0, -.5f, .5f, 0), DIP, f(0, -.5f, 2.5f, 0)));
        KF.put(AttackKind.SLASH, mk(4, RAX, f(0, -1.5f, -1.2f, 0), RAY, f(0, 1.9f, -1.7f, 0), RAZ, f(0, .3f, -.2f, 0), LAX, f(0, -.5f, -.3f, 0), LAY, f(0, .9f, -.6f, 0),
                LAZ, f(0, .6f, .6f, 0), BX, f(0, .25f, .5f, 0), BY, f(0, 1.1f, -1.3f, 0), HY, f(0, .5f, -.5f, 0), RL, f(0, .5f, -.5f, 0), LL, f(0, -.5f, .5f, 0), DIP, f(0, 1, 2, 0)));
        KF.put(AttackKind.THRUST, mk(4, RAX, f(0, -.8f, -1.55f, 0), RAY, f(0, -.7f, .2f, 0), LAX, f(0, -1, -1.5f, 0), LAY, f(0, .7f, .3f, 0),
                BX, f(0, -.3f, .65f, 0), BY, f(0, .8f, -.7f, 0), HX, f(0, 0, .2f, 0), RL, f(0, .9f, -1f, 0), LL, f(0, -.9f, 1f, 0), DIP, f(0, 1.5f, 2.5f, 0)));
        KF.put(AttackKind.SPIN, mk(4, RAX, f(0, -.4f, -.4f, 0), RAZ, f(0, 1.45f, 1.45f, 0), LAX, f(0, -.4f, -.4f, 0), LAZ, f(0, -1.45f, -1.45f, 0),
                BX, f(0, -.5f, .2f, 0), RL, f(0, .5f, .5f, 0), LL, f(0, -.5f, -.5f, 0), DIP, f(0, 2, 2, 0)));
        KF.put(AttackKind.BEAM, mk(4, BX, f(0, -.25f, .4f, 0), HX, f(0, -.2f, .3f, 0), DIP, f(0, -1.5f, 2, 0)));
        KF.put(AttackKind.BITE, mk(4, BX, f(0, -.7f, .9f, 0), HX, f(0, -.3f, .5f, 0)));
        KF.put(AttackKind.LEAP, mk(4, RAX, f(0, -2.8f, .4f, 0), RAZ, f(0, -.3f, 0, 0), LAX, f(0, -1f, -.3f, 0), BX, f(0, .55f, .3f, 0), HX, f(0, .3f, .2f, 0),
                RL, f(0, 1f, -.6f, 0), LL, f(0, 1f, .8f, 0), DIP, f(0, 4.5f, -2, 0)));
        KF.put(AttackKind.MULTI, mk(8, RAX, f(0, -.6f, -1.55f, -.6f, -1.55f, -.6f, -1.55f, 0), LAX, f(0, -.8f, -1.45f, -.8f, -1.45f, -.8f, -1.45f, 0),
                LAY, f(0, .7f, .3f, .7f, .3f, .7f, .3f, 0), BX, f(0, .5f, .9f, .5f, .9f, .5f, .9f, 0), BY, f(0, .6f, -.4f, .6f, -.4f, .6f, -.4f, 0),
                HX, f(0, .3f, .4f, .3f, .4f, .3f, .4f, 0), RL, f(0, .9f, -.9f, .9f, -.9f, .9f, -.9f, 0), LL, f(0, -.9f, .9f, -.9f, .9f, -.9f, .9f, 0),
                DIP, f(0, 3, 3, 3, 3, 3, 3, 0)));
        KF.put(AttackKind.CHARGE, mk(4, RAX, f(0, .8f, 1f, 0), RAZ, f(0, .5f, .6f, 0), LAX, f(0, .8f, 1f, 0), LAZ, f(0, -.5f, -.6f, 0),
                BX, f(0, .9f, 1f, 0), HX, f(0, .5f, .4f, 0), DIP, f(0, 3, 2, 0)));
        KF.put(AttackKind.STOMP, mk(4, RAX, f(0, -1.5f, .3f, 0), RAZ, f(0, .9f, 0, 0), LAX, f(0, -1.5f, .3f, 0), LAZ, f(0, -.9f, 0, 0),
                BX, f(0, -.5f, .7f, 0), HX, f(0, -.3f, .4f, 0), RL, f(0, -1.6f, .3f, 0), DIP, f(0, -2, 4, 0)));
        KF.put(AttackKind.BASH, mk(4, RAX, f(0, -.9f, -.5f, 0), LAX, f(0, -.6f, -1.6f, 0), LAY, f(0, -.5f, .2f, 0), LAZ, f(0, -.2f, -.4f, 0),
                BX, f(0, -.1f, .4f, 0), BY, f(0, .5f, -.5f, 0), RL, f(0, .4f, -.5f, 0), LL, f(0, -.4f, .5f, 0), DIP, f(0, 1, 2, 0)));
    }

    static float key(float t, int[] T, float[] V) {
        if (t <= T[0]) return V[0];
        for (int i = 0; i < T.length - 1; i++) if (t < T[i + 1]) {
            float u = (t - T[i]) / (T[i + 1] - T[i]);
            u = i == 0 ? 1 - (1 - u) * (1 - u) : i == 1 ? u * u * u : u * u * (3 - 2 * u);
            return V[i] + (V[i + 1] - V[i]) * u;
        }
        return V[V.length - 1];
    }

    @Override public void setupAnim(HyruleBiped e, float limb, float amt, float age, float hyaw, float hpitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        float pt = age - e.tickCount, rad = Mth.DEG_TO_RAD;
        ModelPart head = p.get("head"), body = p.get("body");
        for (var en : minRank.entrySet()) p.get(en.getKey()).visible = e.rank() >= en.getValue(); // rank equipment
        boolean flier = e.species.flies;
        if (p.get("ribs") != null && (e.species == Species.STALFOS || e.species == Species.STALMASTER)) p.get("ribs").visible = e.getHealth() > e.getMaxHealth() * 0.5f; // ribs crumble with damage
        if (head != null) head.visible = !(e.species.isStal() && e.headless());
        if (e.species == Species.MUCKTOROK) p.get("shedBody").visible = !e.shed();
        if (e.species == Species.STALLORD) for (String n : new String[]{"body", "rightArm", "leftArm"}) p.get(n).visible = !e.shed();
        if (e.species == Species.STORM_ORRERY) for (String n : new String[]{"ringA", "ringB", "ringC"}) { p.get(n).visible = !e.shed(); p.get(n).yRot += age * (n.equals("ringB") ? -.05f : .035f); }
        if (e.species == Species.PAPER_REGENT) { // courtier <-> crane
            for (String n : new String[]{"shedRobe", "rightArm", "leftArm"}) p.get(n).visible = !e.shed();
            for (String n : new String[]{"craneWL", "craneWR", "craneTail"}) p.get(n).visible = e.shed();
            add("craneWL", 0, 0, Mth.sin(age * .25f) * .45f); add("craneWR", 0, 0, -Mth.sin(age * .25f) * .45f);
        }
        if (e.species == Species.BELL_WARDEN) add("clapper", Mth.sin(age * .12f) * .35f, 0, 0);
        if (e.species == Species.EVERMEAN && e.isClinging()) { for (String n : new String[]{"head", "rightArm", "leftArm"}) p.get(n).visible = false; return; } // just a tree
        if (e.species == Species.EVERMEAN) for (String n : new String[]{"head", "rightArm", "leftArm"}) p.get(n).visible = true;
        float lean = hunch, twist = 0, dip = 0;

        if (head != null) { head.xRot += hpitch * rad - hunch * .75f; head.yRot += hyaw * rad; }
        if (!flier) {
            float c = limb * .6662f;
            add("rightLeg", Mth.cos(c) * 1.4f * amt, 0, .1f * hunch); add("leftLeg", Mth.cos(c + Mth.PI) * 1.4f * amt, 0, -.1f * hunch);
            boolean armed = !e.getMainHandItem().isEmpty();
            add("rightArm", (armed ? -.9f : -.15f) + Mth.cos(c + Mth.PI) * .8f * amt + Mth.sin(age * .09f) * .05f, 0, .1f);
            add("leftArm", (armed ? -.4f : -.15f) + Mth.cos(c) * 1.0f * amt - Mth.sin(age * .09f) * .05f, 0, -.1f);
            dip += Math.abs(Mth.sin(c)) * 1.2f * amt + Mth.sin(age * .1f) * .3f; // plodding bob
            add("rightArm", 0, 0, splay); add("leftArm", 0, 0, -splay); dip += crouch;
            float g = Mth.cos(c) * amt, g2 = Mth.cos(c + Mth.PI) * amt;
            add("frontLeftLeg", g, 0, 0); add("backRightLeg", g, 0, 0); add("frontRightLeg", g2, 0, 0); add("backLeftLeg", g2, 0, 0);
            add("frontLeftLegLow", Math.max(0, -g) * 1.2f, 0, 0); add("backRightLegLow", Math.max(0, g) * 1.2f, 0, 0); add("frontRightLegLow", Math.max(0, -g2) * 1.2f, 0, 0); add("backLeftLegLow", Math.max(0, g2) * 1.2f, 0, 0);
            if (e.species == Species.CHUCHU) body.y -= Math.abs(Mth.sin(limb * .4f)) * 3 * amt;
        }
        add("tail1", 0, Mth.sin(age * .1f) * .15f + Mth.sin(limb * .6f) * .35f * amt, 0);
        add("tail2", 0, Mth.sin(age * .1f - .6f) * .2f + Mth.sin(limb * .6f - .8f) * .35f * amt, 0);
        add("tail3", 0, Mth.sin(age * .1f - 1.2f) * .25f + Mth.sin(limb * .6f - 1.6f) * .4f * amt, 0);
        add("earL", 0, 0, Mth.sin(age * .13f) * .08f + amt * .15f);
        add("earR", 0, 0, -Mth.sin(age * .13f + 1) * .08f - amt * .15f);
        add("jaw", Mth.sin(age * .07f) * .03f + 0.02f, 0, 0);
        for (String jn : new String[]{"cape", "mane", "scarf", "hair", "plume", "knot", "hair2"}) // cloth / hair trail behind movement
            add(jn, amt * .5f + Mth.sin(age * .11f + jn.length()) * .05f, Mth.sin(age * .07f) * .04f, 0);
        if (head != null && amt < .05f && e.atkKind() == null && e.downLeft() == 0) { // idle life: slow look-around, breathing
            head.yRot += Mth.sin(age * .031f) * .35f; head.xRot += Mth.sin(age * .047f + 1f) * .05f;
            if (body != null) body.yScale = 1f + Mth.sin(age * .09f) * .012f;
        }

        if (!flier) { // resting elbows, walking knees
            float cc = limb * .6662f;
            add("rightArmLow", -.3f - Math.abs(Mth.cos(cc)) * amt * .5f, 0, 0); add("leftArmLow", -.3f - Math.abs(Mth.cos(cc + Mth.PI)) * amt * .5f, 0, 0);
            add("rightLegLow", Math.max(0, -Mth.cos(cc)) * amt * 1.1f + crouch * .12f, 0, 0); add("leftLegLow", Math.max(0, -Mth.cos(cc + Mth.PI)) * amt * 1.1f + crouch * .12f, 0, 0);
        }
        AttackKind k = e.atkKind();
        if (e.species == Species.CHUCHU) { // squash & stretch instead of limbs
            float sq = 1 + Mth.sin(age * .15f) * .05f, sy = sq, sxz = 2 - sq;
            if (k != null) {
                float t = e.atkTick() + pt; int[] T = {0, k.windup, k.hit, k.total};
                sy = key(t, T, new float[]{1, .6f, 1.35f, 1}); sxz = key(t, T, new float[]{1, 1.3f, .8f, 1});
            }
            if (e.downLeft() > 0) { sy = .55f; sxz = 1.3f; }
            body.xScale = sxz; body.zScale = sxz; body.yScale = sy;
            return;
        }

        float flap = 1f;
        if (e.isGuard() && k == null && e.downLeft() == 0) { // shield up
            add("leftArm", -1.2f, .55f, -.35f); lean += .1f; dip += 1f;
        }
        if (k != null) {
            float t = e.atkTick() + pt, raw = t;
            boolean melee = k.hits.length == 1 && k != AttackKind.SHOOT && k != AttackKind.BEAM && k != AttackKind.AREA && k != AttackKind.CHARGE && k != AttackKind.LEAP && k != AttackKind.BITE;
            boolean stopOk = melee || k == AttackKind.BITE || k == AttackKind.LEAP;
            if (stopOk && t > k.hit) { // hit-stop: freeze on impact for 2 ticks, then run the recovery a touch faster so it still ends on time
                float d = t - k.hit, span = k.total - k.hit;
                t = d < 2 ? k.hit : k.hit + (d - 2) * span / Math.max(1, span - 2);
            }
            int[] T = k.keys();
            Item held = e.getMainHandItem().getItem();
            float[][] c = k == AttackKind.AREA ? CAST : k != AttackKind.SHOOT ? KF.get(k) : held instanceof HyruleBowItem ? BOW : held != Items.AIR ? THROW : CAST;
            float dir = k == AttackKind.SLASH && e.combo() % 2 == 1 ? -1 : 1;
            add("rightArm", key(t, T, c[RAX]), key(t, T, c[RAY]) * dir, key(t, T, c[RAZ]));
            add("leftArm", key(t, T, c[LAX]), key(t, T, c[LAY]) * dir, key(t, T, c[LAZ]));
            lean += key(t, T, c[BX]) * .5f; twist += key(t, T, c[BY]) * dir * .6f; dip += key(t, T, c[DIP]) * .5f;
            if (head != null) { head.xRot += key(t, T, c[HX]); head.yRot += key(t, T, c[HY]) * dir; }
            add("rightLeg", key(t, T, c[RL]), 0, 0); add("leftLeg", key(t, T, c[LL]), 0, 0);
            if (melee) { // planted stance, then the front leg drives forward through the hit; damped follow-through on arms and a jolt through the body
                float load = Mth.clamp(raw / Math.max(1, k.windup), 0, 1), drive = raw < k.hit ? 0 : Math.max(0, 1 - (raw - k.hit) / 8f);
                add("rightLeg", .35f * load * (1 - drive) - .5f * drive, 0, 0); add("leftLeg", -.3f * load * (1 - drive) + .35f * drive, 0, 0);
                if (raw > k.hit) {
                    float dd = raw - k.hit, damp = (float) Math.exp(-dd * .28), osc = Mth.sin(dd * 1.2f) * damp;
                    add("rightArm", .35f * osc, 0, .1f * osc); add("leftArm", .25f * osc, 0, -.08f * osc);
                    lean += .14f * damp; if (head != null) head.xRot += .12f * osc;
                }
            }
            if (k != AttackKind.SHOOT && k != AttackKind.BEAM && k != AttackKind.AREA && k != AttackKind.BITE) { // forearms fold back during the wind-up, snap straight on the hit
                float[] fv = new float[T.length], fv2 = new float[T.length];
                for (int q = 1; q < T.length - 1; q++) { fv[q] = q == 1 ? -1.2f : -.1f; fv2[q] = fv[q] * .75f; }
                add("rightArmLow", key(t, T, fv), 0, 0); add("leftArmLow", key(t, T, fv2), 0, 0);
            }
            if (k == AttackKind.CHARGE && t > k.windup) { // gallop
                if (p.get("rightLeg") != null) { p.get("rightLeg").xRot = Mth.sin(t * .9f) * 1.2f; p.get("leftLeg").xRot = -Mth.sin(t * .9f) * 1.2f; }
                add("frontLeftLeg", Mth.sin(t * .9f) * 1.0f, 0, 0); add("backRightLeg", Mth.sin(t * .9f) * 1.0f, 0, 0);
                add("frontRightLeg", -Mth.sin(t * .9f) * 1.0f, 0, 0); add("backLeftLeg", -Mth.sin(t * .9f) * 1.0f, 0, 0);
            }
            if (k == AttackKind.STOMP && e.species == Species.LYNEL) { // rear up on hind legs, forelegs pawing
                float up = key(t, T, new float[]{0, 1, .2f, 0});
                lean -= up * .9f; add("frontLeftLeg", -up * 2.4f, 0, 0); add("frontRightLeg", -up * 2.4f, 0, 0); add("frontLeftLegLow", -up * 1.0f, 0, 0); add("frontRightLegLow", -up * 1.0f, 0, 0);
            }
            if (k == AttackKind.STOMP && (e.species == Species.HINOX || e.species == Species.STALHINOX || e.species == Species.TALUS || e.species == Species.FROX)) { // both fists overhead, then slam
                float up = key(t, T, new float[]{0, 1, 0, 0});
                add("rightArm", -up * 1.4f, 0, 0); add("leftArm", -up * 1.4f, 0, 0); dip += up * 1.5f;
            }
            if (k == AttackKind.LEAP && (e.species == Species.GIBDO || e.species == Species.REDEAD)) { // arms reaching out to grab
                float g = key(t, T, new float[]{0, .8f, 1, 0});
                add("rightArm", -g * 1.5f, 0, 0); add("leftArm", -g * 1.5f, 0, 0);
            }
            if (k == AttackKind.BITE) { flap = 1.6f; add("jaw", key(t, T, new float[]{0, .7f, 0, 0}), 0, 0); }
            if (k == AttackKind.SLASH || k == AttackKind.SMASH || k == AttackKind.CHOP || k == AttackKind.CHARGE)
                add("jaw", key(t, T, new float[]{0, .6f, .1f, 0}), 0, 0);
            if (k == AttackKind.SHOOT) add("snout", key(t, T, new float[]{0, -.5f, .25f, 0}), 0, 0);
        }

        if (e.species == Species.GLOOM_HANDS) for (int i = 0; i < 5; i++) { // grasping arms: weave, then all whip down on the target
            float w = age * .11f + i * 1.7f, hit = k == null ? 0 : key(e.atkTick() + pt, new int[]{0, k.windup, k.hit, k.total}, new float[]{0, -.45f, 1.05f, 0});
            add("arm" + i, Mth.sin(w) * .16f + hit * .7f, Mth.sin(w * .7f) * .25f, Mth.cos(w) * .16f);
            add("fore" + i, Mth.sin(w + 1) * .22f + hit * .5f, 0, Mth.cos(w + 1) * .12f);
            float open = .25f + Mth.sin(w * 1.3f) * .2f - Math.max(0, hit) * .6f;
            add("fa" + i, -open, 0, 0); add("fb" + i, -open, 0, 0); add("fc" + i, -open, 0, 0);
        }
        if (p.containsKey("leg0")) { // 8 spider legs: gait + hide destroyed ones
            for (int i = 0; i < 8; i++) {
                ModelPart leg = p.get("leg" + i);
                if (leg == null) continue;
                boolean gone = (e.aux() >> i & 1) != 0;
                leg.visible = !gone; p.get("leg" + i + "b").visible = !gone;
                int nl = p.containsKey("leg4") ? 8 : 4; float a = i * 2 * Mth.PI / nl + (nl == 8 ? Mth.PI / 8 : Mth.PI / 4), dx = Mth.cos(a), dz = Mth.sin(a);
                float lift = Mth.cos(limb * .6662f + (i % 2) * Mth.PI) * amt * .6f + (k == AttackKind.BEAM ? -.15f : 0);
                add("leg" + i, lift * dz, 0, -lift * dx);
            }
            if (k == AttackKind.BEAM) add("crest", 0, (e.atkTick() + pt) * .5f, 0);
        }
        if (flier) {
            float fl = Mth.sin(age * .9f * flap) * .9f;
            add("wingL", 0, 0, -fl); add("wingR", 0, 0, fl);
            dip += Mth.sin(age * .3f) * .8f;
            add("rightArm", -.2f + Mth.sin(age * .1f) * .06f, 0, .15f); add("leftArm", -.2f - Mth.sin(age * .1f) * .06f, 0, -.15f);
            add("footL", .5f, 0, 0); add("footR", .5f, 0, 0);
        }

        // knocked down: limbs flail, then recover
        int dl = e.downLeft();
        if (dl > 0) {
            float s = Math.min(1f, (dl - pt) / 12f), tw = Mth.sin(age * .4f) * .12f;
            add("rightArm", -.2f * s, 0, (.9f + tw) * s); add("leftArm", -.2f * s, 0, (-.9f - tw) * s);
            add("rightLeg", .1f * s, 0, .25f * s); add("leftLeg", .1f * s, 0, -.25f * s);
            if (head != null) head.xRot -= .3f * s;
            add("wingL", 0, 0, 1.2f * s); add("wingR", 0, 0, -1.2f * s);
            lean = 0; dip = 0; twist = 0;
        }
        if (e.species == Species.GLOOM_HANDS) { lean = 0; dip = 0; twist = 0; } // the puddle stays flat, only the arms strike
        if (e.species == Species.EVERMEAN || e.species == Species.STALLORD || e.species == Species.DARK_BEAST_GANON || e.species == Species.MUCKTOROK) lean *= .35f;
        if (e.species == Species.FROX) lean *= .3f; // squat frog: rocks, never topples
        lean(Mth.clamp(lean, -.6f, 1.05f), twist, Math.min(dip, 3f));
    }
}
