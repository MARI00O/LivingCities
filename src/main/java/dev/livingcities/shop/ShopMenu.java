package dev.livingcities.shop;

import dev.livingcities.registry.LCBlocks;
import dev.livingcities.furniture.Garment;
import dev.livingcities.registry.LCDatapackRegistries;
import dev.livingcities.registry.LCMenus;
import net.minecraft.core.BlockPos;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;

/**
 * Menu of a Shop Counter. It has no slots; stock levels and the restock timer are synchronized through
 * {@link ContainerData}, the assortment is read from the synced datapack registry, and trades are sent with
 * {@code ShopTradePayload}.
 */
public class ShopMenu extends AbstractContainerMenu {
    private final BlockPos pos;
    private final ResourceLocation shopId;
    private final ContainerData data;
    private final Player player;
    private final ContainerLevelAccess access;
    /** Present only on the server. */
    @Nullable
    private final ShopBlockEntity shop;

    /** Client constructor; reads what {@link ShopBlockEntity#open} wrote. Arguments are evaluated left to right. */
    public ShopMenu(int containerId, Inventory inventory, RegistryFriendlyByteBuf extraData) {
        this(containerId, extraData.readBlockPos(), extraData.readResourceLocation(),
                new SimpleContainerData(1 + 2 * Math.clamp(extraData.readVarInt(), 0, ShopDefinition.MAX_OFFERS)),
                ContainerLevelAccess.NULL, null, inventory.player);
    }

    /** Server constructor. */
    public ShopMenu(int containerId, Inventory inventory, ShopBlockEntity shop, ShopDefinition definition) {
        this(containerId, shop.getBlockPos(), shop.shopId(), shop.createMenuData(definition),
                ContainerLevelAccess.create(inventory.player.level(), shop.getBlockPos()), shop, inventory.player);
    }

    private ShopMenu(int containerId, BlockPos pos, ResourceLocation shopId, ContainerData data,
                  ContainerLevelAccess access, @Nullable ShopBlockEntity shop, Player player) {
        super(LCMenus.SHOP.get(), containerId);
        this.pos = pos;
        this.shopId = shopId;
        this.data = data;
        this.access = access;
        this.shop = shop;
        this.player = player;
        addDataSlots(data);
    }

    public BlockPos pos() {
        return pos;
    }

    public ResourceLocation shopId() {
        return shopId;
    }

    /** Server-side block entity, {@code null} on the client. */
    @Nullable
    ShopBlockEntity shop() {
        return shop;
    }

    /** The shop definition from the given registry access (server or synced client registries). */
    public Optional<ShopDefinition> definition(RegistryAccess registryAccess) {
        return registryAccess.registry(LCDatapackRegistries.SHOP).map(registry -> registry.get(shopId));
    }

    public int offerCount() {
        return (data.getCount() - 1) / 2;
    }

    /** Synchronized price of an offer in percent of its standard price (player businesses set their own). */
    public int pricePercent(int index) {
        int value = index >= 0 && index < offerCount() ? data.get(1 + offerCount() + index) : 100;
        return value <= 0 ? 100 : value;
    }

    /** Price of one lot at this counter. */
    public long buyPrice(ShopOffer offer, int index) {
        int percent = pricePercent(index);
        long unit = percent == 100 ? offer.buyPrice() : Math.max(1L, Math.round(offer.buyPrice() * percent / 100.0D));
        if (!businessRun()) { unit = Garment.applyStyleDiscount(unit, offer.isBought() ? offer.sellPrice() : 0L, player); }
        return unit;
    }

    /** Whether a player business orders this counter's stock (no automatic restocking). */
    public boolean businessRun() {
        return data.get(0) < 0;
    }

    /** Synchronized stock of an offer, in lots. */
    public int stock(int index) {
        return index >= 0 && index < offerCount() ? data.get(index + 1) : 0;
    }

    /** Seconds until the next restock cycle. */
    public int restockSeconds() {
        return data.get(0);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(access, player, LCBlocks.SHOP_COUNTER.get());
    }
}
