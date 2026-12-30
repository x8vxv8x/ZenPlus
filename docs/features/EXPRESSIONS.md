# 幂运算、安全访问与分支表达式

[返回索引](../README.md)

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

if 表达式每个分支放一个表达式。when 支持无目标条件和有目标的等值匹配，目标只求值一次，分支按顺序选择，最后必须有 else。参见[客户端样例](../../src/test/fixtures/safe.zs)。
