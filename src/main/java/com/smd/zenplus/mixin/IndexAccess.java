package com.smd.zenplus.mixin;

import com.smd.zenplus.compiler.Update;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import stanhebben.zenscript.parser.expression.*;

@Mixin(value = ParsedExpressionIndex.class, remap = false)
public interface IndexAccess extends Update.Index {
    @Accessor("value") ParsedExpression zenplus$value();
    @Accessor("index") ParsedExpression zenplus$index();
}
