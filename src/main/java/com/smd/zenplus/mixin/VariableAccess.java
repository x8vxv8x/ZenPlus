package com.smd.zenplus.mixin;

import com.smd.zenplus.compiler.Narrow;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import stanhebben.zenscript.parser.expression.ParsedExpression;
import stanhebben.zenscript.parser.expression.ParsedExpressionVariable;

@Mixin(value = ParsedExpressionVariable.class, remap = false)
public interface VariableAccess extends Narrow.Variable {
    @Accessor("name") String zenplus$name();
}
