package com.smd.zenplus.smoke;

import stanhebben.zenscript.annotations.ZenClass;
import stanhebben.zenscript.annotations.ZenMethod;

@ZenClass("zenplus.test.CallbackProbe")
public final class CallbackProbe {
    @ZenClass("zenplus.test.Damage")
    @FunctionalInterface
    public interface Damage {
        @ZenMethod float apply(float damage, boolean active);
    }

    @ZenMethod
    public static float run(Damage callback, boolean active) {
        return callback.apply(10f, active);
    }

    @ZenMethod public static boolean checkNBT() throws java.io.IOException {
        int[] calls = new int[4];
        java.io.File dir = new java.io.File("../build/smoke", System.getenv("ZENPLUS_PROBE_ID"));
        for (java.io.File file : dir.listFiles((parent, name) -> name.endsWith(".class"))) {
            byte[] bytes = java.nio.file.Files.readAllBytes(file.toPath());
            new org.objectweb.asm.ClassReader(bytes).accept(new org.objectweb.asm.ClassVisitor(org.objectweb.asm.Opcodes.ASM5) {
                @Override public org.objectweb.asm.MethodVisitor visitMethod(int flags, String name, String desc,
                        String signature, String[] exceptions) {
                    boolean chain = name.contains("chainProbe"), loop = name.contains("inlineProbe");
                    return new org.objectweb.asm.MethodVisitor(org.objectweb.asm.Opcodes.ASM5) {
                        @Override public void visitMethodInsn(int op, String owner, String method, String descriptor, boolean itf) {
                            if (chain && owner.endsWith("/NBTAccess")) calls[0]++;
                            if (chain && (owner.endsWith("/NBTCompound") || owner.endsWith("/NBTList"))) calls[1]++;
                            if (loop && owner.endsWith("/NBTAccess") && method.equals("element")) calls[2]++;
                            if (method.equals("copyPlan") || method.equals("mergePlan")) calls[3]++;
                        }
                    };
                }
            }, 0);
        }
        com.smd.zenplus.ZenPlus.LOGGER.info("NBT_PROBE helpers={} wrappers={} loops={} plans={}", calls[0], calls[1], calls[2], calls[3]);

        return calls[0] >= 10 && calls[1] == 0 && calls[2] == 3 && calls[3] >= 2;
    }
}
