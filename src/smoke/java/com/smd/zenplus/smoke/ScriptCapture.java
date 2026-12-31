package com.smd.zenplus.smoke;

import java.lang.instrument.*;
import java.security.ProtectionDomain;
import java.nio.file.*;

public final class ScriptCapture implements ClassFileTransformer {
    public static void premain(String options, Instrumentation inst) {
        inst.addTransformer(new ScriptCapture());
    }

    @Override public byte[] transform(ClassLoader loader, String name, Class<?> type,
            ProtectionDomain domain, byte[] bytes) {
        String id = System.getenv("ZENPLUS_PROBE_ID");
        if (id == null || name == null || !name.contains(id) || !name.toLowerCase(java.util.Locale.ROOT).contains("nbtchain"))
            return null;
        try {
            Path dir = Paths.get("../build/smoke", id);
            Files.createDirectories(dir);
            Files.write(dir.resolve(name.replace('/', '_') + ".class"), bytes);
        } catch (java.io.IOException e) { throw new IllegalStateException(e); }
        return null;
    }
}
