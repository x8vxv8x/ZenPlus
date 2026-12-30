import mods.zenplus.math.IBigDecimal;
import mods.zenplus.math.IBigInteger;

val half = IBigDecimal.one() / IBigDecimal.create("2");
val three = IBigDecimal.create("3");
val rounded = IBigDecimal.one().divide(three, 2, "HALF_UP");
val large = IBigInteger.create("9223372036854775808").toBigDecimal();
print("ZP decimal " ~ half.toPlainString() ~ ":" ~ rounded.toPlainString() ~ ":" ~ (half == IBigDecimal.create("0.50")) ~ ":" ~ large.toBigIntegerExact().toString());
print("ZP third " ~ (IBigDecimal.one() / three).toPlainString());
