function explain(n as int) as int => n + 2;
var hits = 0;
val why = explain { (hits++ == 1 && hits++ == 2) || hits++ == 1 };
print("ZP explain " ~ why.result ~ ":" ~ why.test0 ~ ":" ~ why.test1 ~ ":" ~ why.test2 ~ ":" ~ hits);
val next = explain { hits == 2 || [1][hits] > 0 };
print("ZP skipped " ~ next.test1 ~ ":" ~ why.test0 ~ ":" ~ explain(3));
