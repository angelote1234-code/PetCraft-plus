package com.evandev.redomesticate.registry;

import com.evandev.redomesticate.util.VersionCompat;
import com.evandev.redomesticate.Constants;
import com.evandev.redomesticate.config.ModConfig;
import com.evandev.redomesticate.platform.registry.RegistrationProvider;
import com.evandev.redomesticate.platform.registry.RegistryObject;
import com.evandev.redomesticate.data.CustomTabBehavior;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentInstance;

public class ModCreativeTabs {
    public static final RegistrationProvider<CreativeModeTab> TAB_REGISTRY = RegistrationProvider.get(Registries.CREATIVE_MODE_TAB, Constants.MOD_ID);

    @SuppressWarnings("unused")
    public static final RegistryObject<CreativeModeTab> TAB = TAB_REGISTRY.register(Constants.MOD_ID, () ->
            CreativeModeTab.builder(CreativeModeTab.Row.TOP, 0)
                    .title(Component.literal("PetCraft"))
                    .icon(() -> new ItemStack(ModBlocks.COMMAND_DRUM.get().asItem()))
                    .displayItems((parameters, output) -> {
                        output.accept(ModBlocks.COMMAND_DRUM.get().asItem());
                        output.accept(ModItems.DEED_OF_OWNERSHIP.get());
                        if(com.minepets.Main.MARKER!=null)output.accept(com.minepets.Main.MARKER);
                        if(com.minepets.Main.WHISTLE!=null)output.accept(com.minepets.Main.WHISTLE);
                        if(com.minepets.Main.BALL!=null)output.accept(com.minepets.Main.BALL);
                    })
                    .build());

    public static void init() {
    }
}