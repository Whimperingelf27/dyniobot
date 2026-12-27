package pl.dyniobot;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.text.Text;

public class MenuScreen extends Screen {
    private static final String[] LABELS = {"Długość", "Szerokość", "Piętra", "Odstęp pięter"};
    private static final int[] MIN = {1, 1, 1, 3};
    private static final int[] MAX = {256, 256, 64, 32};
    private int x, y;

    public MenuScreen() { super(Text.literal("Dyniobot")); }

    @Override
    protected void init() {
        x = width / 2 - 120;
        y = height / 2 - 108;
        for (int i = 0; i < 4; i++) {
            int row = y + 40 + i * 24;
            button("-", i, -1, x + 132, row);
            button("+", i, 1, x + 204, row);
        }
        addDrawableChild(ButtonWidget.builder(Text.literal("§a▶ START"), b -> {
            close();
            Bot.start(client);
        }).dimensions(x + 14, y + 164, 102, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("§c■ STOP"), b -> Bot.stop("Zatrzymano"))
                .dimensions(x + 124, y + 164, 102, 20).build());
    }

    // Shift = skok o 10
    private void button(String label, int i, int sign, int bx, int by) {
        addDrawableChild(ButtonWidget.builder(Text.literal(label), b -> {
            int step = client.isShiftPressed() ? 10 : 1;
            set(i, Math.max(MIN[i], Math.min(MAX[i], get(i) + sign * step)));
        }).dimensions(bx, by, 22, 20).build());
    }

    private static int get(int i) {
        return switch (i) { case 0 -> Bot.length; case 1 -> Bot.width; case 2 -> Bot.floors; default -> Bot.spacing; };
    }

    private static void set(int i, int v) {
        switch (i) {
            case 0 -> Bot.length = v;
            case 1 -> Bot.width = v;
            case 2 -> Bot.floors = v;
            default -> Bot.spacing = v;
        }
    }

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.renderBackground(ctx, mouseX, mouseY, delta);
        ctx.fill(x - 3, y - 3, x + 243, y + 219, 0xFF3A1D05);
        ctx.fill(x - 1, y - 1, x + 241, y + 217, 0xFFFF9A1F);
        ctx.fillGradient(x + 1, y + 1, x + 239, y + 215, 0xFF2B1A0E, 0xFF120B06);
        ctx.fillGradient(x + 1, y + 1, x + 239, y + 30, 0xFFE8771A, 0xFF9C4708);
        ctx.drawCenteredTextWithShadow(textRenderer, "§lDYNIOBOT", x + 120, y + 11, 0xFFFFFFFF);
        ctx.drawItem(new ItemStack(Items.PUMPKIN), x + 12, y + 7);
        ctx.drawItem(new ItemStack(Items.JACK_O_LANTERN), x + 212, y + 7);
        for (int i = 0; i < 4; i++) {
            int row = y + 40 + i * 24;
            ctx.fill(x + 10, row - 1, x + 230, row + 21, 0x40FFB347);
            ctx.drawTextWithShadow(textRenderer, LABELS[i], x + 18, row + 6, 0xFFFFE0B2);
            ctx.drawCenteredTextWithShadow(textRenderer, "" + get(i), x + 179, row + 6, 0xFFFFFFFF);
        }
        int percent = Bot.total == 0 ? 0 : 100 * Bot.done / Bot.total;
        ctx.fill(x + 13, y + 141, x + 227, y + 155, 0xFF000000);
        ctx.fillGradient(x + 14, y + 142, x + 14 + 212 * percent / 100, y + 154, 0xFF8BE04E, 0xFF3E8E22);
        ctx.drawCenteredTextWithShadow(textRenderer, percent + "%", x + 120, y + 144, 0xFFFFFFFF);
        ctx.drawCenteredTextWithShadow(textRenderer, Bot.running ? "§a● Pracuje" : "§7● Stoi",
                x + 120, y + 192, 0xFFFFFFFF);
        ctx.drawCenteredTextWithShadow(textRenderer, "Shift = ±10   |   K = stop", x + 120, y + 204, 0xFFAA8866);
    }

    @Override
    public boolean shouldPause() { return false; }
}
