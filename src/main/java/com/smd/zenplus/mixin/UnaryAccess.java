package com.smd.zenplus.mixin;

import com.smd.zenplus.compiler.Narrow;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import stanhebben.zenscript.annotations.OperatorType;
import stanhebben.zenscript.parser.expression.ParsedExpression;
import stanhebben.zenscript.parser.expression.ParsedExpressionUnary;

@Mixin(value = ParsedExpressionUnary.class, remap = false)
public interface UnaryAccess extends Narrow.Unary {
    @Accessor("value") ParsedExpression zenplus$value();
    @Accessor("operator") OperatorType zenplus$operator();
}
