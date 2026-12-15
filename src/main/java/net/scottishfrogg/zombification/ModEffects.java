package net.scottishfrogg.zombification;

import net.minecraft.world.effect.MobEffect;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModEffects {
    public static final DeferredRegister<MobEffect> EFFECTS = DeferredRegister.create(ForgeRegistries.MOB_EFFECTS, Zombification.MOD_ID);
    public static final RegistryObject<MobEffect> CURING = EFFECTS.register("curing", CuringEffect::new);
    public static void register(IEventBus eventBus) {
        EFFECTS.register(eventBus);
    }
}
