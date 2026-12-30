import zenplus.test.CallbackProbe;
val armor = CallbackProbe.run(function(damage, active) {
    if (active) {
        return damage * 0.8;
    }
    return damage * (1 - 0.1f);
}, true);
val tool = CallbackProbe.run(function(damage, active) {
    if (active) return damage * 1.25;
    return damage;
}, true);
val unchanged = CallbackProbe.run(function(damage, active) {
    if (active) return damage * 1.33;
    return damage;
}, false);
print("ZP damage " ~ armor ~ ":" ~ tool ~ ":" ~ unchanged);
val blocked = CallbackProbe.run(function(health, active) {
    var result as float = 0.0f;
    if (active) {
        if (health > 0.0f) {
            var dmg as float = health * 0.2;
            result = dmg;
        }
    }
    return result;
}, true);
val height = CallbackProbe.run(function(damage, active) {
    var y as double = damage as double;
    var mtp as float = 0.02f * (y - 5.0);
    if (active) return mtp;
    return damage;
}, true);
print("ZP locals " ~ blocked ~ ":" ~ height);
