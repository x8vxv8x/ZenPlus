package com.smd.zenplus.mixin;

import net.minecraft.nbt.NBTTagLongArray;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(NBTTagLongArray.class)
public interface LongArrayAccess {
    @Accessor("data")
    long[] zenplus$getLongs();
}
