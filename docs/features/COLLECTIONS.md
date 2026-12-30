# 数组、List 和 Map

[返回索引](../README.md)

## 数组

数组元素更新可与幂运算组合。见 [组合用例](../../src/test/fixtures/foundation.zs)。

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
