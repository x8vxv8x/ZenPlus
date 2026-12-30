package com.smd.zenplus.mixin;

import com.smd.zenplus.compiler.Update;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import stanhebben.zenscript.parser.expression.*;

@Mixin(value = ParsedExpressionMember.class, remap = false)
public interface MemberAccess extends Update.Member {
    @Accessor("value") ParsedExpression zenplus$value();
    @Accessor("member") String zenplus$member();
}
