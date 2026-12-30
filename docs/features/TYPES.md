# 类型收窄、命名参数、推断与闭包

[返回索引](../README.md)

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

## 脚本函数命名参数

```zenscript
function digits(a as int, b as int = 4, c as int = 5) as int => a * 100 + b * 10 + c;
val n = digits(7, c: 9); // 749
var i = 1;
val m = digits(c: i++, a: i++); // 241，i 为 3
```

位置参数在前，命名参数用冒号。显式实参按书写顺序各求值一次，未指定的参数使用声明中的默认表达式。未知、重复、遗漏必填参数或在命名参数之后传位置参数会报告 ZP410。适用于 CRT 提供形参名的脚本静态函数。见[用例](../../src/test/fixtures/named.zs)。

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

在 if 语句的匹配分支和由短路保证匹配的右操作数中，稳定的函数参数与 val 可直接访问 Java 子类型的成员。var、重复读取的属性和提前返回后的后续语句仍需显式转换。见[用例](../../src/test/fixtures/narrow.zs)。

## 推断和闭包

显式声明的基本数值局部变量在初始化时按声明类型转换。例如 `var dmg as float = health * 0.2;` 先完成乘法，再转换为 float 存入局部变量。

传入 Java 数值回调的匿名函数省略返回类型时，返回值按接口签名转换。例如 float 回调中的 `return damage * 0.8;` 在乘法后转换回 float。见[回调用例](../../src/test/fixtures/damage.zs)。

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
