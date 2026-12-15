package net.scottishfrogg.zombification;

import java.util.Set;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CakeBlock;
import net.minecraft.world.level.block.CandleCakeBlock;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.entity.player.PlayerSleepInBedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = Zombification.MOD_ID)
public class TrueUndeadEvents {
    public static final Set<Item> RAW_MEATS = Set.of(Items.BEEF, Items.PORKCHOP, Items.CHICKEN, Items.MUTTON, Items.RABBIT, Items.COD, Items.SALMON, Items.TROPICAL_FISH, Items.PUFFERFISH);
    private static boolean hasDiet(Player player, Form form) {
        return ZombieData.feature(player, form == Form.SKELETON ? TrueUndeadFeature.SKELETON_DIET : TrueUndeadFeature.ZOMBIE_DIET);
    }
    private static boolean canEat(Form form, ItemStack stack) {
        if (form == Form.SKELETON) return stack.is(Items.APPLE);
        return RAW_MEATS.contains(stack.getItem()) || stack.is(Items.GOLDEN_APPLE);
    }
    @SubscribeEvent
    public static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        Player player = event.getEntity();
        Form form = ZombieData.form(player);
        if (form == Form.HUMAN) return;
        ItemStack stack = event.getItemStack();
        if (form == Form.SKELETON && stack.is(Items.BONE) && ZombieData.feature(player, TrueUndeadFeature.BONE_HEALING)) {
            healWithBone(player, stack);
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.sidedSuccess(player.level().isClientSide));
            return;
        }
        if (stack.isEdible() && hasDiet(player, form) && !canEat(form, stack)) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.FAIL);
        }
    }
    private static void healWithBone(Player player, ItemStack stack) {
        if (!player.isHurt() || player.getCooldowns().isOnCooldown(Items.BONE)) return;
        player.getCooldowns().addCooldown(Items.BONE, 10);
        if (player.level().isClientSide) return;
        player.heal(1.0F);
        if (!player.getAbilities().instabuild) stack.shrink(1);
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.SKELETON_AMBIENT, SoundSource.PLAYERS, 0.6F, 1.2F);
    }
    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        Player player = event.getEntity();
        Form form = ZombieData.form(player);
        if (form == Form.HUMAN || !hasDiet(player, form)) return;
        Block block = event.getLevel().getBlockState(event.getPos()).getBlock();
        if (block instanceof CakeBlock || block instanceof CandleCakeBlock) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.FAIL);
        }
    }
    @SubscribeEvent
    public static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        if (!(event.getTarget() instanceof AbstractVillager villager)) return;
        Player player = event.getEntity();
        if (!ZombieData.undeadFeature(player, TrueUndeadFeature.NO_TRADING)) return;
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.sidedSuccess(player.level().isClientSide));
        if (player.level().isClientSide) return;
        villager.setUnhappyCounter(40);
        villager.playSound(villager instanceof Villager ? SoundEvents.VILLAGER_NO : SoundEvents.WANDERING_TRADER_NO, 1.0F, 1.0F);
    }
    @SubscribeEvent
    public static void onSleep(PlayerSleepInBedEvent event) {
        Player player = event.getEntity();
        if (!ZombieData.undeadFeature(player, TrueUndeadFeature.NO_SLEEPING)) return;
        event.setResult(Player.BedSleepingProblem.OTHER_PROBLEM);
        if (player instanceof ServerPlayer serverPlayer) {
            serverPlayer.setRespawnPosition(serverPlayer.level().dimension(), event.getPos(), serverPlayer.getYRot(), false, true);
            serverPlayer.displayClientMessage(Component.translatable("message.zombification.cannot_sleep"), true);
        }
    }
    @SubscribeEvent
    public static void onChangeTarget(LivingChangeTargetEvent event) {
        LivingEntity mob = event.getEntity();
        if (!(event.getNewTarget() instanceof Player player) || !(mob instanceof Enemy)) return;
        if (mob.level().isClientSide || !ZombieData.undeadFeature(player, TrueUndeadFeature.MONSTERS_IGNORE)) return;
        if (mob.getLastHurtByMob() == player) return;
        event.setCanceled(true);
    }
    @SubscribeEvent
    public static void onJoinLevel(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide || !(event.getEntity() instanceof IronGolem golem)) return;
        golem.targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(golem, Player.class, 10, true, false, target -> target instanceof Player player && ZombieData.undeadFeature(player, TrueUndeadFeature.GOLEMS_ATTACK)));
    }
    @SubscribeEvent
    public static void onLivingTick(LivingEvent.LivingTickEvent event) {
        if (!(event.getEntity() instanceof Villager villager) || villager.level().isClientSide) return;
        if (villager.tickCount % 5 != 0 || villager.isSleeping() || !ZombificationConfig.enabled(TrueUndeadFeature.VILLAGERS_FLEE)) return;
        Player threat = villager.level().getNearestPlayer(villager.getX(), villager.getY(), villager.getZ(), 8.0D, entity -> entity instanceof Player player && !player.isSpectator() && !player.isCreative() && ZombieData.getForm(player) == Form.ZOMBIE);
        if (threat == null) return;
        Vec3 away = DefaultRandomPos.getPosAway(villager, 16, 7, threat.position());
        if (away != null) villager.getBrain().setMemory(MemoryModuleType.WALK_TARGET, new WalkTarget(away, 0.75F, 0));
    }
}
