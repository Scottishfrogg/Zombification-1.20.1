package net.scottishfrogg.zombification;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraftforge.common.ForgeConfigSpec;

public class ZombificationConfigScreen extends Screen {
    private static final int ROW_HEIGHT = 24;
    private final Screen parent;
    public ZombificationConfigScreen(Screen parent) {
        super(Component.translatable("screen.zombification.config"));
        this.parent = parent;
    }
    @Override
    protected void init() {
        int left = this.width / 2 - 155;
        int right = this.width / 2 + 5;
        List<Integer> chances = new ArrayList<>();
        for (int chance = 0; chance <= 100; chance += 5) chances.add(chance);
        this.addRenderableWidget(CycleButton.<TurnMode>builder(mode -> Component.translatable("config.zombification.turn_mode." + mode.name().toLowerCase(Locale.ROOT))).withValues(TurnMode.values()).withInitialValue(ZombificationConfig.TURN_MODE.get()).create(left, row(0), 150, 20, Component.translatable("config.zombification.turn_mode"), (button, value) -> ZombificationConfig.TURN_MODE.set(value)));
        this.addRenderableWidget(CycleButton.<Integer>builder(chance -> Component.literal(chance + "%")).withValues(chances).withInitialValue(ZombificationConfig.INFECTION_CHANCE.get()).create(right, row(0), 150, 20, Component.translatable("config.zombification.infection_chance"), (button, value) -> ZombificationConfig.INFECTION_CHANCE.set(value)));
        this.addRenderableWidget(CycleButton.<DeathMode>builder(mode -> Component.translatable("config.zombification.death_mode." + mode.name().toLowerCase(Locale.ROOT))).withValues(DeathMode.values()).withInitialValue(ZombificationConfig.DEATH_MODE.get()).create(left, row(1), 150, 20, Component.translatable("config.zombification.death_mode"), (button, value) -> ZombificationConfig.DEATH_MODE.set(value)));
        this.addRenderableWidget(CycleButton.<Form>builder(form -> Component.translatable("config.zombification.spawn_form." + form.name().toLowerCase(Locale.ROOT))).withValues(Form.values()).withInitialValue(ZombificationConfig.SPAWN_FORM.get()).create(right, row(1), 150, 20, Component.translatable("config.zombification.spawn_form"), (button, value) -> ZombificationConfig.SPAWN_FORM.set(value)));
        this.addInvertedToggle(ZombificationConfig.DISABLE_ZOMBIE_CURING, "zombie_curing", left, row(2));
        this.addInvertedToggle(ZombificationConfig.DISABLE_SKELETON_CURING, "skeleton_curing", right, row(2));
        this.addToggle(ZombificationConfig.BURN_AS_HUMAN, "burn_as_human", left, row(3));
        this.addToggle(ZombificationConfig.BURN_WITH_HELMET, "burn_with_helmet", right, row(3));
        this.addRenderableWidget(Button.builder(Component.translatable("screen.zombification.true_undead"), button -> {
            if (this.minecraft != null) this.minecraft.setScreen(new TrueUndeadConfigScreen(this));
        }).bounds(left, row(4), 310, 20).build());
        this.addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, button -> this.onClose()).bounds(this.width / 2 - 100, this.height - 27, 200, 20).build());
    }
    private void addToggle(ForgeConfigSpec.BooleanValue value, String key, int x, int y) {
        this.addRenderableWidget(CycleButton.onOffBuilder(value.get()).create(x, y, 150, 20, Component.translatable("config.zombification." + key), (button, enabled) -> value.set(enabled)));
    }
    private void addInvertedToggle(ForgeConfigSpec.BooleanValue value, String key, int x, int y) {
        this.addRenderableWidget(CycleButton.onOffBuilder(!value.get()).create(x, y, 150, 20, Component.translatable("config.zombification." + key), (button, enabled) -> value.set(!enabled)));
    }
    private static int row(int index) {
        return 32 + ROW_HEIGHT * index;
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
