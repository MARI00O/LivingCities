package dev.livingcities.registry;

import dev.livingcities.economy.atm.AtmMenu;
import dev.livingcities.shop.ShopMenu;
import dev.livingcities.LivingCities;
import dev.livingcities.content.diagnostic.DiagnosticTerminalMenu;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** All LivingCities menu (container) types. Screens are bound on the client in {@code LivingCitiesClient}. */
public final class LCMenus {
    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, LivingCities.MOD_ID);

    public static final DeferredHolder<MenuType<?>, MenuType<DiagnosticTerminalMenu>> DIAGNOSTIC_TERMINAL =
            MENUS.register("diagnostic_terminal", () -> IMenuTypeExtension.create(DiagnosticTerminalMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<AtmMenu>> ATM =
            MENUS.register("atm", () -> IMenuTypeExtension.create(AtmMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<ShopMenu>> SHOP =
            MENUS.register("shop", () -> IMenuTypeExtension.create(ShopMenu::new));

    private LCMenus() {
    }
}
