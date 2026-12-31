# 类型筛选、分流与条件解释

[返回索引](../README.md)

## 类型筛选与分流

```zenscript
val xs as any[] = [3, "x", 1, true, "y"];
val numbers = xs matching int; // [int]，按顺序得到 3 和 1
val groups = xs splitby { int => ints; string => words; else => rest; };
print(groups.ints.sum()); // 4
print(groups.rest.count()); // 1
```

数组、List 和 Map 值按源遍历顺序处理。`matching` 返回目标类型的 List。`splitby` 只遍历一次，每项进入首个匹配组，最后的 `else` 接收剩余项并保留源元素类型。组名必须唯一。匹配规则沿用 `as?`，不支持以泛型 List 或 Map 为匹配目标。见[分流用例](../../src/test/fixtures/partition.zs)。

## 条件解释

```zenscript
var hits = 0;
val why = explain { (hits++ == 1 && hits++ == 2) || hits++ == 1 };
print(why.result); // "true"
print(why.test1); // "skipped"，hits 最终为 2
```

`explain { 条件 }` 返回独立的 `string[string]`。按源码从左到右为逻辑与、逻辑或的叶子条件编号，`test0` 起记录 "true"、"false" 或 "skipped"，`at0` 起记录行号和列偏移。每个条件都要返回布尔值。条件执行出错时，`explain` 不会忽略错误。普通函数调用 `explain(x)` 保留原义。见[回归用例](../../src/test/fixtures/explain.zs)。
