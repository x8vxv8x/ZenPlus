# 玩家持久化属性修饰符

[返回索引](../README.md)

通过 `player.persistentAttributes` 管理需要跨登录、死亡重生和维度切换保留的属性加成。只在奖励发放、数值变化或撤销时调用，无需在每个 tick 移除再添加。

请在服务端事件中从当前玩家获取 `player.persistentAttributes`。如果返回 `null`，请跳过本次操作。玩家重生后需要重新获取。

## 示例

下面两个函数可分别在获得和失去生命加成时调用。固定 UUID 让后续调用能找到同一条记录。将 25.0 改为 30.0 后再次调用 `grantLivingDew`，加成会更新为 30 点。

```zenscript
import crafttweaker.player.IPlayer;

function grantLivingDew(player as IPlayer) as void {
    val id as uuid = "c4737c85-1220-4ac4-8530-e170e8b4902e";
    val attrs = player.persistentAttributes;
    if (isNull(attrs)) return;

    attrs.set("generic.maxHealth",
        "cot_living_dew", 25.0, 0, id
    );
}

function revokeLivingDew(player as IPlayer) as void {
    val id as uuid = "c4737c85-1220-4ac4-8530-e170e8b4902e";
    val attrs = player.persistentAttributes;
    if (isNull(attrs)) return;

    attrs.remove("generic.maxHealth", id);
    if (player.health > player.maxHealth) {
        player.health = player.maxHealth;
    }
}
```

## 方法

`name` 是属性名字符串（如 `generic.maxHealth`），`uuid` 是原生 UUID 类型的局部变量，`modifier` 是 CrT 的 `AttributeModifier`。查询和清理的范围是当前玩家由 ZenPlus 管理的记录。

| 方法 | 返回类型 | 行为 |
| --- | --- | --- |
| `add(name, modifier)` | `bool` | 仅新增。该属性已有相同 UUID 的加成 时返回 false。 |
| `set(name, modifierName, amount, operation, uuid)` | `bool` | 添加或覆盖。名称不能为空，运算类型为 0、1 或 2。已有记录复用 UUID。 |
| `has(name, uuid)` | `bool` | 检查这条加成是否由 ZenPlus 管理。 |
| `get(name, uuid)` | `AttributeModifier` | 返回记录的副本，找不到时返回 null。 |
| `getAll(name)` | `AttributeModifier[]` | 返回该属性的修饰符副本数组，没有记录时为空数组。 |
| `remove(name, uuid)` | `bool` | 移除指定加成，未找到时返回 `false`。 |
| `clear(name)` | `void` | 清除该属性的所有由 ZenPlus 管理的加成。 |
| `clearAll()` | `void` | 清除所有属性的由 ZenPlus 管理的加成。 |

## 如何选择运算方式

| `operation` | 效果 | 示例 |
| --- | --- | --- |
| `0` | 直接增加固定数值 | `25.0` 增加 25 点生命上限。 |
| `1` | 按固定加成后的数值计算比例，同类比例相加 | 两个 `0.1` 合计增加 20%。 |
| `2` | 按当前结果逐次相乘 | 两个 `0.1` 依次乘以 1.1，合计增加 21%。 |

## 更新同一条加成

每种独立加成都要使用自己的固定 UUID。再次用相同的属性名和 UUID 调用 `set` 即可更新数值，无需先删除。只想新增、避免覆盖已有加成时用 `add`。

```zenscript
val attrs = player.persistentAttributes;
if (!isNull(attrs)) {
    attrs.set("generic.maxHealth", "bonus", 30.0, 0,
        "c4737c85-1220-4ac4-8530-e170e8b4902e");
}
```

- `set` 也能直接接收 UUID 字符串。请使用标准小写格式，分组长度为 8-4-4-4-12。传入无效字符串时返回 `false`。
- 查询和删除时，按上方示例声明 `val id as uuid`，无需导入。动态字符串转换失败时得到 `null`。
- 属性未注册、数值为无穷大或 NaN 时，`add` 和 `set` 返回 `false`。
- 同一属性下，`set` 和重生恢复可能覆盖其他来源使用相同 UUID 的加成。请勿共用 UUID。

## 加成什么时候会消失

加成会在重新登录、死亡重生和切换维度后保留。其他脚本移除或替换加成后，ZenPlus 不会自动补发。要重新发放，请再次调用 `set`。如果通过 CrT 将实际加成的 `saved` 设为 `false`，下次读档时该加成会消失。
