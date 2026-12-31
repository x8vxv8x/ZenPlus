package com.smd.zenplus.compiler;

import com.smd.zenplus.zenscript.nbt.*;
import com.smd.zenplus.mixin.*;
import java.lang.reflect.Method;
import java.util.*;
import net.minecraft.nbt.*;
import org.objectweb.asm.*;
import stanhebben.zenscript.compiler.IEnvironmentMethod;
import stanhebben.zenscript.expression.Expression;
import stanhebben.zenscript.type.natives.*;

public final class NBTChain {
    public interface Call {
        Expression zenplus$root();
        Expression[] zenplus$args();
        IJavaMethod zenplus$method();
    }

    private static Class<?> raw(Class<?> type) {
        return type == NBTCompound.class ? NBTTagCompound.class :
                type == NBTList.class ? NBTTagList.class : type;
    }

    private static Method helper(Call call) {
        if (!(call.zenplus$method() instanceof JavaMethod)) return null;
        Method m = ((JavaMethod) call.zenplus$method()).getMethod();
        Class<?> owner = m.getDeclaringClass();
        if (raw(owner) == owner || m.getParameterCount() != call.zenplus$args().length) return null;
        Class<?>[] args = new Class<?>[m.getParameterCount() + 2];
        args[0] = raw(owner);
        args[1] = boolean.class;
        System.arraycopy(m.getParameterTypes(), 0, args, 2, args.length - 2);
        try {
            Method h = NBTAccess.class.getMethod(m.getName(), args);
            return h.getReturnType() == raw(m.getReturnType()) ? h : null;
        } catch (NoSuchMethodException e) { return null; }
    }

    public static boolean plan(Call call, boolean needed, IEnvironmentMethod env) {
        Expression[] args = call.zenplus$args();
        if (args.length < 1 || args.length > 2 || !(call.zenplus$method() instanceof JavaMethod)) return false;
        Method method = ((JavaMethod) call.zenplus$method()).getMethod();
        if (method.getDeclaringClass() != NBTCompound.class) return false;
        String name = method.getName();
        Expression end = args[args.length-1];
        List<String> literals = new ArrayList<>();
        if (end instanceof ArrayLiteralAccess && (name.equals("copyOnly") || name.equals("copyExcept") ||
                name.equals("mergeOnly") || name.equals("mergeExcept"))) {
            for (Expression e : ((ArrayLiteralAccess) end).zenplus$contents()) {
                if (!(e instanceof StringLiteralAccess)) return false;
                literals.add(((StringLiteralAccess) e).zenplus$text());
            }
        } else if (end instanceof MapLiteralAccess && name.equals("deepMerge") && args.length == 2) {
            Expression[] keys = ((MapLiteralAccess) end).zenplus$keys(), values = ((MapLiteralAccess) end).zenplus$values();
            for (int i = 0; i < keys.length; i++) {
                if (!(keys[i] instanceof StringLiteralAccess && values[i] instanceof StringLiteralAccess)) return false;
                literals.add(((StringLiteralAccess) keys[i]).zenplus$text());
                literals.add(((StringLiteralAccess) values[i]).zenplus$text());
            }
        } else return false;
        if (literals.size() > 200) return false;
        String[] fields = literals.toArray(new String[0]);
        try { NBTPlan.validate(name, fields); }
        catch (IllegalArgumentException e) { env.error(end.getPosition(), "Invalid NBT path or merge rule: " + e.getMessage()); return false; }
        call.zenplus$root().compile(true, env);
        if (args.length == 2) args[0].compile(true, env);
        env.getOutput().getVisitor().visitInvokeDynamicInsn(name, "()" + Type.getDescriptor(NBTPlan.class),
                new Handle(Opcodes.H_INVOKESTATIC, Type.getInternalName(NBTPlan.class), "bind",
                    "(Ljava/lang/invoke/MethodHandles$Lookup;Ljava/lang/String;Ljava/lang/invoke/MethodType;[Ljava/lang/String;)Ljava/lang/invoke/CallSite;", false),
                (Object[]) fields);
        if (args.length == 2) env.getOutput().invokeVirtual(NBTCompound.class, "mergePlan", void.class, NBTCompound.class, NBTPlan.class);
        else {
            env.getOutput().invokeVirtual(NBTCompound.class, "copyPlan", NBTCompound.class, NBTPlan.class);
            if (!needed) env.getOutput().pop();
        }
        return true;
    }

    // Only fuse direct, non-escaping element calls with constant arguments.
    public static boolean loop(Expression source, String op, Expression body,
            stanhebben.zenscript.symbols.SymbolLocal param, boolean needed, IEnvironmentMethod env) {
        if (!(source instanceof Call && body instanceof Call)) return false;
        Call list = (Call) source, call = (Call) body;
        if (!(list.zenplus$method() instanceof JavaMethod)) return false;
        Method view = ((JavaMethod) list.zenplus$method()).getMethod();
        if (view.getDeclaringClass() != NBTList.class || !view.getName().equals("compounds")) return false;
        if (!(call.zenplus$root() instanceof LocalReadAccess) ||
                ((LocalReadAccess) call.zenplus$root()).zenplus$variable() != param) return false;
        Method m = helper(call);
        if (m == null) return false;
        boolean sum = op.equals("sumOf") && m.getReturnType() == int.class;
        boolean each = op.equals("forEach") && m.getReturnType() == void.class;
        boolean predicate = (op.equals("any") || op.equals("none") || op.equals("all")) &&
                m.getReturnType() == boolean.class;
        if (!sum && !each && !predicate) return false;
        for (Expression arg : call.zenplus$args()) if (!(arg instanceof StringLiteralAccess ||
                arg instanceof stanhebben.zenscript.expression.ExpressionInt)) return false;
        MethodVisitor out = env.getOutput().getVisitor();
        int slot = env.getOutput().local(NBTList.class);
        int index = env.getOutput().local(int.class);
        int result = env.getOutput().local(int.class);
        list.zenplus$root().compile(true, env);
        out.visitVarInsn(Opcodes.ASTORE, slot);
        out.visitVarInsn(Opcodes.ALOAD, slot);
        env.getOutput().invokeStatic(NBTAccess.class, "checkCompounds", void.class, NBTList.class);
        out.visitInsn(Opcodes.ICONST_0);
        out.visitVarInsn(Opcodes.ISTORE, index);
        boolean initial = predicate && !op.equals("any");
        out.visitInsn(initial ? Opcodes.ICONST_1 : Opcodes.ICONST_0);
        out.visitVarInsn(Opcodes.ISTORE, result);
        Label again = new Label(), next = new Label(), done = new Label();
        out.visitLabel(again);
        out.visitVarInsn(Opcodes.ILOAD, index);
        out.visitVarInsn(Opcodes.ALOAD, slot);
        env.getOutput().invokeVirtual(NBTList.class, "size", int.class);
        out.visitJumpInsn(Opcodes.IF_ICMPGE, done);
        out.visitVarInsn(Opcodes.ALOAD, slot);
        out.visitVarInsn(Opcodes.ILOAD, index);
        env.getOutput().invokeStatic(NBTAccess.class, "element", NBTTagCompound.class, NBTList.class, int.class);
        out.visitVarInsn(Opcodes.ALOAD, slot);
        env.getOutput().invokeStatic(NBTAccess.class, "writable", boolean.class, NBTList.class);
        for (Expression arg : call.zenplus$args()) arg.compile(true, env);
        out.visitMethodInsn(Opcodes.INVOKESTATIC, Type.getInternalName(NBTAccess.class),
                m.getName(), Type.getMethodDescriptor(m), false);
        if (sum) {
            out.visitVarInsn(Opcodes.ILOAD, result);
            out.visitInsn(Opcodes.IADD);
            out.visitVarInsn(Opcodes.ISTORE, result);
        } else if (predicate) {
            out.visitJumpInsn(op.equals("all") ? Opcodes.IFNE : Opcodes.IFEQ, next);
            out.visitInsn(initial ? Opcodes.ICONST_0 : Opcodes.ICONST_1);
            out.visitVarInsn(Opcodes.ISTORE, result);
            out.visitJumpInsn(Opcodes.GOTO, done);
        }
        out.visitLabel(next);
        out.visitIincInsn(index, 1);
        out.visitJumpInsn(Opcodes.GOTO, again);
        out.visitLabel(done);
        if (needed && !each) out.visitVarInsn(Opcodes.ILOAD, result);
        return true;
    }

    public static boolean compile(Call end, boolean needed, IEnvironmentMethod env) {
        Method last = helper(end);
        if (last == null || last.getReturnType() == NBTTagCompound.class || last.getReturnType() == NBTTagList.class)
            return false;
        Deque<Call> steps = new ArrayDeque<>();
        steps.add(end);
        Expression root = end.zenplus$root();
        while (root instanceof Call && helper((Call) root) != null) {
            steps.addFirst((Call) root);
            root = ((Call) root).zenplus$root();
        }
        if (steps.size() < 2) return false;
        Class<?> type = root.getType().toJavaClass();
        if (type != NBTCompound.class && type != NBTList.class) return false;
        int writable = env.getOutput().local(boolean.class);
        MethodVisitor out = env.getOutput().getVisitor();
        root.compile(true, env);
        out.visitInsn(Opcodes.DUP);
        env.getOutput().invokeStatic(NBTAccess.class, "writable", boolean.class, type);
        out.visitVarInsn(Opcodes.ISTORE, writable);
        env.getOutput().invokeStatic(NBTAccess.class, "raw", raw(type), type);
        for (Call step : steps) {
            Method m = helper(step);
            out.visitVarInsn(Opcodes.ILOAD, writable);
            for (Expression e : step.zenplus$args()) e.compile(true, env);
            out.visitMethodInsn(Opcodes.INVOKESTATIC, Type.getInternalName(NBTAccess.class),
                    m.getName(), Type.getMethodDescriptor(m), false);
        }
        if (!needed && last.getReturnType() != void.class)
            out.visitInsn(Type.getType(last.getReturnType()).getSize() == 2 ? Opcodes.POP2 : Opcodes.POP);
        return true;
    }
}
