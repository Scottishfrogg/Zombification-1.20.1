package net.scottishfrogg.zombification;

import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = Zombification.MOD_ID)
public class PlayerEvents {
    private static final UUID HEALTH_ID = UUID.fromString("6f2b1c84-3d5e-4a9b-8c7d-2e1f0a9b8c7d");
    private static final int CURE_TICKS = 3600;
    private static final int TICKS_PER_BAR = 150;
    private static int syncedFlags = -1;
    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (!ZombieData.isInitialized(player)) {
            ZombieData.setForm(player, ZombificationConfig.SPAWN_FORM.get());
            if (ZombieData.getForm(player) != Form.HUMAN) InfectionEvents.setTurned(player);
            ZombieData.setInitialized(player);
        }
        resetCure(player);
        applyHealth(player);
        ModNetwork.syncForm(player);
        sendStatus(player);
    }
    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        resetCure(event.getEntity());
    }
    @SubscribeEvent
    public static void onClone(PlayerEvent.Clone event) {
        Player player = event.getEntity();
        ZombieData.copy(event.getOriginal(), player);
        if (!event.isWasDeath()) return;
        resetCure(player);
        Form form = ZombieData.getForm(player);
        Form next = form == Form.HUMAN && ZombificationConfig.infectionMode() && !ZombieData.isInfected(player) ? Form.HUMAN : formAfterDeath(form);
        ZombieData.setForm(player, next);
        if (next != Form.HUMAN) InfectionEvents.setTurned(player);
    }
    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        applyHealth(player);
        player.setHealth(player.getMaxHealth());
        ModNetwork.syncForm(player);
        sendStatus(player);
    }
    @SubscribeEvent
    public static void onChangeDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) ModNetwork.syncForm(player);
    }
    @SubscribeEvent
    public static void onStartTracking(PlayerEvent.StartTracking event) {
        if (event.getTarget() instanceof ServerPlayer target && event.getEntity() instanceof ServerPlayer receiver) ModNetwork.sendFormTo(target, receiver);
    }
    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) return;
        Form form = ZombieData.getForm(player);
        applyHealth(player);
        if (form == Form.SKELETON && ZombificationConfig.enabled(TrueUndeadFeature.SKELETON_NO_HUNGER)) pinFood(player);
        if (form != Form.HUMAN || ZombificationConfig.BURN_AS_HUMAN.get() || InfectionEvents.burnsInDaylight(player)) handleSunlight(player);
        InfectionEvents.tick(player, form);
        tickCure(player, form);
        if (player.tickCount % 20 == 0) updateCuringEffect(player);
    }
    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || syncedFlags == ZombificationConfig.syncFlags()) return;
        syncedFlags = ZombificationConfig.syncFlags();
        for (ServerPlayer player : event.getServer().getPlayerList().getPlayers()) ModNetwork.syncForm(player);
    }
    @SubscribeEvent
    public static void onFinishUsing(LivingEntityUseItemEvent.Finish event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        ItemStack stack = event.getItem();
        Form form = ZombieData.getForm(player);
        if (stack.is(Items.MILK_BUCKET)) {
            stopCure(player);
            return;
        }
        if (form == Form.SKELETON && ZombificationConfig.enabled(TrueUndeadFeature.SKELETON_NO_HUNGER)) pinFood(player);
        if (form == Form.HUMAN && stack.is(Items.GOLDEN_APPLE) && player.hasEffect(MobEffects.WEAKNESS)) InfectionEvents.startRecovery(player);
        if (form == Form.ZOMBIE && stack.is(Items.GOLDEN_APPLE) && player.hasEffect(MobEffects.WEAKNESS)) startCure(player, form);
        if (form == Form.SKELETON && stack.is(Items.APPLE) && player.hasEffect(MobEffects.REGENERATION)) startCure(player, form);
    }
    public static Form formAfterDeath(Form form) {
        return switch (ZombificationConfig.DEATH_MODE.get()) {
            case NORMAL -> form == Form.HUMAN ? Form.ZOMBIE : Form.SKELETON;
            case ZOMBIE_ONLY -> form == Form.SKELETON ? Form.SKELETON : Form.ZOMBIE;
            case SKELETON_ONLY -> Form.SKELETON;
            case DISABLED -> form;
        };
    }
    public static void applyHealth(Player player) {
        AttributeInstance attribute = player.getAttribute(Attributes.MAX_HEALTH);
        if (attribute == null) return;
        Form form = ZombieData.getForm(player);
        double amount = form == Form.ZOMBIE ? -2.0D : form == Form.SKELETON ? -4.0D : 0.0D;
        AttributeModifier existing = attribute.getModifier(HEALTH_ID);
        if (existing != null && existing.getAmount() == amount) return;
        if (existing == null && amount == 0.0D) return;
        if (existing != null) attribute.removeModifier(HEALTH_ID);
        if (amount != 0.0D) attribute.addTransientModifier(new AttributeModifier(HEALTH_ID, "Zombification health", amount, AttributeModifier.Operation.ADDITION));
        if (player.getHealth() > player.getMaxHealth()) player.setHealth(player.getMaxHealth());
    }
    public static void pinFood(Player player) {
        FoodData food = player.getFoodData();
        food.setFoodLevel(17);
        food.setSaturation(0.0F);
    }
    public static void sendStatus(ServerPlayer player) {
        if (!ZombieData.isCuring(player)) {
            ModNetwork.sendStatus(player, -1);
            return;
        }
        double progress = ZombieData.getProgress(player);
        int ticksLeft = (int) Math.ceil((1.0D - progress) * (CURE_TICKS - ZombieData.getBars(player) * TICKS_PER_BAR));
        ModNetwork.sendStatus(player, (ticksLeft + 19) / 20);
    }
    private static void updateCuringEffect(ServerPlayer player) {
        MobEffectInstance current = player.getEffect(ModEffects.CURING.get());
        int duration;
        if (ZombieData.isCuring(player)) duration = (int) Math.ceil((1.0D - ZombieData.getProgress(player)) * (CURE_TICKS - ZombieData.getBars(player) * TICKS_PER_BAR));
        else if (ZombificationConfig.infectionMode() && ZombieData.getForm(player) == Form.HUMAN && ZombieData.isInfected(player) && ZombieData.isRecovering(player)) duration = MobEffectInstance.INFINITE_DURATION;
        else {
            if (current != null) player.removeEffect(ModEffects.CURING.get());
            return;
        }
        if (current != null && (duration == MobEffectInstance.INFINITE_DURATION ? current.isInfiniteDuration() : !current.isInfiniteDuration() && Math.abs(current.getDuration() - duration) <= 30)) return;
        if (current != null) player.removeEffect(ModEffects.CURING.get());
        player.addEffect(new MobEffectInstance(ModEffects.CURING.get(), duration, 0, false, false, true));
    }
    private static void handleSunlight(ServerPlayer player) {
        if (player.isCreative() || player.isSpectator() || !isSunBurnTick(player)) return;
        ItemStack helmet = player.getItemBySlot(EquipmentSlot.HEAD);
        if (!helmet.isEmpty() && !ZombificationConfig.BURN_WITH_HELMET.get()) {
            if (helmet.isDamageableItem()) {
                helmet.setDamageValue(helmet.getDamageValue() + player.getRandom().nextInt(2));
                if (helmet.getDamageValue() >= helmet.getMaxDamage()) {
                    player.broadcastBreakEvent(EquipmentSlot.HEAD);
                    player.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
                }
            }
            return;
        }
        player.setSecondsOnFire(8);
    }
    private static boolean isSunBurnTick(Player player) {
        Level level = player.level();
        if (!level.isDay()) return false;
        float brightness = player.getLightLevelDependentMagicValue();
        BlockPos eyes = BlockPos.containing(player.getX(), player.getEyeY(), player.getZ());
        boolean sheltered = player.isInWaterRainOrBubble() || player.isInPowderSnow || player.wasInPowderSnow;
        return brightness > 0.5F && player.getRandom().nextFloat() * 30.0F < (brightness - 0.4F) * 2.0F && !sheltered && level.canSeeSky(eyes);
    }
    private static int countBars(Player player) {
        BlockPos feet = player.blockPosition();
        int count = 0;
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            for (int height = 0; height < 2; height++) {
                if (player.level().getBlockState(feet.relative(direction).above(height)).is(Blocks.IRON_BARS)) count++;
            }
        }
        return count;
    }
    private static void startCure(ServerPlayer player, Form form) {
        if (ZombieData.isCuring(player) || ZombificationConfig.curingDisabled(form)) return;
        ZombieData.setCuring(player, true);
        ZombieData.setProgress(player, 0.0D);
        ZombieData.setBars(player, countBars(player));
        sendStatus(player);
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ZOMBIE_VILLAGER_CURE, SoundSource.PLAYERS, 1.0F, 1.0F);
    }
    private static void tickCure(ServerPlayer player, Form form) {
        if (!ZombieData.isCuring(player)) return;
        if (ZombificationConfig.curingDisabled(form)) {
            stopCure(player);
            return;
        }
        if (player.tickCount % 20 == 0) ZombieData.setBars(player, countBars(player));
        double progress = ZombieData.getProgress(player) + 1.0D / (CURE_TICKS - ZombieData.getBars(player) * TICKS_PER_BAR);
        if (progress >= 1.0D) {
            completeCure(player, form);
            return;
        }
        ZombieData.setProgress(player, progress);
        if (player.tickCount % 20 == 0) sendStatus(player);
    }
    private static void completeCure(ServerPlayer player, Form form) {
        Form next = form == Form.SKELETON ? Form.ZOMBIE : Form.HUMAN;
        ZombieData.setForm(player, next);
        if (next == Form.HUMAN) InfectionEvents.clear(player);
        resetCure(player);
        applyHealth(player);
        ModNetwork.syncForm(player);
        sendStatus(player);
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ZOMBIE_VILLAGER_CONVERTED, SoundSource.PLAYERS, 1.0F, 1.0F);
    }
    private static void stopCure(ServerPlayer player) {
        boolean wasCuring = ZombieData.isCuring(player);
        resetCure(player);
        if (wasCuring) sendStatus(player);
    }
    private static void resetCure(Player player) {
        ZombieData.setCuring(player, false);
        ZombieData.setProgress(player, 0.0D);
        ZombieData.setBars(player, 0);
    }
}
