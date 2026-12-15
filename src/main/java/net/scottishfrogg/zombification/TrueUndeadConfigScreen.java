package net.scottishfrogg.zombification;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraftforge.common.ForgeConfigSpec;

public class TrueUndeadConfigScreen extends Screen {
    private static final int ROW_HEIGHT = 24;
    private final Screen parent;
    private final List<CycleButton<Boolean>> featureButtons = new ArrayList<>();
    public TrueUndeadConfigScreen(Screen parent) {
        super(Component.translatable("screen.zombification.true_undead"));
        this.parent = parent;
    }
    @Override
    protected void init() {
        this.featureButtons.clear();
        int left = this.width / 2 - 155;
        this.addRenderableWidget(CycleButton.onOffBuilder(ZombificationConfig.TRUE_UNDEAD.get()).create(left, 32, 310, 20, Component.translatable("config.zombification.true_undead"), (button, enabled) -> {
            ZombificationConfig.TRUE_UNDEAD.set(enabled);
            this.updateActive();
        }));
        TrueUndeadFeature[] features = TrueUndeadFeature.values();
        for (int index = 0; index < features.length; index++) {
            ForgeConfigSpec.BooleanValue value = ZombificationConfig.TRUE_UNDEAD_FEATURES.get(features[index]);
            int x = index % 2 == 0 ? left : left + 160;
            int y = 32 + ROW_HEIGHT * (index / 2 + 1);
            this.featureButtons.add(this.addRenderableWidget(CycleButton.onOffBuilder(value.get()).create(x, y, 150, 20, Component.translatable(features[index].translationKey()), (button, enabled) -> value.set(enabled))));
        }
        this.updateActive();
        this.addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, button -> this.onClose()).bounds(this.width / 2 - 100, this.height - 27, 200, 20).build());
    }
    private void updateActive() {
        for (CycleButton<Boolean> button : this.featureButtons) button.active = ZombificationConfig.TRUE_UNDEAD.get();
    }
    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        graphics.drawCenteredString(this.font, this.title, this.width / 2, 15, 0xFFFFFF);
        super.render(graphics, mouseX, mouseY, partialTick);
    }
    @Override
    public void onClose() {
        ZombificationConfig.SPEC.save();
        if (this.minecraft != null) this.minecraft.setScreen(this.parent);
    }
}
