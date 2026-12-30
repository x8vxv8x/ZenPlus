# 大整数与高精度小数

[返回索引](../README.md) · [整数用例](../../src/test/fixtures/bigInteger.zs) · [小数用例](../../src/test/fixtures/decimal.zs)

计数超过 `long` 范围时用 `IBigInteger`。金额、比例和需要控制舍入的计算用 `IBigDecimal`。从字符串构造可以避免脚本先把字面量解析为有限精度的数值。

```zenscript
import mods.zenplus.math.IBigInteger;
import mods.zenplus.math.IBigDecimal;

val count = IBigInteger.create("9223372036854775807") + IBigInteger.one();
print(count.toString()); // 9223372036854775808
val third = count.toBigDecimal().divide(IBigDecimal.create("3"), 2, "HALF_UP");
print(third.toPlainString()); // 3074457345618258602.67
```

两个类型都不可变。用变量接收计算结果。二元运算要求两侧类型一致，需要小数结果时先把整数转换为小数。

| 用途 | 两种类型共用的接口 |
| --- | --- |
| 静态构造 | `zero()`、`one()`、`ten()`、`create(string)`、`valueOf(long)` |
| 四则与余数 | `+ - * / %` 对应 `add`、`subtract`、`multiply`、`divide`、`remainder` |
| 比较 | `==`、`!=`、`<`、`<=`、`>`、`>=`。`compareTo(other)` 返回负数、零或正数 |
| 其他运算 | `abs()`、`pow(int)`、`min(other)`、`max(other)` |
| 输出 | `toString()`、`intValueExact()`、`longValueExact()` |

## 除法与舍入

整数除法向零截断，`-7 / 3` 的整数商为 `-2`，余数为 `-1`。小数除法优先保留有限小数的精确值，循环小数采用 DECIMAL128 的 34 位有效数字和 HALF_EVEN 舍入。除数为零会抛出算术异常。

```zenscript
import mods.zenplus.math.IBigDecimal;

val one = IBigDecimal.one();
val three = IBigDecimal.create("3");
print((one / three).toPlainString());             // 0.3333333333333333333333333333333333
print(one.divide(three, 2, "HALF_UP").toPlainString()); // 0.33
print(IBigDecimal.create("2.5").setScale(0, "HALF_EVEN").toPlainString()); // 2
```

`divide(divisor, scale, rounding)` 直接指定商的小数位数。`setScale(scale, rounding)` 调整已有结果。模式名区分大小写。

| 模式 | 行为 |
| --- | --- |
| DOWN / UP | 向零 / 远离零 |
| FLOOR / CEILING | 向负无穷 / 正无穷 |
| HALF_UP / HALF_DOWN / HALF_EVEN | 取最近值，恰好居中时分别远离零、向零、取偶数 |
| UNNECESSARY | 需要舍入时抛出异常 |

## 转换与迁移

- `IBigInteger.create("ff", 16)` 得到 255，`toString(16)` 输出 `ff`。常用进制范围为 2 到 36。`toBigDecimal()` 精确转换整数。
- `toBigInteger()` 向零截断。`toBigIntegerExact()` 遇到非零小数部分会失败。`intValueExact()` 和 `longValueExact()` 还会检查目标范围。
- 小数 `toString()` 可能使用科学计数法。`toPlainString()` 输出普通十进制文本，`toStringScale0()` 截断小数并返回字符串。
- 旧路径 `mods.zenplus.IBigInteger` 和 `mods.zenplus.IBigDecimal` 需要加入 `math`。旧版 `CrTBigInteger`、`CrTBigDecimal`、`CrTMathContext`、`CrTRoundingMode` 已移除。将静态调用 `CrTBigInteger.add(a, b)` 改为包装值的 `a + b`，舍入模式直接传字符串。旧静态工具的部分方法没有对应包装接口。
- 小数相等按数值判断，`0.50` 与 `0.5` 相等。依赖旧版小数除法截断行为的脚本可改用 `a.divide(b, 0, "DOWN")`。
