import mods.zenplus.math.IBigInteger;

val large = IBigInteger.create("9223372036854775807") + IBigInteger.one();
val ten = IBigInteger.ten();
print("ZP big " ~ large.toString() ~ ":" ~ (large % ten).intValueExact() ~ ":" ~ (large > ten) ~ ":" ~ IBigInteger.create("ff", 16).intValueExact());
