import crafttweaker.item.IIngredient;
import crafttweaker.item.IItemStack;
function display(item as IIngredient) as string {
    if (item instanceof IItemStack && item.amount > 0) {
        return item.definition.id;
    }
    return "other";
}
val stack as IIngredient = <minecraft:stone>;
if (stack instanceof IItemStack) {
    print("ZP narrow " ~ stack.definition.id ~ ":" ~ display(stack) ~ ":" ~ display(<ore:ingotIron>));
}
