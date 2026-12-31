import zenplus.test.CallbackProbe;
import mods.zenplus.nbt.NBTCompound;

function chainProbe(n as NBTCompound, k as string) as int {
    n.getOrCreateCompound(k).getOrCreateCompound("b").setInt("v", 3);
    n.getCompound(k).getCompound("b").addInt("v", 2);
    n.getOrCreateList("mods").addCompound().setInt("id", 1);
    n.getList("mods").findInt("id", 1).setString("name", "fire");
    n.getList("mods").findString("name", "fire").addInt("id", 1);
    return n.getCompound(k).getCompound("b").getInt("v") + n.getList("mods").getCompound(0).getInt("id");
}
function chainProbeDepth(n as NBTCompound) as int {
    var total as int = 0;
    n.getOrCreateCompound("x").setInt("v", 1);
    total += n.getCompound("x").getInt("v");
    n.getOrCreateCompound("x").getOrCreateCompound("x").getOrCreateCompound("x").setInt("v", 3);
    total += n.getCompound("x").getCompound("x").getCompound("x").getInt("v");
    n.getOrCreateCompound("x").getOrCreateCompound("x").getOrCreateCompound("x").getOrCreateCompound("x").getOrCreateCompound("x").setInt("v", 5);
    total += n.getCompound("x").getCompound("x").getCompound("x").getCompound("x").getCompound("x").getInt("v");
    n.getOrCreateCompound("x").getOrCreateCompound("x").getOrCreateCompound("x").getOrCreateCompound("x").getOrCreateCompound("x").getOrCreateCompound("x").getOrCreateCompound("x").getOrCreateCompound("x").getOrCreateCompound("x").getOrCreateCompound("x").setInt("v", 10);
    total += n.getCompound("x").getCompound("x").getCompound("x").getCompound("x").getCompound("x").getCompound("x").getCompound("x").getCompound("x").getCompound("x").getCompound("x").getInt("v");
    return total;
}
function inlineProbe(n as NBTCompound) as int {
    n.getList("mods").compounds().forEach(m => m.addInt("id", 1));
    if (!n.getList("mods").compounds().any(m => m.hasKey("id"))) return -1;
    return n.getList("mods").compounds().sumOf(m => m.getInt("id"));
}
val root = NBTCompound.create();
val value = chainProbe(root, "a");
val mods = root.getList("mods").compounds();
val total = mods.sumOf(m => m.getInt("id"));
val fields as string[] = ["a.b.v"];
val part = root.copyOnly(fields);
val rules as string[string] = {"a":"merge"};
root.deepMerge(part, rules);
print("ZP nbt chain " ~ value ~ ":" ~ total ~ ":" ~ part.getCompound("a").getCompound("b").getInt("v"));
print("ZP nbt bytecode " ~ CallbackProbe.checkNBT());
val selected = root.copyOnly(["a.b.v", "a.b.extra"]);
root.deepMerge(selected, {"a":"merge"});
print("ZP nbt plan " ~ selected.getCompound("a").getCompound("b").getInt("v"));
print("ZP nbt depth " ~ chainProbeDepth(root) ~ ":" ~ inlineProbe(root));

function perfreadchain1(n as NBTCompound, k as string) as int {
    return n.getCompound("x").getInt("v");
}

function perfwritechain1(n as NBTCompound, k as string) as int {
    n.getCompound("x").addInt("v", 1);
    return n.getCompound("x").getInt("v");
}

function perfreadlocals1(n as NBTCompound, k as string) as int {
    val p1 = n.getCompound("x");
    return p1.getInt("v");
}

function perfwritelocals1(n as NBTCompound, k as string) as int {
    val p1 = n.getCompound("x");
    p1.addInt("v", 1);
    return p1.getInt("v");
}

function perfreaddynamic1(n as NBTCompound, k as string) as int {
    return n.getCompound(k).getInt("v");
}

function perfwritedynamic1(n as NBTCompound, k as string) as int {
    n.getCompound(k).addInt("v", 1);
    return n.getCompound(k).getInt("v");
}

function perfreadchain3(n as NBTCompound, k as string) as int {
    return n.getCompound("x").getCompound("x").getCompound("x").getInt("v");
}

function perfwritechain3(n as NBTCompound, k as string) as int {
    n.getCompound("x").getCompound("x").getCompound("x").addInt("v", 1);
    return n.getCompound("x").getCompound("x").getCompound("x").getInt("v");
}

function perfreadlocals3(n as NBTCompound, k as string) as int {
    val p1 = n.getCompound("x");
    val p2 = p1.getCompound("x");
    val p3 = p2.getCompound("x");
    return p3.getInt("v");
}

function perfwritelocals3(n as NBTCompound, k as string) as int {
    val p1 = n.getCompound("x");
    val p2 = p1.getCompound("x");
    val p3 = p2.getCompound("x");
    p3.addInt("v", 1);
    return p3.getInt("v");
}

function perfreaddynamic3(n as NBTCompound, k as string) as int {
    return n.getCompound(k).getCompound(k).getCompound(k).getInt("v");
}

function perfwritedynamic3(n as NBTCompound, k as string) as int {
    n.getCompound(k).getCompound(k).getCompound(k).addInt("v", 1);
    return n.getCompound(k).getCompound(k).getCompound(k).getInt("v");
}

function perfreadchain5(n as NBTCompound, k as string) as int {
    return n.getCompound("x").getCompound("x").getCompound("x").getCompound("x").getCompound("x").getInt("v");
}

function perfwritechain5(n as NBTCompound, k as string) as int {
    n.getCompound("x").getCompound("x").getCompound("x").getCompound("x").getCompound("x").addInt("v", 1);
    return n.getCompound("x").getCompound("x").getCompound("x").getCompound("x").getCompound("x").getInt("v");
}

function perfreadlocals5(n as NBTCompound, k as string) as int {
    val p1 = n.getCompound("x");
    val p2 = p1.getCompound("x");
    val p3 = p2.getCompound("x");
    val p4 = p3.getCompound("x");
    val p5 = p4.getCompound("x");
    return p5.getInt("v");
}

function perfwritelocals5(n as NBTCompound, k as string) as int {
    val p1 = n.getCompound("x");
    val p2 = p1.getCompound("x");
    val p3 = p2.getCompound("x");
    val p4 = p3.getCompound("x");
    val p5 = p4.getCompound("x");
    p5.addInt("v", 1);
    return p5.getInt("v");
}

function perfreaddynamic5(n as NBTCompound, k as string) as int {
    return n.getCompound(k).getCompound(k).getCompound(k).getCompound(k).getCompound(k).getInt("v");
}

function perfwritedynamic5(n as NBTCompound, k as string) as int {
    n.getCompound(k).getCompound(k).getCompound(k).getCompound(k).getCompound(k).addInt("v", 1);
    return n.getCompound(k).getCompound(k).getCompound(k).getCompound(k).getCompound(k).getInt("v");
}

function perfreadchain10(n as NBTCompound, k as string) as int {
    return n.getCompound("x").getCompound("x").getCompound("x").getCompound("x").getCompound("x").getCompound("x").getCompound("x").getCompound("x").getCompound("x").getCompound("x").getInt("v");
}

function perfwritechain10(n as NBTCompound, k as string) as int {
    n.getCompound("x").getCompound("x").getCompound("x").getCompound("x").getCompound("x").getCompound("x").getCompound("x").getCompound("x").getCompound("x").getCompound("x").addInt("v", 1);
    return n.getCompound("x").getCompound("x").getCompound("x").getCompound("x").getCompound("x").getCompound("x").getCompound("x").getCompound("x").getCompound("x").getCompound("x").getInt("v");
}

function perfreadlocals10(n as NBTCompound, k as string) as int {
    val p1 = n.getCompound("x");
    val p2 = p1.getCompound("x");
    val p3 = p2.getCompound("x");
    val p4 = p3.getCompound("x");
    val p5 = p4.getCompound("x");
    val p6 = p5.getCompound("x");
    val p7 = p6.getCompound("x");
    val p8 = p7.getCompound("x");
    val p9 = p8.getCompound("x");
    val p10 = p9.getCompound("x");
    return p10.getInt("v");
}

function perfwritelocals10(n as NBTCompound, k as string) as int {
    val p1 = n.getCompound("x");
    val p2 = p1.getCompound("x");
    val p3 = p2.getCompound("x");
    val p4 = p3.getCompound("x");
    val p5 = p4.getCompound("x");
    val p6 = p5.getCompound("x");
    val p7 = p6.getCompound("x");
    val p8 = p7.getCompound("x");
    val p9 = p8.getCompound("x");
    val p10 = p9.getCompound("x");
    p10.addInt("v", 1);
    return p10.getInt("v");
}

function perfreaddynamic10(n as NBTCompound, k as string) as int {
    return n.getCompound(k).getCompound(k).getCompound(k).getCompound(k).getCompound(k).getCompound(k).getCompound(k).getCompound(k).getCompound(k).getCompound(k).getInt("v");
}

function perfwritedynamic10(n as NBTCompound, k as string) as int {
    n.getCompound(k).getCompound(k).getCompound(k).getCompound(k).getCompound(k).getCompound(k).getCompound(k).getCompound(k).getCompound(k).getCompound(k).addInt("v", 1);
    return n.getCompound(k).getCompound(k).getCompound(k).getCompound(k).getCompound(k).getCompound(k).getCompound(k).getCompound(k).getCompound(k).getCompound(k).getInt("v");
}

function perfInline(n as NBTCompound, k as string) as int {
    return n.getList("mods").compounds().sumOf(m => m.getInt("v"));
}
function perfGeneric(n as NBTCompound, k as string) as int {
    val mods = n.getList("mods").compounds();
    return mods.sumOf(m => m.getInt("v"));
}
function perfFixed(n as NBTCompound, k as string) as int {
    return n.copyOnly(["x.v", "x.y"]).getCompound("x").getInt("v");
}
function perfDynamic(n as NBTCompound, k as string) as int {
    val paths as string[] = [k ~ ".v", k ~ ".y"];
    return n.copyOnly(paths).getCompound("x").getInt("v");
}
