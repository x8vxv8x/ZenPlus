package com.smd.zenplus.mixin;

import com.smd.zenplus.compiler.Inference;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import stanhebben.zenscript.annotations.OperatorType;
import stanhebben.zenscript.compiler.IEnvironmentGlobal;
import stanhebben.zenscript.expression.Expression;
import stanhebben.zenscript.parser.expression.ParsedExpressionBinary;
import stanhebben.zenscript.type.ZenType;
import stanhebben.zenscript.util.ZenPosition;

@Mixin(value = ParsedExpressionBinary.class, remap = false)
public abstract class BinaryMixin {
    @Redirect(method = "compile", at = @At(value = "INVOKE",
            target = "Lstanhebben/zenscript/type/ZenType;binary(Lstanhebben/zenscript/util/ZenPosition;Lstanhebben/zenscript/compiler/IEnvironmentGlobal;Lstanhebben/zenscript/expression/Expression;Lstanhebben/zenscript/expression/Expression;Lstanhebben/zenscript/annotations/OperatorType;)Lstanhebben/zenscript/expression/Expression;"))
    private Expression zenplus$promote(ZenType type, ZenPosition pos, IEnvironmentGlobal env,
                                       Expression lhs, Expression rhs, OperatorType op) {
        ZenType wider = Inference.numeric(type, rhs.getType());
        if (wider != null && (type != wider || rhs.getType() != wider)) {
            switch (op.name()) {
                case "ADD": case "SUB": case "MUL": case "DIV": case "MOD":
                    return wider.binary(pos, env, lhs.cast(pos, env, wider), rhs.cast(pos, env, wider), op);
            }
        }
        return type.binary(pos, env, lhs, rhs, op);
    }
}
