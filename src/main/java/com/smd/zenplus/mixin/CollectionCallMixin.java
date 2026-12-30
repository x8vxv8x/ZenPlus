package com.smd.zenplus.mixin;

import java.util.List;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import com.smd.zenplus.compiler.*;
import stanhebben.zenscript.compiler.IEnvironmentMethod;
import stanhebben.zenscript.expression.partial.IPartialExpression;
import stanhebben.zenscript.parser.expression.*;
import stanhebben.zenscript.type.*;

@Mixin(value = ParsedExpressionCall.class, remap = false)
public abstract class CollectionCallMixin {
    @Shadow @Final private ParsedExpression receiver;
    @Shadow @Final private List<ParsedExpression> arguments;

    @Inject(method = "compile", at = @At("HEAD"), cancellable = true)
    private void zenplus$call(IEnvironmentMethod env, ZenType predicted, CallbackInfoReturnable<IPartialExpression> cir) {
        for (ParsedExpression arg : arguments) {
            if (arg instanceof NamedCall) {
                cir.setReturnValue(NamedCall.bind(receiver, arguments, env));
                return;
            }
        }
        if (!(receiver instanceof Update.Member)) return;
        Update.Member member = (Update.Member) receiver;
        String name = member.zenplus$member();
        if (!CollectionCall.supports(name)) return;
        IPartialExpression source = member.zenplus$value().compile(env, null);
        ZenType type = source.getType();
        if (!(type instanceof ZenTypeArray || type instanceof ZenTypeAssociative)) return;
        if (type instanceof ZenTypeArrayBasic && ArrayOperation.supports(name) &&
                !(arguments.isEmpty() && name.equals("count"))) return;
        if (env.getExpansion(type.getName()) != null &&
                env.getExpansion(type.getName()).instanceMember(receiver.getPosition(), env, source.eval(env), name) != null) return;
        cir.setReturnValue(CollectionCall.bind(receiver.getPosition(), source.eval(env), name, arguments, env));
    }
}
