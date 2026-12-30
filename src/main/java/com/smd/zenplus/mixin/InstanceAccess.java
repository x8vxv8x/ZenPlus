package com.smd.zenplus.mixin;

import com.smd.zenplus.compiler.Narrow;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import stanhebben.zenscript.type.ZenType;
import stanhebben.zenscript.parser.expression.ParsedExpression;
import stanhebben.zenscript.parser.expression.ParsedExpressionInstanceOf;

@Mixin(value = ParsedExpressionInstanceOf.class, remap = false)
public interface InstanceAccess extends Narrow.Test {
    @Accessor("base") ParsedExpression zenplus$base();
    @Accessor("type") ZenType zenplus$type();
}
