package za.co.neroland.neroruins.client;

//? if >=1.21.2 {
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

/** What the Warden Sentinel's model and glow layer need besides the living state: its phase and its attack. */
public class WardenRenderState extends LivingEntityRenderState {
    /** 1 to 3. */
    public int phase = 1;
    /** 0 none, 1 sweep, 2 volley, 3 slam, 4 summon, 5 strike. */
    public int attack;
    /** Ticks into the attack, with the partial tick. */
    public float attackTicks;
}
//?} else {
/*// Unused below 1.21.2, where the model reads the entity itself.
public class WardenRenderState {
}
*///?}
