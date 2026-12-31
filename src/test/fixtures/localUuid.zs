import mods.zenplus.PersistentAttributes;
function checkId(text as string, attrs as PersistentAttributes) {
    val fixed as uuid = "c4737c85-1220-4ac4-8530-e170e8b4902e";
    val dynamic as uuid = text;
    if (!isNull(attrs)) {
        attrs.set("generic.maxHealth", "bonus", 2.0, 0, "c4737c85-1220-4ac4-8530-e170e8b4902e");
        attrs.set("generic.maxHealth", "bonus", 2.0, 0, text);
        attrs.set("generic.maxHealth", "bonus", 2.0, 0, fixed);
        attrs.set("generic.maxHealth", "bonus", 3.0, 0, dynamic);
        attrs.remove("generic.maxHealth", fixed);
    }
    print("ZP uuid " ~ isNull(fixed) ~ ":" ~ isNull(dynamic));
}
checkId("c4737c85-1220-4ac4-8530-e170e8b4902e", null);
checkId("bad", null);
