package za.co.neroland.neroruins.client;

import java.util.List;
import java.util.Optional;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import za.co.neroland.neroruins.relic.RelicBenchMenu;
import za.co.neroland.neroruins.relic.RelicBonus;
import za.co.neroland.neroruins.relic.RelicRolls;
import za.co.neroland.neroruins.relic.RolledRelicItem;

/**
 * The Relic Bench: the relic and shard slots on the left, one row per bonus on the right (name, amount, level pips and
 * a Reroll button), a hint, then the inventory. Every text has its own box and is wrapped or cut to it, so a long
 * translation never runs into anything; each Reroll button's tooltip names its bonus in full.
 */
public final class RelicBenchScreen extends AbstractContainerScreen<RelicBenchMenu> {
    private static final int WIDTH = 266, HEIGHT = 220;
    private static final int ROWS_X = 78, ROWS_Y = 29, ROW = 27;
    private static final int RIGHT = WIDTH - 10;
    private static final int BUTTON_W = 54;
    private static final int LEFT_W = ROWS_X - 16;
    private static final int CYAN = 0xFF7FE9FF, PALE = 0xFFD4D7D5, DIM = 0xFF8C93A0, AMBER = 0xFFFFB84D;
    private final Button[] rerolls = new Button[RelicRolls.MAX_ROLLS];
    /** The rolls the buttons were last set up for. */
    private Optional<RelicRolls> shown = Optional.empty();

    public RelicBenchScreen(RelicBenchMenu menu, Inventory inventory, Component title) {
        //? if >=26.1 {
        super(menu, inventory, title, WIDTH, HEIGHT);
        //?} else {
        /*super(menu, inventory, title);
        this.imageWidth = WIDTH;
        this.imageHeight = HEIGHT;
        *///?}
    }

    private void press(int button) {
        if (minecraft != null && minecraft.gameMode != null) minecraft.gameMode.handleInventoryButtonClick(menu.containerId, button);
    }

    @Override
    protected void init() {
        super.init();
        for (int row = 0; row < rerolls.length; row++) {
            int id = row;
            rerolls[row] = addRenderableWidget(Button.builder(Component.translatable("gui.neroruins.relic_bench.reroll"),
                    button -> press(id)).bounds(leftPos + RIGHT - BUTTON_W - 3, topPos + ROWS_Y + row * ROW + 3, BUTTON_W, 18).build());
        }
        shown = Optional.empty();
        refresh();
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        refresh();
    }

    private void refresh() {
        Optional<RelicRolls> rolls = RolledRelicItem.rolls(menu.relic());
        boolean changed = !rolls.equals(shown);
        shown = rolls;
        for (int row = 0; row < rerolls.length; row++) {
            boolean used = rolls.isPresent() && row < rolls.get().rolls().size();
            //? if >=26.4 {
            rerolls[row].setVisible(used);
            //?} else {
            /*rerolls[row].visible = used;
            *///?}
            rerolls[row].active = used && menu.hasShard();
            if (used && changed) {
                RelicRolls.Roll roll = rolls.get().rolls().get(row);
                rerolls[row].setTooltip(Tooltip.create(Component.translatable("relic.neroruins.line", roll.amountText(),
                        Component.translatable(roll.bonus().nameKey()))));
            }
        }
    }

    // ---- drawing: everything is behind the slots, buttons and tooltips ------------------------------------------

    private void panel(GuiGraphicsExtractor g) {
        g.fill(leftPos, topPos, leftPos + imageWidth, topPos + imageHeight, 0xFF2A2440);
        g.fill(leftPos + 3, topPos + 3, leftPos + imageWidth - 3, topPos + imageHeight - 3, 0xFF100D1C);
        g.fill(leftPos + 10, topPos + 23, leftPos + RIGHT, topPos + 24, CYAN);
        for (var slot : menu.slots) slot(g, leftPos + slot.x, topPos + slot.y, slot.index <= RelicBenchMenu.SHARD_SLOTS);

        line(g, title, 12, 10, WIDTH - 24, 0xFFF3E8D1);
        line(g, Component.translatable("gui.neroruins.relic_bench.relic"), 12, 29, LEFT_W, DIM);
        line(g, Component.translatable("gui.neroruins.relic_bench.shards"), 12, 69, LEFT_W, DIM);

        Optional<RelicRolls> rolls = RolledRelicItem.rolls(menu.relic());
        if (rolls.isEmpty()) {
            wrap(g, Component.translatable(menu.relic().isEmpty() ? "gui.neroruins.relic_bench.empty"
                    : "gui.neroruins.relic_bench.blank"), ROWS_X + 4, ROWS_Y + 4, RIGHT - ROWS_X - 8, 7, PALE);
        } else {
            line(g, Component.translatable("relic.neroruins.tier", rolls.get().tier()), RelicBenchMenu.RELIC_X + 21,
                    RelicBenchMenu.RELIC_Y + 4, ROWS_X - RelicBenchMenu.RELIC_X - 25, AMBER);
            List<RelicRolls.Roll> list = rolls.get().rolls();
            for (int row = 0; row < list.size(); row++) row(g, list.get(row), ROWS_Y + row * ROW);
        }
        boolean needShard = rolls.isPresent() && !menu.hasShard();
        wrap(g, Component.translatable(needShard ? "gui.neroruins.relic_bench.no_shard" : "gui.neroruins.relic_bench.hint"),
                12, 113, WIDTH - 24, 2, needShard ? AMBER : DIM);
    }

    private void row(GuiGraphicsExtractor g, RelicRolls.Roll roll, int y) {
        g.fill(leftPos + ROWS_X, topPos + y, leftPos + RIGHT, topPos + y + ROW - 3, 0xFF3B3358);
        g.fill(leftPos + ROWS_X + 1, topPos + y + 1, leftPos + RIGHT - 1, topPos + y + ROW - 4, 0xFF070510);
        int textWidth = RIGHT - BUTTON_W - 3 - ROWS_X - 8;
        line(g, Component.translatable(roll.bonus().nameKey()), ROWS_X + 5, y + 3, textWidth, PALE);
        line(g, Component.literal(roll.amountText()), ROWS_X + 5, y + 13, 40, CYAN);
        for (int pip = 0; pip < RelicBonus.MAX_LEVEL; pip++) {
            int x = leftPos + ROWS_X + 48 + pip * 9;
            g.fill(x, topPos + y + 14, x + 7, topPos + y + 19, pip < roll.level() ? AMBER : 0xFF2A2440);
        }
    }

    private static void slot(GuiGraphicsExtractor g, int x, int y, boolean bench) {
        g.fill(x - 1, y - 1, x + 17, y + 17, bench ? 0xFF4F9FB0 : 0xFF3B3358);
        g.fill(x, y, x + 16, y + 16, 0xFF070510);
    }

    /** One line at panel position {@code x, y}, cut with dots when it is wider than {@code width}. */
    private void line(GuiGraphicsExtractor g, Component text, int x, int y, int width, int colour) {
        String value = text.getString();
        if (font.width(value) > width) value = font.plainSubstrByWidth(value, width - font.width("...")) + "...";
        g.text(font, value, leftPos + x, topPos + y, colour, false);
    }

    private void wrap(GuiGraphicsExtractor g, Component text, int x, int y, int width, int maxLines, int colour) {
        var lines = font.split(text, width);
        for (int i = 0; i < Math.min(lines.size(), maxLines); i++) {
            g.text(font, lines.get(i), leftPos + x, topPos + y + i * 10, colour, false);
        }
    }

    //? if >=26.1 {
    //? if >=26.4 {
    @Override
    public void extractContents(GuiGraphicsExtractor g) {
        panel(g);
        super.extractContents(g);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor g) { }
    //?} else {
    /*@Override
    public void extractContents(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        panel(g);
        super.extractContents(g, mouseX, mouseY, partialTick);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor g, int mouseX, int mouseY) { }
    *///?}
    //?} else {
    /*@Override
    protected void renderBg(GuiGraphicsExtractor g, float partialTick, int mouseX, int mouseY) { panel(g); }
    @Override
    public void render(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        renderTooltip(g, mouseX, mouseY);
    }
    @Override
    protected void renderLabels(GuiGraphicsExtractor g, int mouseX, int mouseY) { }
    *///?}
}
