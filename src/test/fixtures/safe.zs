function describe(value as any) as string {
    val text = value as? string ?? return "missing";
    return when {
        text == "" => "empty";
        else => text;
    };
}
val a as int[] = [2, 4];
val list as [int] = [3, 5];
val dict as int[string] = {"a": 7};
var i = 1;
val matched = when (i++) {
    0 => "zero";
    1, 2 => "hit";
    else => "miss";
};
val yes = if (true) { 1 } else { i++ };
print("ZP branch " ~ matched ~ ":" ~ i ~ ":" ~ yes);
print("ZP safe " ~ (a?[-1] ?? 0) ~ ":" ~ (a?[9] ?? 6) ~ ":" ~ (list?[0] ?? 0) ~ ":" ~ (dict?["a"] ?? 0) ~ ":" ~ ("abc"?[-1] ?? "x"));
val hello as any = "hello";
val number as any = 42;
print("ZP cast " ~ describe(hello) ~ ":" ~ describe(number));
print("ZP direct " ~ describe("hello") ~ ":" ~ describe(42));
print("ZP numeric " ~ (number as? int ?? 0) ~ ":" ~ (hello as? int ?? 7));
