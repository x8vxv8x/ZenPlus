# 读取和修改 NBT

[返回索引](../README.md)

## 选择要编辑的数据

| 想做什么 | 写法 | 使用提示 |
| --- | --- | --- |
| 读取物品标签 | `item.nbt` | 只读。没有标签时按空数据读取。 |
| 保留原物品，制作修改后的物品 | `item.nbt.copy()` 和 `item.withNBT(data)` | 返回新物品，需要自行放回槽位。 |
| 直接修改物品 | `item.mutableNBT` | 缺少标签时会创建。仅用于可写的实际物品，勿用于配方模板或空物品。 |
| 修改实体自定义数据 | `entity.forgeNBT` | 在服务端修改。这里只包含 Forge 自定义数据，无法修改生命值等实体属性。 |
| 新建一份独立数据 | `NBTCompound.create()` | 先导入 `mods.zenplus.nbt.NBTCompound`。 |
| 交给需要 CrT `IData` 的方法 | `data.toIData()` | Compound 和列表都可以导出只读快照。之后的修改不会影响快照，布尔值按 Byte 导出。 |

### 给物品副本扣除能量

下面的 `item` 是事件中取得的物品。能量不足 320 时保留原值。

```zenscript
val data = item.nbt.copy();
val energy = data.getInt("Energy", 0);
if (energy >= 320) {
    data.setInt("Energy", energy - 320);
}
val result = item.withNBT(data);
```

`withNBT` 会替换新物品的全部标签。想保留其他字段时，像上例一样先复制原标签。直接修改过 `mutableNBT` 后，`withNBT` 无法撤销这些修改。更换装备、替换标签或延迟执行时，请重新从当前槽位获取数据。

### 给头盔扣除一点氧气

在 `helmet` 的修饰符列表里查找指定条目。列表或条目不存在、氧气已经耗尽时跳过。

```zenscript
val mods = helmet.mutableNBT.getList("Modifiers");
if (!isNull(mods)) {
    val entry = mods.findString("identifier", "amphibious_armor");
    if (!isNull(entry) && entry.getInt("oxygen") > 0) {
        entry.addInt("oxygen", -1);
    }
}
```

## 读写字段

```zenscript
import mods.zenplus.nbt.NBTCompound;

val data = NBTCompound.create();
val stats = data.getOrCreateCompound("stats");
stats.setInt("mana", 80);
stats.addIntClamped("mana", 30, 0, 100);
print(stats.getInt("mana")); // 100
```

| 方法 | 用途 |
| --- | --- |
| `hasKey(key)`、`typeOf(key)` | 检查键是否存在，或获取标签类型编号。可用来区分缺失和数值 0。 |
| `getInt(key, fallback)`、`getString(key, fallback)` | 键缺失或类型不符时返回指定的默认值。基础类型的读取方法都可省略默认值。 |
| `setInt(key, value)`、`setString(key, value)` | 新增或覆盖字段。也支持 Byte、Short、Long、Float、Double 和 Boolean。 |
| `addInt(key, amount)`、`addIntClamped(key, amount, min, max)` | 增减整数。后者将结果限制在指定范围内。 |
| `getCompound(key)`、`getList(key)` | 读取子节点，缺失或类型不符时返回 `null`。 |
| `getOrCreateCompound(key)`、`getOrCreateList(key)` | 缺少时创建。已有字段类型不符时会报错。 |
| `setCompound(key, value)`、`setList(key, value)` | 写入副本，之后修改传入的数据不会影响已写入的值。 |
| `remove(key)` | 删除字段。 |

普通读写方法按完整键名查找。`getInt("stats.mana")` 读取名字中带点的键。要读取子节点，请用 `getCompound("stats")`，确认存在后再调用 `getInt("mana")`。

## 只复制或更新需要的字段

假设 `source` 是新数据，`target` 是要更新的可写数据。

```zenscript
val skills = source.copyOnly(["stats.fire.level", "stats.fire.xp"]);
val publicData = source.copyExcept(["Inventory"]);
target.mergeOnly(source, ["stats.fire.level"]);
target.mergeExcept(source, ["Inventory"]);
```

- `copyOnly` 只复制指定字段，`copyExcept` 复制其余字段。两者都返回独立副本。
- `mergeOnly` 只更新指定字段，`mergeExcept` 跳过指定字段。未选中的目标字段保持原值。
- 路径用点分隔，只能穿过 Compound。选择父节点会包含所有子字段。键名本身含点时用反斜杠转义，路径中不能有空段。

## 合并数据

`target.merge(source)` 保留目标独有的字段。同名 Compound 会合并其中的字段，其他同名值由来源覆盖，包括整个列表。无规则的 `deepMerge(source)` 效果相同。

需要为不同字段指定处理方式时，传入规则 Map。

```zenscript
target.deepMerge(source, {
    "stats": "merge",
    "history": "append",
    "owner": "keep",
    "obsolete": "remove"
});
```

| 规则 | 对目标字段的影响 |
| --- | --- |
| `merge` | 使用默认合并方式。 |
| `replace` | 用来源完整替换该字段，包括 Compound。 |
| `keep` | 已有值保持不变，缺失时才从来源补入。 |
| `remove` | 删除目标字段，即使来源中没有这个键。 |
| `append` | 追加到同类型列表或 Byte、Int、Long 数组末尾。 |
| `index` | 按列表下标更新。同位置的 Compound 合并字段，其他元素替换。来源多出的项追加，目标多出的项保留。 |

## 查找、合并和统计列表

列表下标从 0 开始，同一列表只能放同类型元素。

| 方法 | 用途 |
| --- | --- |
| `findString(key, value)`、`findInt(key, value)` | 返回首个匹配的 Compound，找不到返回 `null`。`findString` 可加第三个参数指定起始下标。 |
| `indexOfString(key, value)`、`indexOfInt(key, value)` | 返回首个匹配项的下标，找不到返回 `-1`。整数查找只匹配 Int 标签。 |
| `addCompound()`、`addCopy(entry)` | 在末尾创建并返回新条目，或追加已有条目的副本。 |
| `insertCompound(i, entry)`、`replaceCompound(i, entry)` | 插入或替换条目的副本。插入可用末尾位置，替换要求下标已存在。 |
| `removeAt(i)`、`clear()` | 删除一项或清空列表。要切换元素类型，建议删除父级的列表键后重建。 |

### 按标识符合并修饰符

```zenscript
val incoming = source.getList("Modifiers");
if (!isNull(incoming)) {
    val mods = target.getOrCreateList("Modifiers");
    mods.mergeByString(incoming, "identifier");
}
```

相同标识符的条目合并字段，原有顺序不变，新条目追加到末尾。整数标识符用 `mergeByInt(incoming, "id")`。两个列表中的每项都必须有指定的 String 或 Int 键。任一列表内有重复键值、缺键或类型错误时，合并会报错。

### 统计等级

```zenscript
val mods = target.getList("Modifiers");
if (!isNull(mods)) {
    val total = mods.compounds().sumOf(m => m.getInt("level"));
    print(total);
}
```

`compounds()` 可配合 [List 方法](COLLECTIONS.md) 处理 Compound 条目。修改可写条目会影响原列表，增删条目请用原列表的方法。`target.ints()` 返回当前层所有 Int 字段的独立 Map，修改它不会改动 `target`。

## 读写数组

```zenscript
val values as int[] = [10, 20, 30];
target.setIntArray("scores", values);
target.setIntAt("scores", 1, 25);
print(target.getIntAt("scores", 1)); // 25
```

`getIntArray` 返回副本，修改后需用 `setIntArray` 写回。只改一个元素时直接用 `setIntAt`。Byte 和 Long 数组有对应的同名方法，将 `Int` 换成 `Byte` 或 `Long` 即可。数组缺失、类型不符或下标越界时会报错。
