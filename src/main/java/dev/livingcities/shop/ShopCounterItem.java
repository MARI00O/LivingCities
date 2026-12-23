package dev.livingcities.shop;

import dev.livingcities.lang.LCLang;
import dev.livingcities.registry.LCDataComponents;
import dev.livingcities.registry.LCDatapackRegistries;
import dev.livingcities.registry.LCItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.Block;

import java.util.List;
import java.util.Optional;

/** Block item of the Shop Counter; shows which shop the counter will become. */
public class ShopCounterItem extends BlockItem {
    public ShopCounterItem(Block block, Properties properties) {
        super(block, properties);
    }

    /** A counter pre-configured for the given shop definition. */
    public static ItemStack forShop(ResourceLocation shopId) {
        ItemStack stack = new ItemStack(LCItems.SHOP_COUNTER.get());
        stack.set(LCDataComponents.SHOP_ID.get(), shopId);
        return stack;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        ResourceLocation shopId = stack.get(LCDataComponents.SHOP_ID.get());
        if (shopId == null) {
            tooltip.add(Component.translatable(LCLang.SHOP_TOOLTIP_NONE).withStyle(ChatFormatting.GRAY));
            return;
        }
        HolderLookup.Provider registries = context.registries();
        Optional<ShopDefinition> definition = registries == null ? Optional.empty() : registries
                .lookup(LCDatapackRegistries.SHOP)
                .flatMap(lookup -> lookup.get(ResourceKey.create(LCDatapackRegistries.SHOP, shopId)))
                .map(holder -> holder.value());
        if (definition.isEmpty()) {
            tooltip.add(Component.translatable(LCLang.SHOP_UNKNOWN, shopId.toString()).withStyle(ChatFormatting.RED));
            return;
        }
        tooltip.add(Component.translatable(LCLang.SHOP_TOOLTIP_SHOP, definition.get().name()).withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.translatable(LCLang.SHOP_TOOLTIP_ASSORTMENT, definition.get().offers().size())
                .withStyle(ChatFormatting.GRAY));
    }
}
