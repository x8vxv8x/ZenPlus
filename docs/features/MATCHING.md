# 物品、方块和实体匹配

[返回索引](../README.md) · [查看客户端用例](../../src/test/fixtures/nativeMatch.zs)

只判断种类用 `isType`。例如，判断任意颜色的羊毛时，目标可以直接写白色羊毛。要区分颜色用 `isVariant`，还要检查标签则用 `isExact`。

```zenscript
import mods.zenplus.TypeSet;

val white = <minecraft:wool:0>;
val red = <minecraft:wool:14>;
val tagged = red.withTag({level: 1});
print(red.isType(white));          // true
print(red.isVariant(white));       // false
print(red.isVariant(tagged));      // true
print(red.isExact(tagged));        // false

val allowed = TypeSet.items(white, <minecraft:stone>);
print(tagged.isIn(allowed));       // true
```

| 接收对象 | 单个目标 | isType | isVariant | isExact |
| --- | --- | --- | --- | --- |
| IItemStack | IItemStack | Item | Item 和 damage | 再比较完整 NBT |
| IBlock | IBlock | Block | Block 和 Meta | 无 |
| IBlockState | IBlockState | Block | Block 和状态对应的 Meta | 完整状态 |
| IEntity | IEntityDefinition | 精确 Java 类 | 无 | 无 |

物品匹配一律忽略数量。damage 也可能表示耐久损耗。`isVariant` 和 `isExact` 对 damage 做数值比较，`:*` 没有通配效果。空栈和空目标匹配失败。需要矿辞或配方条件时继续使用 CraftTweaker 的 `matches`。

## 方块与状态

```zenscript
import mods.zenplus.TypeSet;

val stone = <blockstate:minecraft:stone>;
val dirt = <blockstate:minecraft:dirt>;
val ground = TypeSet.blocks(stone, dirt);
print(stone.isAnyOf(stone, dirt)); // true
print(stone.block.isIn(ground));   // true
```

`TypeSet.blocks` 接收方块状态，生成的集合可供方块和方块状态共用。只有 `IBlock` 时，用 `stone.block` 这类方块对象作为单个目标。某些状态属性无法编码进 Meta，需比较完整状态时保留 `IBlockState`。这些方法都不读取方块实体的库存或机器数据。

## 实体与批量查询

```zenscript
import crafttweaker.entity.IEntity;
import mods.zenplus.TypeSet;

function inspectMob(e as IEntity, targets as TypeSet) {
    val zombie = <entity:minecraft:zombie>;
    print(e.isType(zombie));
    print(e.isInstanceOf(zombie));
    print(e.isIn(targets));
}
```

在事件外构建 `TypeSet.entities(<entity:minecraft:zombie>, <entity:minecraft:skeleton>)`，将集合与事件中的实体传给函数。尸壳继承僵尸类，因此三次判断依次为 `false`、`true`、`false`。若多个注册项共用同一个 Java 类，类型比较无法区分它们。`e.registryName` 通过 Forge 反查注册名，找不到时返回 `null`。

四种接收对象均支持 `isAnyOf(a, b, ...)` 和 `isIn(set)`。前者逐项检查，适合少量目标。后者使用原生对象身份集合，平均查询复杂度为 O(1)。集合只记录类型，重复目标会合并。循环中复用集合可以省去每次构建的成本。
