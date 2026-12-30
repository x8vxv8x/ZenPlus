# ZenPlus 0.1.0 功能 Wiki

在 Minecraft 1.12.2 的 CraftTweaker 4.1.20.719、ZenUtils 1.29.2、MixinBooter 11.18 环境开发。参见[开发计划](PLAN.md)。

## 幂运算

```zenscript
val area as double = 3 ** 2;
val chain = 2 ** 3 ** 2; // 512
val price = 3.0 * 2 ** 3 + 1.0; // 25
val signed = -2 ** 2; // 4，CRT 将 -2 识别为负数字面量
val inverse = 2 ** (-1); // 0.5
```

两个星号必须相邻。幂从右向左结合，优先于乘除。负底数请写成 `(-2) ** 2`。左右操作数按顺序各求值一次，转换为 double 后调用 Java Math.pow，结果始终为 double。大整数可能损失精度，负数的非整数次幂可能返回 NaN。暂不支持 **=。

## 安全访问和分支表达式

```zenscript
function describe(value as any) as string {
    val text = value as? string ?? return "missing";
    return when {
        text == "" => "empty";
        else => text;
    };
}
val xs as int[] = [2, 4];
val last = xs?[-1] ?? 0;
val label = when (last) {
    2, 4 => "even";
    else => "other";
};
val size = if (last > 0) { 1 } else { 0 };
```

`as?` 在运行时检查类型，失败返回 null。数组、List 和字符串的 `?[]` 支持从末尾计数，越界返回 null。Map 按键查找。基本类型结果会装箱。函数中可以在局部变量初始化时用 `?? return` 提前退出。

if 表达式每个分支放一个表达式。when 支持无目标条件和有目标的等值匹配，目标只求值一次，分支按顺序选择，最后必须有 else。参见[客户端样例](../src/test/fixtures/safe.zs)。

## 类型筛选与分流

```zenscript
val xs as any[] = [3, "x", 1, true, "y"];
val numbers = xs matching int; // [int]，按顺序得到 3 和 1
val groups = xs splitby { int => ints; string => words; else => rest; };
print(groups.ints.sum()); // 4
print(groups.rest.count()); // 1
```

数组、List 和 Map 值按源遍历顺序处理。`matching` 返回目标类型的 List。`splitby` 只遍历一次，每项进入首个匹配组，最后的 `else` 接收剩余项并保留源元素类型。组名必须唯一。匹配规则沿用 `as?`，不支持以泛型 List 或 Map 为匹配目标。见[分流用例](../src/test/fixtures/partition.zs)。

## 条件解释

```zenscript
var hits = 0;
val why = explain { (hits++ == 1 && hits++ == 2) || hits++ == 1 };
print(why.result); // "true"
print(why.test1); // "skipped"，hits 最终为 2
```

`explain { 条件 }` 返回独立的 `string[string]`。按源码从左到右为逻辑与、逻辑或的叶子条件编号，`test0` 起记录 "true"、"false" 或 "skipped"，`at0` 起记录行号和列偏移。叶子要求 bool 或装箱布尔值，条件中的异常继续抛出。普通函数调用 `explain(x)` 保留原义。见[回归用例](../src/test/fixtures/explain.zs)。

## 脚本函数命名参数

```zenscript
function digits(a as int, b as int = 4, c as int = 5) as int => a * 100 + b * 10 + c;
val n = digits(7, c: 9); // 749
var i = 1;
val m = digits(c: i++, a: i++); // 241，i 为 3
```

位置参数在前，命名参数用冒号。显式实参按书写顺序各求值一次，未指定的参数使用声明中的默认表达式。未知、重复、遗漏必填参数或在命名参数之后传位置参数会报告 ZP410。适用于 CRT 提供形参名的脚本静态函数。见[用例](../src/test/fixtures/named.zs)。

## 分支类型收窄

```zenscript
import crafttweaker.item.IIngredient;
import crafttweaker.item.IItemStack;
function display(item as IIngredient) as string {
    if (item instanceof IItemStack && item.amount > 0) {
        return item.definition.id;
    }
    return "other";
}
```

在 if 语句的匹配分支和由短路保证匹配的右操作数中，稳定的函数参数与 val 可直接访问 Java 子类型的成员。var、重复读取的属性和提前返回后的后续语句仍需显式转换。见[用例](../src/test/fixtures/narrow.zs)。

## 类型、函数和数字

在任意 `.zs` 文件中直接使用。别名按声明顺序解析，支持数组后缀、函数签名和块内遮蔽。同一作用域重复声明由 CRT 报错。直接递归会报 ZP301，前向引用按未知类型处理。

```zenscript
typealias Amount = int;
typealias Numbers = Amount[];
function square(n as Amount) as Amount => n * n;
val twice as function(int)int = n => n * 2;
var index = 0b1_0;
val previous = index++; // 2，index 变为 3
val current = --index;  // 2
val limit = 1_024;
```

二进制数使用小写 `0b`。十进制、二进制整数允许在数字之间放单个下划线。前后置 `++` 和 `--` 要求可写的数值目标，后置返回旧值。索引和接收者只求值一次，短路跳过的分支不会执行更新。

## 数组

数组元素更新可与幂运算组合。见 [组合用例](../src/test/fixtures/foundation.zs)。

```zenscript
val a as int[] = [2, 3];
var i = 0;
val n = a[i++]++ ** ++a[i++]; // 2 ** 4 得到 16.0，i 为 2，a 为 [3, 4]
```

```zenscript
val values as Numbers = [1, 2, 3, 4];
val labels = values.filter(v => v % 2 == 0).map(v => "n" ~ square(v));
print(labels.joinToString(",")); // n4,n16
val doubled = values.map(twice);
val next = values.map(function(v as int) as int { return v + 1; });
```

回调接受表达式箭头、块体箭头、CRT 匿名函数或函数变量。箭头的元素类型来自接收者，`map` 结果类型来自函数体。也可使用 `values.map(::square)`。

|调用|行为|
|---|---|
|`map(f)`、`filter(p)`|返回新数组，过滤保留顺序和元素类型|
|`take(n)`、`drop(n)`|取前 n 个或跳过前 n 个，n 限制在 0 到数组长度之间|
|`any(p)`、`all(p)`、`none(p)`|结果确定后立即停止，空数组分别返回 false、true、true|
|`count(p)`、`sumOf(f)`|统计命中数或数值之和，空数组返回零|
|`forEach(f)`|依次执行回调，返回 void|
|`joinToString(separator)`|按指定分隔符连接，空数组返回空串|

## 推断和闭包

显式声明的基本数值局部变量在初始化时按声明类型转换。例如 `var dmg as float = health * 0.2;` 先完成乘法，再转换为 float 存入局部变量。

传入 Java 数值回调的匿名函数省略返回类型时，返回值按接口签名转换。例如 float 回调中的 `return damage * 0.8;` 在乘法后转换回 float。见[回调用例](../src/test/fixtures/damage.zs)。

混合数值的算术、三元分支和无目标类型的数组采用较宽的数值类型，引用数组继续沿用 ZenUtils 的公共类型推断。空数组应提供上下文。单表达式函数可以省略返回类型，递归或前向引用请显式声明返回类型。

```zenscript
function scaled(n as int) => n + 0.5;
val mixed = [1, 2.5, 3]; // double[]
val zero = () => 9;
val add = (a as int, b as int) => a + b;
val curry as function(int)function(int)int = x => y => x + y;
val plusFive = curry(5);
val mapped = mixed.map(x => {
    val y = x * 2;
    return y + 1;
});
```

参数类型可由目标签名推断。没有目标签名时需要为每个参数写 `as`。块体用 `return` 返回值；复杂分支建议标出目标函数类型，确保每条路径都返回。保存的闭包遵循 CRT 捕获语义，跨调用共享可变状态可显式捕获数组。集合表达式箭头可直接访问外层局部变量。

## 数组、List 和 Map

```zenscript
val list as [int] = [1, 2, 3];
val total = list.map(x => x + 1).filter(x => x > 2).fold(0, (s, x) => s + x);
val dict as int[string] = {"filter": 2, "b": 4};
val doubled = dict.mapValues((k, v) => v * 2);
val sum = dict.fold(0, (s, k, v) => s + v);
val zipped = [1, 2, 3].zip(list, (a, b) => a + b);
```

数组和 List 的回调接收元素，Map 回调依次接收键和值。带索引的回调将从零开始的索引放在最前。Map 的普通属性读取保留键访问语义。数组映射产生数组，List 和 Map 映射产生 List。Map 过滤保留键值，遍历顺序取决于源 Map。

|操作|约定|
|---|---|
|`mapIndexed`、`forEachIndexed`、`mapNotNull`、`filterNot`、`filterNotNull`|带索引处理、跳过空结果或反向筛选|
|`fold(seed, f)`、`reduce(f)`|累加器排第一。空集合 fold 返回初值，reduce 抛出 NoSuchElementException|
|`zip(other, f)`|数组和 List 按较短输入配对，回调接收两个元素|
|`flatMap`、`flatten`|展开一层数组或 List|
|`groupBy`、`associateBy`、`mapKeys`、`mapValues`|分组值是 List，关联时重复键保留最后的值，后两项仅用于 Map|
|`distinct`、`distinctBy`、`sortedBy`、`sortedByDescending`|去重保留首次出现，排序要求键可以相互比较|
|`takeWhile`、`dropWhile`|按谓词截取或跳过连续前缀|
|`first`、`last`、`firstOrNull`、`lastOrNull`、`find`|find 需要谓词，其他可省略。无匹配时 first、last 抛错，其余返回 null|
|`sum()`、`count()`、`toList()`、`toArray()`|数字求和、元素计数和容器转换。Map 转换取值序列|
