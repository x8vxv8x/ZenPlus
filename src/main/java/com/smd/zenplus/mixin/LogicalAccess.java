package com.smd.zenplus.mixin;

import com.smd.zenplus.compiler.Explain;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import stanhebben.zenscript.parser.expression.*;

@Mixin(value = {ParsedExpressionAndAnd.class, ParsedExpressionOrOr.class}, remap = false)
public interface LogicalAccess extends Explain.Logical {
    @Accessor("left") ParsedExpression zenplus$left();
    @Accessor("right") ParsedExpression zenplus$right();
}
