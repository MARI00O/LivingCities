package dev.livingcities.shop;

import dev.livingcities.citizen.CitizenManager;
import dev.livingcities.citizen.CitizenRecord;
import dev.livingcities.citizen.name.CitizenNames;
import dev.livingcities.config.LCGameplayConfig;
import dev.livingcities.lang.LCLang;
import dev.livingcities.registry.LCSounds;
import dev.livingcities.time.GameCalendar;
import dev.livingcities.registry.LCBlockEntities;
import dev.livingcities.registry.LCDataComponents;
import dev.livingcities.registry.LCDatapackRegistries;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Block entity of a Shop Counter: which shop it is and its current stock. */
public class ShopBlockEntity extends BlockEntity implements MenuProvider {
    private static final String TAG_SHOP = "shop";

    @Nullable
    private ResourceLocation shopId;
    private final ShopStock stock = new ShopStock();

    public ShopBlockEntity(BlockPos pos, BlockState state) {
        super(LCBlockEntities.SHOP_COUNTER.get(), pos, state);
    }

    @Nullable
    public ResourceLocation shopId() {
        return shopId;
    }

    /**
     * Sets which shop definition this counter sells from (city generation). Stock starts full; the owner and
     * keeper are assigned separately.
     */
    public void configureShop(ResourceLocation shop) {
        this.shopId = shop;
        setChanged();
    }

    /** The shop definition, if this counter is configured and the definition is loaded. */
    public Optional<ShopDefinition> definition() {
        if (shopId == null || level == null) {
            return Optional.empty();
        }
        return level.registryAccess().registry(LCDatapackRegistries.SHOP).map(registry -> registry.get(shopId));
    }

    /** Applies elapsed restocks. Server only. */
    void refreshStock(ShopDefinition definition) {
        if (level != null && !level.isClientSide() && stock.update(level.getGameTime(), definition)) {
            setChanged();
        }
    }

    int stock(int index) {
        return stock.get(index);
    }

    void setStock(int index, int value) {
        stock.set(index, value);
        setChanged();
    }

    /**
     * The player business running this counter (Stage 9), or {@code null} for a city shop. A business counter sells
     * from the business stock at the business prices; its own restocking is paused. Server only.
     */
    @Nullable
    public dev.livingcities.business.BusinessRecord business() {
        return level instanceof net.minecraft.server.level.ServerLevel serverLevel
                ? dev.livingcities.business.BusinessService.counterBusiness(serverLevel, worldPosition, shopId) : null;
    }

    /** Stock of an offer: the business stock if a business runs the counter. */
    int stock(@Nullable dev.livingcities.business.BusinessRecord business, int index) {
        return business != null ? business.stock(index) : stock.get(index);
    }

    void setStock(@Nullable dev.livingcities.business.BusinessRecord business, int index, int value) {
        if (business != null && level != null && level.getServer() != null) {
            dev.livingcities.business.BusinessService.setStock(level.getServer(), business, index, value);
        } else {
            setStock(index, value);
        }
    }

    /** Opens the shop screen, or explains why it cannot be opened. Server only. */
    public void open(ServerPlayer player) {
        if (shopId == null) {
            player.displayClientMessage(Component.translatable(LCLang.SHOP_NOT_CONFIGURED).withStyle(ChatFormatting.RED), true);
            return;
        }
        Optional<ShopDefinition> definition = definition();
        if (definition.isEmpty()) {
            player.displayClientMessage(Component.translatable(LCLang.SHOP_UNKNOWN, shopId.toString())
                    .withStyle(ChatFormatting.RED), true);
            return;
        }
        refreshStock(definition.get());
        dev.livingcities.business.BusinessRecord business = business();
        if (business != null && !dev.livingcities.business.BusinessService.counterOpen(business, player.getUUID())) {
            player.displayClientMessage(Component.translatable(LCLang.BUSINESS_COUNTER_CLOSED).withStyle(ChatFormatting.YELLOW), true);
            return;
        }
        Component title = definition.get().name();
        if (LCGameplayConfig.CITIZENS.shopkeeperRequired.get() && level != null) {
            GlobalPos here = GlobalPos.of(level.dimension(), worldPosition);
            Optional<CitizenRecord> keeper = CitizenManager.shopkeeperOf(player.server, here);
            if (keeper.isPresent()) {
                Component keeperName = Component.literal(keeper.get().displayName(player.server.registryAccess(),
                        CitizenNames.languageOf(player)));
                if (!CitizenManager.isOnDuty(player.server, keeper.get(), here)) {
                    player.displayClientMessage(Component.translatable(LCLang.SHOP_CLOSED, keeperName,
                            GameCalendar.formatHour(LCGameplayConfig.CITIZENS.workStartHour.get()),
                            GameCalendar.formatHour(LCGameplayConfig.CITIZENS.workEndHour.get()))
                            .withStyle(ChatFormatting.YELLOW), true);
                    return;
                }
                title = Component.translatable(LCLang.SHOP_TITLE_KEEPER, title, keeperName);
            }
        }
        ResourceLocation id = shopId;
        int offerCount = definition.get().offers().size();
        var opened = player.openMenu(new SimpleMenuProvider(this::createMenu, title), buf -> {
            buf.writeBlockPos(worldPosition);
            buf.writeResourceLocation(id);
            buf.writeVarInt(offerCount);
        });
        if (opened.isPresent() && level != null) {
            LCSounds.REGISTER_READY.play(level, worldPosition, 0.36F);
        }
    }

    /**
     * A citizen buys one lot of a random sold offer that is not running low (more than a quarter of its maximum
     * stock left). No money changes hands: citizens' purchases only move stock. Server only.
     *
     * @return the bought item, or empty if nothing suitable is in stock
     */
    public ItemStack sellToCitizen(RandomSource random) {
        return sellToCitizen(random, false);
    }

    /**
     * Like {@link #sellToCitizen(RandomSource)}; {@code attended} means the caller made sure a seller stands at the
     * counter (a citizen on duty or a player of the business), so a business without hired staff sells too.
     */
    public ItemStack sellToCitizen(RandomSource random, boolean attended) {
        Optional<ShopDefinition> definition = definition();
        if (definition.isEmpty() || level == null || level.isClientSide()) {
            return ItemStack.EMPTY;
        }
        refreshStock(definition.get());
        dev.livingcities.business.BusinessRecord business = business();
        if (business != null && business.staff().isEmpty() && !attended) {
            return ItemStack.EMPTY;
        }
        List<ShopOffer> offers = definition.get().offers();
        List<Integer> candidates = new ArrayList<>();
        for (int i = 0; i < offers.size(); i++) {
            ShopOffer offer = offers.get(i);
            if (offer.isSold() && stock(business, i) > Math.max(1, offer.maxStock() / 4)) {
                candidates.add(i);
            }
        }
        if (candidates.isEmpty()) {
            return ItemStack.EMPTY;
        }
        int index = candidates.get(random.nextInt(candidates.size()));
        setStock(business, index, stock(business, index) - 1);
        if (business != null && level.getServer() != null) {
            dev.livingcities.business.BusinessService.recordSale(level.getServer(), business,
                    dev.livingcities.business.BusinessService.unitPrice(offers.get(index), business.price(index)));
        }
        level.playSound(null, worldPosition, LCSounds.CASH_REGISTER.get(), SoundSource.BLOCKS, 0.5F,
                0.9F + random.nextFloat() * 0.2F);
        return offers.get(index).lot();
    }

    /**
     * Someone takes one lot of a random sold offer without paying. Server only.
     *
     * @return the stolen items, or empty if nothing is in stock
     */
    public ItemStack steal(RandomSource random) {
        Optional<ShopDefinition> definition = definition();
        if (definition.isEmpty() || level == null || level.isClientSide()) {
            return ItemStack.EMPTY;
        }
        refreshStock(definition.get());
        dev.livingcities.business.BusinessRecord business = business();
        List<ShopOffer> offers = definition.get().offers();
        List<Integer> candidates = new ArrayList<>();
        for (int i = 0; i < offers.size(); i++) {
            if (offers.get(i).isSold() && stock(business, i) > 0) {
                candidates.add(i);
            }
        }
        if (candidates.isEmpty()) {
            return ItemStack.EMPTY;
        }
        int index = candidates.get(random.nextInt(candidates.size()));
        setStock(business, index, stock(business, index) - 1);
        return offers.get(index).lot();
    }

    /**
     * Menu data: index 0 = seconds until the next restock ({@code -1} = a business orders the stock), index
     * {@code 1 + i} = stock of offer {@code i}, index {@code 1 + n + i} = its price in percent of the standard price.
     */
    ContainerData createMenuData(ShopDefinition definition) {
        int offers = definition.offers().size();
        int size = 1 + 2 * offers;
        dev.livingcities.business.BusinessRecord business = business();
        return new ContainerData() {
            @Override
            public int get(int index) {
                if (index == 0) {
                    if (business != null) {
                        return -1;
                    }
                    refreshStock(definition);
                    long ticks = level == null ? 0L : stock.ticksUntilRestock(level.getGameTime(), definition.restockIntervalTicks());
                    return (int) Math.min(Short.MAX_VALUE, (ticks + 19L) / 20L);
                }
                if (index > offers) {
                    return business == null ? dev.livingcities.business.BusinessRecord.DEFAULT_PRICE : business.price(index - 1 - offers);
                }
                return Math.min(Short.MAX_VALUE, stock(business, index - 1));
            }

            @Override
            public void set(int index, int value) {
                // Read-only on the server; the client copy is a SimpleContainerData.
            }

            @Override
            public int getCount() {
                return size;
            }
        };
    }

    @Override
    public Component getDisplayName() {
        return definition().map(ShopDefinition::name).orElseGet(() -> getBlockState().getBlock().getName());
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
        return definition().map(definition -> new ShopMenu(containerId, inventory, this, definition)).orElse(null);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (shopId != null) {
            tag.putString(TAG_SHOP, shopId.toString());
        }
        stock.save(tag);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        shopId = tag.contains(TAG_SHOP) ? ResourceLocation.tryParse(tag.getString(TAG_SHOP)) : null;
        stock.load(tag);
    }

    @Override
    protected void applyImplicitComponents(DataComponentInput input) {
        super.applyImplicitComponents(input);
        ResourceLocation id = input.get(LCDataComponents.SHOP_ID.get());
        if (id != null) {
            shopId = id;
        }
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        if (shopId != null) {
            components.set(LCDataComponents.SHOP_ID.get(), shopId);
        }
    }

    @Override
    @SuppressWarnings("deprecation") // overriding is the intended use
    public void removeComponentsFromTag(CompoundTag tag) {
        super.removeComponentsFromTag(tag);
        tag.remove(TAG_SHOP);
    }
}
