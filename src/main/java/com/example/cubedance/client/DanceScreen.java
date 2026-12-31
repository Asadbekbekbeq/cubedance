package com.example.cubedance.client;

import com.example.cubedance.Dance;
import com.example.cubedance.Dances;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.SliderWidget;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.text.LiteralText;
import net.minecraft.text.Text;
import net.minecraft.text.TranslatableText;

public final class DanceScreen extends Screen {
    private static final int PER_PAGE = 6;
    private int page;

    public DanceScreen() {
        super(new TranslatableText("screen.cubedance.title"));
    }

    @Override
    protected void init() {
        List<Dance> dances = new ArrayList<>(Dances.all());
        int pages = Math.max(1, (dances.size() + PER_PAGE - 1) / PER_PAGE);
        int left = width / 2 - 154;
        int top = height / 2 - 82;

        for (int i = page * PER_PAGE; i < Math.min(dances.size(), (page + 1) * PER_PAGE); i++) {
            int slot = i - page * PER_PAGE;
            addButton(new DanceButton(left + slot % 2 * 156, top + slot / 2 * 34, dances.get(i)));
        }

        int row = top + 108;
        addButton(new VolumeSlider(left, row, 152));
        addButton(new ButtonWidget(left + 156, row, 152, 20, cameraLabel(), button -> {
            DanceClient.config.autoThirdPerson = !DanceClient.config.autoThirdPerson;
            DanceClient.config.save();
            button.setMessage(cameraLabel());
        }));
        addButton(new ButtonWidget(width / 2 - 76, row + 24, 152, 20,
                new TranslatableText("screen.cubedance.stop"), button -> {
                    DanceClient.stop();
                    onClose();
                }));
        if (pages > 1) {
            addButton(new ButtonWidget(left, row + 24, 30, 20, new LiteralText("<"), b -> turn(pages - 1, pages)));
            addButton(new ButtonWidget(left + 278, row + 24, 30, 20, new LiteralText(">"), b -> turn(1, pages)));
        }
    }

    private void turn(int by, int pages) {
        page = (page + by) % pages;
        buttons.clear();
        children.clear();
        init();
    }

    private static Text cameraLabel() {
        return new TranslatableText("screen.cubedance.camera." + (DanceClient.config.autoThirdPerson ? "on" : "off"));
    }

    @Override
    public void render(MatrixStack matrices, int mouseX, int mouseY, float delta) {
        renderBackground(matrices);
        int x = width / 2 - 164;
        int y = height / 2 - 108;
        fill(matrices, x, y, x + 328, y + 210, 0xD0151822);
        fill(matrices, x, y, x + 328, y + 2, 0xFFFF4FA3);
        drawCenteredText(matrices, textRenderer, title, width / 2, y + 10, 0xFFFFFF);
        super.render(matrices, mouseX, mouseY, delta);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (DanceClient.menuKey.matchesKey(keyCode, scanCode)) {
            onClose();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers); // ESC closes
    }

    @Override
    public void onClose() {
        DanceClient.config.save();
        super.onClose();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private final class DanceButton extends ButtonWidget {
        private final ItemStack icon;

        DanceButton(int x, int y, Dance dance) {
            super(x, y, 152, 30, new TranslatableText(dance.translationKey()), button -> {
                DanceClient.start(dance);
                onClose();
            });
            this.icon = new ItemStack(dance.icon);
        }

        @Override
        public void renderButton(MatrixStack matrices, int mouseX, int mouseY, float delta) {
            boolean hot = isHovered();
            fill(matrices, x, y, x + width, y + height, hot ? 0xFF3A4060 : 0xFF252A3D);
            fill(matrices, x, y, x + 3, y + height, hot ? 0xFFFF4FA3 : 0xFF5CE1E6);
            client.getItemRenderer().renderInGuiWithOverrides(icon, x + 9, y + 7);
            drawTextWithShadow(matrices, client.textRenderer, getMessage(), x + 32, y + 11, 0xFFFFFF);
        }
    }

    private static final class VolumeSlider extends SliderWidget {
        VolumeSlider(int x, int y, int width) {
            super(x, y, width, 20, LiteralText.EMPTY, DanceClient.config.volume);
            updateMessage();
        }

        @Override
        protected void updateMessage() {
            setMessage(new TranslatableText("screen.cubedance.volume", (int) Math.round(value * 100)));
        }

        @Override
        protected void applyValue() {
            DanceClient.config.volume = (float) value;
        }
    }
}
