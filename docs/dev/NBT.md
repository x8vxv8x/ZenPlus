# ZenPlus 原生 NBT

## 运行时编辑与导出

```zenscript
val copy = item.nbt.copy();
copy.setInt("Energy", copy.getInt("Energy", 320) - 320);
val result = item.withNBT(copy);
val snapshot = copy.toIData();
```

withNBT 复制原始物品并替换完整标签，传入的数据也会复制。它不提交到背包槽位，不会撤销之前通过 mutableNBT 写入的修改。需要保留旧物品时先 copy。

所有基础 getter 可传默认值，数字和布尔值接受原版数字类型，字符串要求字符串标签。键按字面匹配，点号没有路径含义。

列表支持 indexOfString、indexOfInt 和 findInt。整数查找严格匹配 Int 标签，找不到时索引返回 -1，节点返回 null。insertCompound 允许在末尾插入，replaceCompound 只替换已有元素，均复制传入节点。

Byte、Int、Long 数组使用 getIntArray、setIntArray 等方法整组复制。getIntAt(key, index) 和 setIntAt(key, index, value) 直接操作单个元素。类型错误、数组缺失或越界会抛错。

Compound 与 List 的 toIData() 仅在调用时遍历选中子树，导出 CrT 只读快照。数组独立复制，布尔标签按 Byte 导出。构造与复杂补丁仍交给 CrT 和 ZenUtils。

脚本类型位于 `mods.zenplus.nbt`。NBTCompound 和 NBTList 直接访问原生节点，ItemNBT 和 EntityNBT 负责定位数据。新增机器适配器时先确认真实数据所有者，再使用 NBTCompound.read 或 edit。同步和持久化由所有者处理。需要 IData 转换的桥接逻辑应留在适配层。

```zenscript
val mods = helmet.mutableNBT.getList("Modifiers");
if (!isNull(mods)) {
    val entry = mods.findString("identifier", "amphibious_armor", 1);
    if (!isNull(entry) && entry.getInt("oxygen") > 0) {
        entry.addInt("oxygen", -1);
    }
}
```

- `stack.nbt` 只读，标签缺失时返回空视图。读取不会创建标签。用 `stack.nbt.copy()` 获得独立可写副本。
- `stack.mutableNBT` 会在 CrT 原始物品上创建缺失的标签。仅用于确认拥有写权限的真实物品。空物品和无法确定 origin 的包装器拒绝编辑。不要编辑配方模板。
- `entity.forgeNBT` 直接访问 Forge 自定义数据。请在服务端修改，按宿主要求同步。它不包含实体根属性。
- CrT 原有包装器的 tag 和物品副本可能过期。修改后继续使用原生视图，或从实际槽位重新获取包装器。替换节点、切换装备或延迟回调后重新获取视图。
- `NBTCompound.create()` 创建独立对象。getCompound 和 getList 缺失或类型不匹配时返回 null。getOrCreate 系列遇到类型冲突时抛错。数字读取沿用原版默认值，区分缺失与零请使用 has。setCompound、setList、addCopy 写入副本。
- 列表同质且下标从零开始。findString 可传起始下标，找不到返回 null。clear 后原版可能保留元素类型，切换类型时请删除父级键再创建列表。
