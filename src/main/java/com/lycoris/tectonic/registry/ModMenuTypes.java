package com.lycoris.tectonic.registry;

import com.lycoris.tectonic.CreateTectonic;
import com.lycoris.tectonic.content.compendium.CompendiumMenu;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModMenuTypes {
    public static final DeferredRegister<MenuType<?>> MENU_TYPES =
            DeferredRegister.create(BuiltInRegistries.MENU, CreateTectonic.MOD_ID);

    public static final DeferredHolder<MenuType<?>, MenuType<CompendiumMenu>> COMPENDIUM =
            MENU_TYPES.register("compendium", () ->
                    IMenuTypeExtension.create(CompendiumMenu::new));
}
