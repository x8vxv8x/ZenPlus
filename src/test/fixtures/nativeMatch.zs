import mods.zenplus.TypeSet;
import crafttweaker.entity.IEntity;

val red = <minecraft:wool:14>;
val white = <minecraft:wool:0>;
val tagged = red.withTag({level: 1});
print("ZP item " ~ red.isType(white) ~ ":" ~ red.isVariant(white) ~ ":" ~ red.isExact(tagged) ~ ":" ~ tagged.isAnyOf(<minecraft:stone>, white) ~ ":" ~ red.isIn(TypeSet.items(white)));
val stone = <blockstate:minecraft:stone>;
val dirt = <blockstate:minecraft:dirt>;
print("ZP block " ~ stone.isExact(stone) ~ ":" ~ stone.isType(dirt) ~ ":" ~ stone.isIn(TypeSet.blocks(stone)) ~ ":" ~ stone.block.isVariant(stone.block));

function checkNativeEntity(e as IEntity) {
    val zombie = <entity:minecraft:zombie>;
    print("ZP entity " ~ e.isType(zombie) ~ ":" ~ e.isInstanceOf(zombie) ~ ":" ~ e.isIn(TypeSet.entities(zombie)));
}
checkNativeEntity(null);
