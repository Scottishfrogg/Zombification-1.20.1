package net.scottishfrogg.zombification;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ThrownPotion;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingHealEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.living.MobEffectEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = Zombification.MOD_ID)
public class UndeadEvents {
    private static final Map<UUID, SplashMark> SPLASHES = new HashMap<>();
    private static boolean inverting;
    private record SplashMark(long time, boolean heal, boolean harm) {
    }
    private static boolean isUndead(LivingEntity entity) {
        return entity instanceof Player player && !player.level().isClientSide && ZombieData.getForm(player) != Form.HUMAN;
    }
    @SubscribeEvent
    public static void onEffectApplicable(MobEffectEvent.Applicable event) {
        if (!(event.getEntity() instanceof Player) && event.getEffectInstance().getEffect() == ModEffects.CURING.get()) event.setResult(Event.Result.DENY);
        if (!(event.getEntity() instanceof Player player) || !isUndead(player)) return;
        MobEffect effect = event.getEffectInstance().getEffect();
        if (effect == MobEffects.POISON) event.setResult(Event.Result.DENY);
        if (effect == MobEffects.HUNGER && ZombieData.getForm(player) == Form.ZOMBIE && (eatingRawMeat(player) || ZombificationConfig.enabled(TrueUndeadFeature.ZOMBIE_DIET))) event.setResult(Event.Result.DENY);
    }
    private static boolean eatingRawMeat(Player player) {
        return player.isUsingItem() && player.getUseItemRemainingTicks() <= 0 && TrueUndeadEvents.RAW_MEATS.contains(player.getUseItem().getItem());
    }
    @SubscribeEvent
    public static void onHurt(LivingHurtEvent event) {
        if (!isUndead(event.getEntity())) return;
        DamageSource source = event.getSource();
        if (source.getDirectEntity() instanceof LivingEntity attacker && source.getEntity() == attacker) {
            int smite = attacker.getMainHandItem().getEnchantmentLevel(Enchantments.SMITE);
            if (smite > 0) event.setAmount(event.getAmount() + smite * 2.5F);
        }
    }
    @SubscribeEvent
    public static void onPotionImpact(ProjectileImpactEvent event) {
        if (!(event.getProjectile() instanceof ThrownPotion potion) || potion.level().isClientSide) return;
        ItemStack stack = potion.getItem();
        if (!stack.is(Items.SPLASH_POTION)) return;
        List<MobEffectInstance> effects = PotionUtils.getMobEffects(stack);
        boolean heal = effects.stream().anyMatch(instance -> instance.getEffect() == MobEffects.HEAL);
        boolean harm = effects.stream().anyMatch(instance -> instance.getEffect() == MobEffects.HARM);
        if (!heal && !harm) return;
        long time = potion.level().getGameTime();
        for (Player player : potion.level().getEntitiesOfClass(Player.class, potion.getBoundingBox().inflate(4.0D, 2.0D, 4.0D))) {
            if (isUndead(player)) SPLASHES.put(player.getUUID(), new SplashMark(time, heal, harm));
        }
    }
    @SubscribeEvent
    public static void onAttack(LivingAttackEvent event) {
        if (inverting || !(event.getEntity() instanceof Player player) || !isUndead(player)) return;
        DamageSource source = event.getSource();
        if (!source.is(DamageTypes.MAGIC) && !source.is(DamageTypes.INDIRECT_MAGIC)) return;
        if (!instantContext(player, MobEffects.HARM)) return;
        event.setCanceled(true);
        inverting = true;
        player.heal(event.getAmount() * 2.0F / 3.0F);
        inverting = false;
    }
    @SubscribeEvent
    public static void onHeal(LivingHealEvent event) {
        if (inverting || !(event.getEntity() instanceof Player player) || !isUndead(player)) return;
        if (!instantContext(player, MobEffects.HEAL)) return;
        event.setCanceled(true);
        inverting = true;
        player.hurt(player.damageSources().magic(), event.getAmount() * 1.5F);
        inverting = false;
    }
    private static boolean instantContext(Player player, MobEffect effect) {
        if (player.hasEffect(effect)) return true;
        if (player.isUsingItem() && player.getUseItemRemainingTicks() <= 0 && contains(PotionUtils.getMobEffects(player.getUseItem()), effect)) return true;
        SplashMark mark = SPLASHES.get(player.getUUID());
        if (mark != null && mark.time() != player.level().getGameTime()) SPLASHES.remove(player.getUUID());
        else if (mark != null && (effect == MobEffects.HEAL ? mark.heal() : mark.harm())) return true;
        for (AreaEffectCloud cloud : player.level().getEntitiesOfClass(AreaEffectCloud.class, player.getBoundingBox().inflate(6.0D))) {
            if (contains(cloud.getPotion().getEffects(), effect)) return true;
        }
        return false;
    }
    private static boolean contains(List<MobEffectInstance> effects, MobEffect effect) {
        for (MobEffectInstance instance : effects) {
            if (instance.getEffect() == effect) return true;
        }
        return false;
    }
}
