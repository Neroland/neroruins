package za.co.neroland.neroruins.client;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;
import za.co.neroland.neroruins.NeroRuinsCommon;
import za.co.neroland.neroruins.guardian.WardenSentinel;

/** Renders the Warden Sentinel: its model at scale 1, its texture, and the glow layer over it. */
//? if >=1.21.2 {
public class WardenRenderer extends MobRenderer<WardenSentinel, WardenRenderState, WardenModel> {
//?} else {
/*public class WardenRenderer extends MobRenderer<WardenSentinel, WardenModel> {
*///?}
    public static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(NeroRuinsCommon.MOD_ID,
            "textures/entity/warden_sentinel.png");
    public static final Identifier GLOW_TEXTURE = Identifier.fromNamespaceAndPath(NeroRuinsCommon.MOD_ID,
            "textures/entity/warden_sentinel_glow.png");

    @SuppressWarnings("this-escape") // the usual renderer wiring: the layer needs its parent
    public WardenRenderer(EntityRendererProvider.Context context) {
        super(context, new WardenModel(WardenModel.createBodyLayer().bakeRoot()), 1.1F);
        this.addLayer(new WardenGlowLayer(this));
    }

    //? if >=1.21.2 {
    @Override
    public WardenRenderState createRenderState() { return new WardenRenderState(); }

    @Override
    public void extractRenderState(WardenSentinel entity, WardenRenderState state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        state.phase = entity.phase();
        state.attack = entity.attack();
        state.attackTicks = state.attack == 0 ? 0.0F : entity.attackTicks() + partialTick;
    }

    @Override
    public Identifier getTextureLocation(WardenRenderState state) { return TEXTURE; }
    //?} else {
    /*@Override
    public Identifier getTextureLocation(WardenSentinel entity) { return TEXTURE; }
    *///?}
}
