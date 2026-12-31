package com.smd.zenplus.zenscript.nbt;

import com.smd.zenplus.mixin.LongArrayAccess;
import net.minecraft.nbt.NBTTagLongArray;

final class NBTArrays {
    private NBTArrays() {}

    static long[] longs(NBTTagLongArray tag) {
        return ((LongArrayAccess) (Object) tag).zenplus$getLongs();
    }
}
