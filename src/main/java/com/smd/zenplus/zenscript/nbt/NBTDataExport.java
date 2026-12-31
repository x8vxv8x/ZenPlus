package com.smd.zenplus.zenscript.nbt;

import crafttweaker.api.data.*;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.nbt.*;

final class NBTDataExport {
    private NBTDataExport() {}

    static IData snapshot(NBTBase tag) {
        if (tag instanceof NBTTagCompound) {
            NBTTagCompound compound = (NBTTagCompound) tag;
            Map<String, IData> values = new HashMap<>();
            for (String key : compound.getKeySet()) values.put(key, snapshot(compound.getTag(key)));
            return new DataMap(values, true);
        }
        if (tag instanceof NBTTagList) {
            NBTTagList list = (NBTTagList) tag;
            List<IData> values = new ArrayList<>(list.tagCount());
            for (int i = 0; i < list.tagCount(); i++) values.add(snapshot(list.get(i)));
            return new DataList(values, true);
        }
        if (tag instanceof NBTTagLongArray) return new DataLongArray(NBTArrays.longs((NBTTagLongArray) tag).clone(), true);
        if (tag instanceof NBTTagByteArray)
            return new DataByteArray(((NBTTagByteArray) tag).getByteArray().clone(), true);
        if (tag instanceof NBTTagIntArray)
            return new DataIntArray(((NBTTagIntArray) tag).getIntArray().clone(), true);
        if (tag instanceof NBTTagInt) return new DataInt(((NBTTagInt) tag).getInt());
        if (tag instanceof NBTTagByte) return new DataByte(((NBTTagByte) tag).getByte());
        if (tag instanceof NBTTagShort) return new DataShort(((NBTTagShort) tag).getShort());
        if (tag instanceof NBTTagLong) return new DataLong(((NBTTagLong) tag).getLong());
        if (tag instanceof NBTTagFloat) return new DataFloat(((NBTTagFloat) tag).getFloat());
        if (tag instanceof NBTTagDouble) return new DataDouble(((NBTTagDouble) tag).getDouble());
        if (tag instanceof NBTTagString) return new DataString(((NBTTagString) tag).getString());
        throw new IllegalArgumentException("Unknown tag type " + tag.getId());
    }
}
