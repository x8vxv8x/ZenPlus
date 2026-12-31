# 玩家持久化属性修饰符

通过 `player.persistentAttributes` 管理需要跨登录、死亡重生和维度切换保留的属性加成。只在奖励发放、数值变化或撤销时调用，无需在每个 tick 移除再添加。

该属性扩展自 `crafttweaker.player.IPlayer`，返回 `mods.zenplus.PersistentAttributes`。仅服务端可用，客户端或玩家能力不可用时返回 `null`。每次从事件中的当前玩家获取，避免跨重生缓存旧对象。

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
| `add(name, modifier)` | `bool` | 仅新增。托管记录或当前属性实例已有同 UUID 时返回 false。 |
| `set(name, modifierName, amount, operation, uuid)` | `bool` | 添加或覆盖。名称不能为空，运算类型为 0、1 或 2。已有记录复用 UUID。 |
| `has(name, uuid)` | `bool` | 检查是否有托管记录。 |
| `get(name, uuid)` | `AttributeModifier` | 返回记录的副本，找不到时返回 null。 |
| `getAll(name)` | `AttributeModifier[]` | 返回该属性的修饰符副本数组，没有记录时为空数组。 |
| `remove(name, uuid)` | `bool` | 删除记录并移除匹配的运行时修饰符，无记录时返回 false。 |
| `clear(name)` | `void` | 清除该属性的全部托管记录及匹配的修饰符。 |
| `clearAll()` | `void` | 清除所有属性的托管记录及匹配的修饰符。 |


属性未注册或数值非有限时，`add` 和 `set` 返回 false。每种独立加成应使用自己的固定 UUID。`set` 和恢复操作会覆盖同一属性下相同 UUID 的修饰符，包括其他来源的同 UUID 修饰符。

局部变量用 `val id as uuid = "c4737c85-1220-4ac4-8530-e170e8b4902e";` 声明，无需导入。固定字面量在编译时校验并拆为两个 long，执行声明时构造 UUID。动态字符串在执行声明时解析，格式无效返回 null。仅接受标准小写格式（8-4-4-4-12）。属性接口直接接收 uuid。

## 高频数值更新

可直接写 `attrs.set("generic.maxHealth", "bonus", amount, 0, "c4737c85-1220-4ac4-8530-e170e8b4902e");`。属性名和 UUID 都是固定字符串时，脚本调用点可复用原生 UUID 和已知原版属性定义。模组属性按当前玩家属性表查找。动态 UUID 字符串在调用时解析，无效值返回 false。

重复调用 `set` 即可。内容相同会跳过刷新，仅数值变化时原版属性实例原地更新。若只希望更新已托管的加成，先用 `has` 检查。自定义属性实例仍使用移除再添加。

## 保存与恢复

玩家能力通过对象引用标记托管关系，运行时与原版属性表共享同一个修饰符。登录从 NBT 恢复，Clone 直接迁移仍在生效的托管对象，重生与维度切换时检查引用。外部移除或替换后不会自动补回。需要重新发放时调用 `set`。
