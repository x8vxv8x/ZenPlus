package com.smd.zenplus.compiler;

import java.util.*;
import stanhebben.zenscript.compiler.IEnvironmentGlobal;
import stanhebben.zenscript.symbols.SymbolType;
import stanhebben.zenscript.type.ZenType;
import stanhebben.zenscript.util.ZenPosition;

/** A host supplies a fresh snapshot for one compilation scope. No global cache. */
@FunctionalInterface
public interface TypeProvider {
    Snapshot resolve(IEnvironmentGlobal scope, ZenPosition use);

    default Snapshot install(IEnvironmentGlobal scope, String name, ZenPosition use) {
        Snapshot snapshot = Objects.requireNonNull(resolve(scope, use));
        scope.putValue(name, new SymbolType(snapshot.type), use);
        return snapshot;
    }

    /** Metadata describes the supplied ZenType. Member lookup remains with CRT. */
    final class Snapshot {
        public final ZenType type;
        public final Map<String, ZenType> members;
        public final Map<String, String> constants;
        public final Map<String, String> constraints;
        public final Map<String, String> inputVersions;

        public Snapshot(ZenType type) {
            this(type, Collections.emptyMap(), Collections.emptyMap(),
                    Collections.emptyMap(), Collections.emptyMap());
        }

        public Snapshot(ZenType type, Map<String, ZenType> members, Map<String, String> constants,
                        Map<String, String> constraints, Map<String, String> inputVersions) {
            this.type = Objects.requireNonNull(type);
            this.members = freeze(members);
            this.constants = freeze(constants);
            this.constraints = freeze(constraints);
            this.inputVersions = freeze(inputVersions);
        }

        private static <T> Map<String, T> freeze(Map<String, T> source) {
            if (source.isEmpty()) return Collections.emptyMap();
            return Collections.unmodifiableMap(new LinkedHashMap<>(source));
        }
    }
}
