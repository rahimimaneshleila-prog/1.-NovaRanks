package com.nova.ranks;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class NovaMenus {
    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, NovaRanks.MODID);
    public static final RegistryObject<MenuType<NovaMenu>> NOVA = MENUS.register("main", () -> IForgeMenuType.create((id, inv, data) -> new NovaMenu(id, inv)));
    private NovaMenus() {}
}
