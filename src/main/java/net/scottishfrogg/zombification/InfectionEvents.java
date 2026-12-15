package net.scottishfrogg.zombification;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.Zoglin;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = Zombification.MOD_ID)
public class InfectionEvents {
    private static final long DAY = 24000L;
    private static final int TURN_STAGE = 10;
    private static final int WEAKNESS_STAGE = 5;
    private static final int BURN_STAGE = 7;
    @SubscribeEvent
    public static void onDamage(LivingDamageEvent event) {
        if (!ZombificationConfig.infectionMode() || !(event.getEntity() instanceof ServerPlayer player) || event.getAmount() <= 0.0F) return;
        if (player.isCreative() || player.isSpectator() || ZombieData.getForm(player) != Form.HUMAN || ZombieData.isInfected(player)) return;
        DamageSource source = event.getSource();
        Entity attacker = source.getEntity();
        if (attacker == null || source.getDirectEntity() != attacker || !isCarrier(attacker)) return;
        if (player.getRandom().nextInt(100) >= ZombificationConfig.INFECTION_CHANCE.get()) return;
        ZombieData.setInfected(player, true);
        ZombieData.setStage(player, 0);
        ZombieData.setRecovering(player, false);
        ZombieData.setLastDayTime(player, dayTime(player));
        PlayerEvents.sendStatus(player);
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ZOMBIE_INFECT, SoundSource.PLAYERS, 1.0F, 1.0F);
    }
    private static boolean isCarrier(Entity entity) {
        return entity instanceof Zombie || entity instanceof Zoglin || entity instanceof Player player && ZombieData.getForm(player) == Form.ZOMBIE;
    }
    private static long dayTime(ServerPlayer player) {
        MinecraftServer server = player.getServer();
        return server != null ? server.overworld().getDayTime() : player.level().getDayTime();
    }
    public static boolean burnsInDaylight(ServerPlayer player) {
        return ZombificationConfig.infectionMode() && ZombieData.getForm(player) == Form.HUMAN && ZombieData.isInfected(player) && ZombieData.getStage(player) >= BURN_STAGE;
    }
    public static void tick(ServerPlayer player, Form form) {
        if (!ZombificationConfig.infectionMode() || form != Form.HUMAN || !ZombieData.isInfected(player) || player.tickCount % 20 != 0) return;
        long now = dayTime(player);
        long last = ZombieData.getLastDayTime(player);
        ZombieData.setLastDayTime(player, now);
        long newDays = now > last ? now / DAY - last / DAY : 0L;
        if (newDays > 0L) {
            int oldStage = ZombieData.getStage(player);
            int stage = oldStage;
            int direction = ZombieData.isRecovering(player) ? -1 : 1;
            while (newDays > 0L && stage >= 0 && stage < TURN_STAGE) {
                newDays--;
                stage += direction;
            }
            if (stage >= TURN_STAGE) {
                turn(player);
                return;
            }
            if (stage < 0) {
                clear(player);
                PlayerEvents.sendStatus(player);
                player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ZOMBIE_VILLAGER_CONVERTED, SoundSource.PLAYERS, 1.0F, 1.0F);
                return;
            }
            if (stage != oldStage) {
                ZombieData.setStage(player, stage);
                PlayerEvents.sendStatus(player);
            }
        }
        if (ZombieData.getStage(player) >= WEAKNESS_STAGE) player.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 60, 0, true, false, true));
    }
    public static void startRecovery(ServerPlayer player) {
        if (!ZombificationConfig.infectionMode() || !ZombieData.isInfected(player) || ZombieData.isRecovering(player)) return;
        ZombieData.setRecovering(player, true);
        ZombieData.setLastDayTime(player, dayTime(player));
        PlayerEvents.sendStatus(player);
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ZOMBIE_VILLAGER_CURE, SoundSource.PLAYERS, 1.0F, 1.0F);
    }
    public static void setTurned(Player player) {
        ZombieData.setInfected(player, true);
        ZombieData.setStage(player, TURN_STAGE);
        ZombieData.setRecovering(player, false);
    }
    public static void clear(Player player) {
        ZombieData.setInfected(player, false);
        ZombieData.setStage(player, 0);
        ZombieData.setRecovering(player, false);
    }
    private static void turn(ServerPlayer player) {
        ZombieData.setForm(player, Form.ZOMBIE);
        setTurned(player);
        PlayerEvents.applyHealth(player);
        ModNetwork.syncForm(player);
        PlayerEvents.sendStatus(player);
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ZOMBIE_VILLAGER_CONVERTED, SoundSource.PLAYERS, 1.0F, 1.0F);
    }
}
