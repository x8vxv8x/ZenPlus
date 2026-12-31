package com.smd.zenplus.capability;

import com.smd.zenplus.Tags;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.common.capabilities.*;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.Clone;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;

@Mod.EventBusSubscriber(modid = Tags.MOD_ID)
public final class PlayerAbilities implements ICapabilitySerializable<NBTTagCompound> {
    @CapabilityInject(PlayerAbilities.class)
    private static Capability<PlayerAbilities> capability;
    private static final ResourceLocation KEY = new ResourceLocation(Tags.MOD_ID, "player");
    private static final Map<String, Supplier<? extends PlayerAbility>> FACTORIES = new LinkedHashMap<>();
    private final Map<String, PlayerAbility> modules = new LinkedHashMap<>();

    public static void init() {
        register("zenplus:attributes", PersistentAttributes::new);
        CapabilityManager.INSTANCE.register(PlayerAbilities.class, new Capability.IStorage<PlayerAbilities>() {
            @Override
            public NBTBase writeNBT(Capability<PlayerAbilities> cap, PlayerAbilities value, EnumFacing side) {
                return value.serializeNBT();
            }

            @Override
            public void readNBT(Capability<PlayerAbilities> cap, PlayerAbilities value, EnumFacing side, NBTBase data) {
                if (data instanceof NBTTagCompound) value.deserializeNBT((NBTTagCompound) data);
            }
        }, PlayerAbilities::new);
    }

    public static void register(String id, Supplier<? extends PlayerAbility> factory) {
        if (FACTORIES.putIfAbsent(id, factory) != null) throw new IllegalArgumentException(id);
    }

    private PlayerAbilities() {
        FACTORIES.forEach((id, factory) -> modules.put(id, factory.get()));
    }

    public static PlayerAbilities of(EntityPlayer player) {
        return player.getCapability(capability, null);
    }

    public PlayerAbility get(String id) {
        return modules.get(id);
    }

    @Override
    public boolean hasCapability(Capability<?> requested, EnumFacing side) {
        return requested == capability;
    }

    @Override
    public <T> T getCapability(Capability<T> requested, EnumFacing side) {
        return requested == capability ? capability.cast(this) : null;
    }

    @Override
    public NBTTagCompound serializeNBT() {
        NBTTagCompound root = new NBTTagCompound();
        NBTTagCompound data = new NBTTagCompound();
        modules.forEach((id, module) -> data.setTag(id, module.serializeNBT()));
        root.setInteger("Version", 1);
        root.setTag("Abilities", data);
        return root;
    }

    @Override
    public void deserializeNBT(NBTTagCompound root) {
        NBTTagCompound data = root.getCompoundTag("Abilities");
        modules.forEach((id, module) -> module.deserializeNBT(data.getCompoundTag(id)));
    }

    @SubscribeEvent
    public static void attach(AttachCapabilitiesEvent<net.minecraft.entity.Entity> event) {
        if (event.getObject() instanceof EntityPlayer) event.addCapability(KEY, new PlayerAbilities());
    }

    @SubscribeEvent
    public static void clonePlayer(Clone event) {
        EntityPlayer player = event.getEntityPlayer();
        if (player.world.isRemote) return;
        PlayerAbilities old = of(event.getOriginal());
        PlayerAbilities current = of(player);
        if (old == null || current == null) return;
        old.modules.forEach((id, source) -> {
            if (!event.isWasDeath() || source.keepOnDeath()) {
                if (source instanceof PersistentAttributes) {
                    source.restore(event.getOriginal());
                    ((PersistentAttributes) source).transferTo((PersistentAttributes) current.get(id), player.getAttributeMap());
                } else current.get(id).deserializeNBT(source.serializeNBT().copy());
            }
        });
        restore(player);
    }

    private static void restore(EntityPlayer player) {
        if (player.world.isRemote) return;
        PlayerAbilities abilities = of(player);
        if (abilities != null) abilities.modules.values().forEach(module -> module.restore(player));
    }

    @SubscribeEvent
    public static void login(PlayerEvent.PlayerLoggedInEvent event) {
        restore(event.player);
    }

    @SubscribeEvent
    public static void respawn(PlayerEvent.PlayerRespawnEvent event) {
        restore(event.player);
    }

    @SubscribeEvent
    public static void changeDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        restore(event.player);
    }
}
