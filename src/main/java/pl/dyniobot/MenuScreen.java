package pl.dyniobot;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;

public class MenuScreen extends Screen {
    private static final String[] LABELS = {"Długość", "Szerokość", "Piętra", "Odstęp pięter"};
    private final TextFieldWidget[] fields = new TextFieldWidget[4];
    private int x, y;

    public MenuScreen() { super(Text.literal("Dyniobot")); }

    @Override
    protected void init() {
        x = width / 2 - 100;
        y = height / 2 - 90;
        int[] values = {Bot.length, Bot.width, Bot.floors, Bot.spacing};
        for (int i = 0; i < 4; i++) {
            fields[i] = new TextFieldWidget(textRenderer, x + 120, y + 30 + i * 24, 64, 18,
                    Text.literal(LABELS[i]));
            fields[i].setMaxLength(3);
            fields[i].setTextPredicate(s -> s.matches("\\d*"));
            fields[i].setText(String.valueOf(values[i]));
            addDrawableChild(fields[i]);
        }
        addDrawableChild(ButtonWidget.builder(Text.literal("§aStart"), b -> {
            save();
            close();
            Bot.start(client);
        }).dimensions(x + 12, y + 148, 84, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("§cStop"), b -> Bot.stop("Zatrzymano"))
                .dimensions(x + 104, y + 148, 84, 20).build());
    }

    private void save() {
        Bot.length = read(0, 1, 256);
        Bot.width = read(1, 1, 256);
        Bot.floors = read(2, 1, 64);
        Bot.spacing = read(3, 3, 32);
    }

    private int read(int i, int min, int max) {
        String s = fields[i].getText();
        return s.isEmpty() ? min : Math.max(min, Math.min(max, Integer.parseInt(s)));
    }

    @Override
    public void close() {
        save();
        super.close();
    }

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.renderBackground(ctx, mouseX, mouseY, delta);
        ctx.fill(x - 2, y - 2, x + 202, y + 182, 0xFFE8871E);
        ctx.fill(x, y, x + 200, y + 180, 0xF0201810);
        ctx.drawCenteredTextWithShadow(textRenderer, "DYNIOBOT", x + 100, y + 10, 0xFFFFA726);
        for (int i = 0; i < 4; i++)
            ctx.drawTextWithShadow(textRenderer, LABELS[i], x + 14, y + 35 + i * 24, 0xFFFFFFFF);
        ctx.fill(x + 12, y + 130, x + 188, y + 140, 0xFF000000);
        int bar = Bot.total == 0 ? 0 : 176 * Bot.done / Bot.total;
        ctx.fill(x + 12, y + 130, x + 12 + bar, y + 140, 0xFF5CB338);
        ctx.drawCenteredTextWithShadow(textRenderer,
                (Bot.running ? "Pracuje: " : "Stoi: ") + Bot.done + "/" + Bot.total,
                x + 100, y + 170, 0xFFCCCCCC);
    }

    @Override
    public boolean shouldPause() { return false; }
}
