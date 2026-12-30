function digits(a as int, b as int = 4, c as int = 5) as int => a * 100 + b * 10 + c;
var i = 1;
val first = digits(c: i++, a: i++);
print("ZP named " ~ first ~ ":" ~ i ~ ":" ~ digits(7, c: 9) ~ ":" ~ digits(1, 2, 3));
