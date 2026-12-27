package za.co.neroland.neroruins.client;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/**
 * The Warden Sentinel: a hulking Precursor guardian, about 1.8 blocks wide and 3.4 tall. A broad cuirass open round a
 * glowing core, a masked head under a crown, a hammer arm behind a shield, a three-barrel arc cannon, two plates
 * floating over the shoulders and a double halo turning behind its back.
 *
 * <p>The cube list between the {@code gen} markers is written by {@code tools/gen_sealed_site_art.py}, which paints
 * the texture from the same table; edit the script, never that block. The animation below is hand-written.
 *
 * <p>Attacks (the entity's {@code attack()} with {@code attackTicks()}): 0 none, 1 sweep, 2 volley, 3 slam (the
 * hammer rises for {@link #SLAM_RAISE_TICKS} ticks, then drops), 4 summon, 5 strike. The phase (1 to 3) turns the
 * halo faster and quickens the core.
 */
//? if >=1.21.2 {
public class WardenModel extends EntityModel<WardenRenderState> {
//?} else {
/*public class WardenModel extends net.minecraft.client.model.HierarchicalModel<za.co.neroland.neroruins.guardian.WardenSentinel> {
*///?}
    public static final int ATTACK_SWEEP = 1;
    public static final int ATTACK_VOLLEY = 2;
    public static final int ATTACK_SLAM = 3;
    public static final int ATTACK_SUMMON = 4;
    public static final int ATTACK_STRIKE = 5;
    /** How long the hammer rises before a slam lands. */
    public static final float SLAM_RAISE_TICKS = 25.0F;

    private static final float QUARTER = 0.7854F;
    private static final float CANNON_REST = -1.25F;

    private final ModelPart torso;
    private final ModelPart core;
    private final ModelPart head;
    private final ModelPart armRight;
    private final ModelPart forearmRight;
    private final ModelPart armLeft;
    private final ModelPart cannon;
    private final ModelPart barrels;
    private final ModelPart plateRight;
    private final ModelPart plateLeft;
    private final ModelPart halo;
    private final ModelPart haloInner;
    private final ModelPart legRight;
    private final ModelPart legLeft;
    //? if <1.21.2 {
    /*private final ModelPart rootPart;
    *///?}

    public WardenModel(ModelPart root) {
        //? if >=1.21.2 {
        super(root);
        //?} else {
        /*this.rootPart = root;
        *///?}
        this.torso = root.getChild("torso");
        this.core = torso.getChild("core");
        this.head = torso.getChild("head");
        this.armRight = torso.getChild("arm_right");
        this.forearmRight = armRight.getChild("forearm_right");
        this.armLeft = torso.getChild("arm_left");
        this.cannon = armLeft.getChild("cannon");
        this.barrels = cannon.getChild("barrels");
        this.plateRight = torso.getChild("plate_right");
        this.plateLeft = torso.getChild("plate_left");
        this.halo = torso.getChild("halo");
        this.haloInner = halo.getChild("halo_inner");
        this.legRight = root.getChild("leg_right");
        this.legLeft = root.getChild("leg_left");
    }

    //? if <1.21.2 {
    /*@Override
    public ModelPart root() { return this.rootPart; }
    *///?}

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        // gen:begin (tools/gen_sealed_site_art.py)
        root.addOrReplaceChild("hips", CubeListBuilder.create()
                .texOffs(0, 56).addBox(-6F, -4F, -3.5F, 12F, 5F, 7F)
                .texOffs(96, 79).addBox(-2.5F, -3F, -4.5F, 5F, 6F, 1F)
                .texOffs(96, 56).addBox(-7.5F, -3F, -3F, 2F, 6F, 6F)
                .texOffs(96, 56).addBox(5.5F, -3F, -3F, 2F, 6F, 6F),
                PartPose.offset(0F, 7F, 0F));
        PartDefinition torso = root.addOrReplaceChild("torso", CubeListBuilder.create()
                .texOffs(0, 68).addBox(-4F, -5F, -3F, 8F, 5F, 6F)
                .texOffs(26, 0).addBox(-9F, -18F, -5F, 18F, 13F, 10F)
                .texOffs(24, 79).addBox(-8F, -17F, -6F, 5F, 9F, 1F)
                .texOffs(12, 79).addBox(3F, -17F, -6F, 5F, 9F, 1F)
                .texOffs(52, 68).addBox(-6F, -20F, -4F, 12F, 2F, 8F)
                .texOffs(76, 56).addBox(-4F, -16F, 5F, 8F, 10F, 2F),
                PartPose.offset(0F, 3F, 0F));
        torso.addOrReplaceChild("core", CubeListBuilder.create()
                .texOffs(14, 89).addBox(-2F, -2F, -1F, 4F, 4F, 2F),
                PartPose.offsetAndRotation(0F, -11.5F, -5.5F, 0F, 0F, 0.7854F));
        torso.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(0, 26).addBox(-4F, -9F, -4F, 8F, 9F, 8F)
                .texOffs(44, 79).addBox(-3F, -8F, -5F, 6F, 8F, 1F)
                .texOffs(64, 43).addBox(-5F, -10F, -5F, 10F, 2F, 10F)
                .texOffs(42, 89).addBox(-1F, -14F, -5F, 2F, 4F, 1F)
                .texOffs(60, 89).addBox(-4F, -13F, -5F, 1F, 3F, 1F)
                .texOffs(60, 89).addBox(3F, -13F, -5F, 1F, 3F, 1F)
                .texOffs(48, 89).addBox(-5F, -13F, -1F, 1F, 3F, 2F)
                .texOffs(48, 89).addBox(4F, -13F, -1F, 1F, 3F, 2F)
                .texOffs(54, 89).addBox(-1F, -13F, 4F, 2F, 3F, 1F)
                .texOffs(0, 79).addBox(-5F, -5F, -3F, 1F, 5F, 5F)
                .texOffs(0, 79).addBox(4F, -5F, -3F, 1F, 5F, 5F),
                PartPose.offset(0F, -20F, 0F));
        PartDefinition armRight = torso.addOrReplaceChild("arm_right", CubeListBuilder.create()
                .texOffs(60, 26).addBox(-5F, -4F, -4F, 6F, 6F, 8F)
                .texOffs(44, 43).addBox(-4F, 2F, -2.5F, 5F, 8F, 5F),
                PartPose.offset(-11F, -13F, 0F));
        armRight.addOrReplaceChild("forearm_right", CubeListBuilder.create()
                .texOffs(88, 26).addBox(-3F, 0F, -3F, 6F, 8F, 6F)
                .texOffs(88, 0).addBox(-4F, 8F, -5F, 8F, 7F, 10F)
                .texOffs(0, 89).addBox(-3F, 9F, -6F, 6F, 5F, 1F)
                .texOffs(0, 89).addBox(-3F, 9F, 5F, 6F, 5F, 1F)
                .texOffs(0, 0).addBox(-4F, -3F, -6F, 1F, 14F, 12F)
                .texOffs(86, 79).addBox(-5F, 2F, -2F, 1F, 4F, 4F),
                PartPose.offset(-1.5F, 10F, 0F));
        PartDefinition armLeft = torso.addOrReplaceChild("arm_left", CubeListBuilder.create()
                .texOffs(60, 26).addBox(-1F, -4F, -4F, 6F, 6F, 8F)
                .texOffs(44, 43).addBox(-1F, 2F, -2.5F, 5F, 8F, 5F),
                PartPose.offset(11F, -13F, 0F));
        PartDefinition cannon = armLeft.addOrReplaceChild("cannon", CubeListBuilder.create()
                .texOffs(32, 26).addBox(-3.5F, -1F, -3.5F, 7F, 7F, 7F)
                .texOffs(108, 79).addBox(-2F, -3F, -2F, 4F, 2F, 4F),
                PartPose.offsetAndRotation(1.5F, 10F, 0F, -1.25F, 0F, 0F));
        cannon.addOrReplaceChild("barrels", CubeListBuilder.create()
                .texOffs(36, 79).addBox(-3F, 0F, -3F, 2F, 8F, 2F)
                .texOffs(36, 79).addBox(1F, 0F, -3F, 2F, 8F, 2F)
                .texOffs(36, 79).addBox(-1F, 0F, 1F, 2F, 8F, 2F)
                .texOffs(58, 79).addBox(-3.5F, 5F, -3.5F, 7F, 1F, 7F),
                PartPose.offset(0F, 6F, 0F));
        torso.addOrReplaceChild("plate_right", CubeListBuilder.create()
                .texOffs(38, 56).addBox(-5F, -1F, -5F, 9F, 2F, 10F)
                .texOffs(28, 68).addBox(-5F, -4F, -4F, 1F, 3F, 8F),
                PartPose.offsetAndRotation(-13F, -22F, 0F, 0F, 0F, -0.3F));
        torso.addOrReplaceChild("plate_left", CubeListBuilder.create()
                .texOffs(38, 56).addBox(-4F, -1F, -5F, 9F, 2F, 10F)
                .texOffs(28, 68).addBox(4F, -4F, -4F, 1F, 3F, 8F),
                PartPose.offsetAndRotation(13F, -22F, 0F, 0F, 0F, 0.3F));
        PartDefinition halo = torso.addOrReplaceChild("halo", CubeListBuilder.create()
                .texOffs(64, 89).addBox(-11F, -11F, -0.5F, 22F, 2F, 1F)
                .texOffs(64, 89).addBox(-11F, 9F, -0.5F, 22F, 2F, 1F)
                .texOffs(82, 0).addBox(-11F, -9F, -0.5F, 2F, 18F, 1F)
                .texOffs(82, 0).addBox(9F, -9F, -0.5F, 2F, 18F, 1F),
                PartPose.offset(0F, -17F, 8.5F));
        halo.addOrReplaceChild("halo_inner", CubeListBuilder.create()
                .texOffs(0, 95).addBox(-7F, -7F, -0.5F, 14F, 2F, 1F)
                .texOffs(0, 95).addBox(-7F, 5F, -0.5F, 14F, 2F, 1F)
                .texOffs(46, 68).addBox(-7F, -5F, -0.5F, 2F, 10F, 1F)
                .texOffs(46, 68).addBox(5F, -5F, -0.5F, 2F, 10F, 1F),
                PartPose.offsetAndRotation(0F, 0F, 1F, 0F, 0F, 0.7854F));
        root.addOrReplaceChild("leg_right", CubeListBuilder.create()
                .texOffs(24, 43).addBox(-2.5F, 0F, -2.5F, 5F, 8F, 5F)
                .texOffs(26, 89).addBox(-3F, 6F, -4F, 6F, 3F, 2F)
                .texOffs(0, 43).addBox(-3F, 8F, -3F, 6F, 7F, 6F)
                .texOffs(92, 68).addBox(-3.5F, 15F, -5F, 7F, 2F, 8F),
                PartPose.offset(-4.5F, 7F, 0F));
        root.addOrReplaceChild("leg_left", CubeListBuilder.create()
                .texOffs(24, 43).addBox(-2.5F, 0F, -2.5F, 5F, 8F, 5F)
                .texOffs(26, 89).addBox(-3F, 6F, -4F, 6F, 3F, 2F)
                .texOffs(0, 43).addBox(-3F, 8F, -3F, 6F, 7F, 6F)
                .texOffs(92, 68).addBox(-3.5F, 15F, -5F, 7F, 2F, 8F),
                PartPose.offset(4.5F, 7F, 0F));
        return LayerDefinition.create(mesh, 128, 128);
        // gen:end
    }

    /** 0 before {@code from}, 1 after {@code to}, eased in between. */
    private static float ramp(float t, float from, float to) {
        float x = Math.max(0.0F, Math.min(1.0F, (t - from) / (to - from)));
        return x * x * (3.0F - 2.0F * x);
    }

    @Override
    //? if >=1.21.2 {
    public void setupAnim(WardenRenderState state) {
        super.setupAnim(state);
        float walkPos = state.walkAnimationPos;
        float walkSpeed = Math.min(1.0F, state.walkAnimationSpeed);
        float age = state.ageInTicks;
        float yaw = state.yRot;
        float pitch = state.xRot;
        int phase = state.phase;
        int attack = state.attack;
        float t = state.attackTicks;
    //?} else {
    /*public void setupAnim(za.co.neroland.neroruins.guardian.WardenSentinel entity, float limbSwing,
            float limbSwingAmount, float age, float netHeadYaw, float headPitch) {
        this.root().getAllParts().forEach(ModelPart::resetPose);
        float walkPos = limbSwing;
        float walkSpeed = Math.min(1.0F, limbSwingAmount);
        float yaw = netHeadYaw;
        float pitch = headPitch;
        int phase = entity.phase();
        int attack = entity.attack();
        float t = attack == 0 ? 0.0F : entity.attackTicks() + Math.max(0.0F, Math.min(1.0F, age - entity.tickCount));
    *///?}
        int level = Math.max(1, Math.min(3, phase));

        // Idle: slow breathing, the plates riding their own lift, the halo turning, the core beating.
        float breathe = Mth.sin(age * 0.06F);
        torso.xRot = breathe * 0.015F;
        armRight.zRot = 0.06F + breathe * 0.02F;
        armLeft.zRot = -0.06F - breathe * 0.02F;
        float lift = (level - 1) * 0.6F;
        plateRight.y += Mth.sin(age * 0.09F) * 1.0F - lift;
        plateLeft.y += Mth.sin(age * 0.09F + 1.7F) * 1.0F - lift;
        plateRight.zRot += Mth.sin(age * 0.05F) * 0.05F;
        plateLeft.zRot -= Mth.sin(age * 0.05F + 0.9F) * 0.05F;
        float haloTurn = age * (0.015F + 0.02F * level);
        float beat = 1.0F + 0.1F * Mth.sin(age * (0.1F + 0.05F * level));

        // Walk: a heavy stride, the arms barely swinging against it.
        float stride = Mth.cos(walkPos * 0.5F);
        float swing = stride * 0.55F * walkSpeed;
        legLeft.xRot = swing;
        legRight.xRot = -swing;
        torso.zRot = stride * 0.04F * walkSpeed;
        armRight.xRot = swing * 0.4F;
        armLeft.xRot = -swing * 0.3F;

        head.yRot = yaw * Mth.DEG_TO_RAD;
        head.xRot = pitch * Mth.DEG_TO_RAD;

        switch (attack) {
            case ATTACK_SWEEP -> {
                // The hammer comes up level, then sweeps across the front with the whole torso behind it.
                float hold = ramp(t, 0.0F, 6.0F) * (1.0F - ramp(t, 16.0F, 22.0F));
                float across = ramp(t, 6.0F, 16.0F);
                armRight.xRot = -1.5F * hold;
                armRight.yRot = (0.9F - 2.0F * across) * hold;
                forearmRight.xRot = -0.3F * hold;
                torso.yRot = (0.4F - 0.8F * across) * hold;
            }
            case ATTACK_VOLLEY -> {
                // The cannon levels, the barrels spin and each shot kicks it back.
                float aim = ramp(t, 0.0F, 5.0F);
                float kick = (1.0F - (t % 5.0F) / 5.0F) * 0.12F * aim;
                armLeft.xRot = -0.35F * aim;
                cannon.xRot = CANNON_REST - 0.3F * aim + kick;
                barrels.yRot = t * 0.8F;
                torso.yRot = -0.2F * aim;
                armRight.zRot += 0.15F * aim;
            }
            case ATTACK_SLAM -> {
                // The hammer rises for 25 ticks, shaking, then drops in four and stays down before it recovers.
                float raise = ramp(t, 0.0F, SLAM_RAISE_TICKS);
                float drop = ramp(t, SLAM_RAISE_TICKS, SLAM_RAISE_TICKS + 4.0F);
                float hold = 1.0F - ramp(t, SLAM_RAISE_TICKS + 15.0F, SLAM_RAISE_TICKS + 25.0F);
                float shake = Mth.sin(t * 1.7F) * 0.03F * raise * (1.0F - drop);
                armRight.xRot = (-2.9F * raise + 2.1F * drop) * hold;
                armRight.zRot += (0.15F * raise * (1.0F - drop) + shake) * hold;
                forearmRight.xRot = -0.35F * drop * hold;
                torso.xRot += (-0.18F * raise + 0.68F * drop) * hold;
                armLeft.xRot = 0.5F * raise * hold;
                head.xRot += (-0.2F * raise + 0.1F * drop) * hold;
            }
            case ATTACK_SUMMON -> {
                // Both arms out and up, the head back, the plates lifting and everything that glows running fast.
                float call = ramp(t, 0.0F, 10.0F);
                armRight.xRot = -0.6F * call;
                armRight.zRot = 0.06F + 1.15F * call;
                armLeft.xRot = -0.6F * call;
                armLeft.zRot = -0.06F - 1.15F * call;
                cannon.xRot = CANNON_REST + 0.9F * call;
                head.xRot -= 0.4F * call;
                torso.xRot -= 0.1F * call;
                plateRight.y -= 3.0F * call;
                plateLeft.y -= 3.0F * call;
                haloTurn += t * 0.25F * call;
                beat *= 1.0F + 0.3F * call;
            }
            case ATTACK_STRIKE -> {
                // A short overhand blow: back for five ticks, down in four, then recover.
                float back = ramp(t, 0.0F, 5.0F);
                float down = ramp(t, 5.0F, 9.0F);
                float hold = 1.0F - ramp(t, 9.0F, 16.0F);
                armRight.xRot = (-2.0F * back + 1.5F * down) * hold;
                torso.yRot = (0.35F * back - 0.7F * down) * hold;
                torso.xRot += 0.2F * down * hold;
            }
            default -> { }
        }

        halo.zRot = haloTurn;
        haloInner.zRot = QUARTER - haloTurn * 2.0F;
        core.xScale = beat;
        core.yScale = beat;
    }
}
