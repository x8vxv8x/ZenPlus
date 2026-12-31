package com.smd.zenplus.compiler;

import java.lang.reflect.Array;
import java.util.*;

/** Per-invocation state for operations which need a variable-sized result or a second input. */
public final class CollectionCursor {
    private final Object source, argument;
    private final String op;
    private final Iterator<? extends Map.Entry<?, ?>> entries;
    private final List<Object> output;
    private final Map<Object, Object> table;
    private final Set<Object> seen;
    private final List<Map.Entry<Object, Object>> sorted;
    private final StringBuilder text;
    private Object key, value, result;
    private int index = -1;
    private boolean done;

    public CollectionCursor(Object source, String op, Object argument) {
        this.source = source;
        this.argument = argument;
        this.op = op;
        entries = source instanceof Map ? ((Map<?, ?>) source).entrySet().iterator() : null;
        seen = op.equals("distinct") || op.equals("distinctBy") ? new HashSet<>() : null;
        sorted = op.startsWith("sortedBy") ? new ArrayList<>() : null;
        text = op.equals("joinToString") ? new StringBuilder() : null;
        boolean collect;
        switch (op) {
            case "map": case "mapIndexed": case "mapNotNull": case "zip":
            case "toList": case "toArray": case "flatMap": case "flatten":
            case "sortedBy": case "sortedByDescending":
                output = new ArrayList<>();
                table = null;
                break;
            case "mapKeys": case "mapValues": case "groupBy": case "associateBy":
                table = new LinkedHashMap<>();
                output = null;
                break;
            default:
                collect = op.startsWith("filter") || op.startsWith("take") || op.startsWith("drop") || seen != null;
                table = collect && entries != null ? new LinkedHashMap<>() : null;
                output = collect && entries == null ? new ArrayList<>() : null;
        }
        switch (op) {
            case "fold": result = argument; break;
            case "any": result = false; break;
            case "all": case "none": result = true; break;
            case "count": result = 0; break;
            case "sum": case "sumOf": result = 0; break;
        }
    }

    private static int length(Object seq) {
        return seq instanceof List ? ((List<?>) seq).size() : Array.getLength(seq);
    }

    private static Object get(Object seq, int index) {
        return seq instanceof List ? ((List<?>) seq).get(index) : Array.get(seq, index);
    }

    public boolean next() {
        while (!done) {
            index++;
            if (op.equals("take") && index >= (Integer) argument) return false;
            if (op.equals("zip") && index >= length(argument)) return false;
            if (entries != null) {
                if (!entries.hasNext()) return false;
                Map.Entry<?, ?> entry = entries.next();
                key = entry.getKey();
                value = entry.getValue();
            } else {
                if (index >= length(source)) return false;
                value = get(source, index);
            }
            if (!op.equals("reduce") || index != 0) return true;
            result = value;
        }
        return false;
    }

    public Object argument(int n) {
        if (op.equals("zip")) return n == 0 ? value : get(argument, index);
        if (op.equals("reduce") || op.equals("fold")) {
            if (n == 0) return result;
            n--;
        }
        if (op.endsWith("Indexed")) {
            if (n == 0) return index;
            n--;
        }
        return entries != null && n == 0 ? key : value;
    }

    private void keep() {
        if (entries == null) output.add(value);
        else table.put(key, value);
    }

    @SuppressWarnings("unchecked")
    public void accept(Object mapped) {
        switch (op) {
            case "map": case "mapIndexed": case "zip": output.add(mapped); break;
            case "mapNotNull": if (mapped != null) output.add(mapped); break;
            case "filter": if ((Boolean) mapped) keep(); break;
            case "filterNot": if (!(Boolean) mapped) keep(); break;
            case "filterNotNull": if (value != null) keep(); break;
            case "take": keep(); break;
            case "drop": if (index >= (Integer) argument) keep(); break;
            case "takeWhile": if ((Boolean) mapped) keep(); else done = true; break;
            case "dropWhile": if (dropping && !(Boolean) mapped) dropping = false;
                if (!dropping) keep();
                break;
            case "distinct": case "distinctBy": if (seen.add(mapped)) keep(); break;
            case "mapValues": table.put(key, mapped); break;
            case "mapKeys": case "associateBy": table.put(mapped, value); break;
            case "groupBy":
                ((List<Object>) table.computeIfAbsent(mapped, k -> new ArrayList<>())).add(value);
                break;
            case "flatMap": case "flatten":
                for (int i = 0; i < length(mapped); i++) output.add(get(mapped, i));
                break;
            case "sortedBy": case "sortedByDescending":
                sorted.add(new AbstractMap.SimpleImmutableEntry<>(mapped, value));
                break;
            case "fold": case "reduce": result = mapped; break;
            case "count": if ((Boolean) mapped) result = (Integer) result + 1; break;
            case "any": case "none": case "all":
                if ((Boolean) mapped != op.equals("all")) {
                    done = true;
                    result = op.equals("any");
                }
                break;
            case "first": case "firstOrNull": case "find": case "last": case "lastOrNull":
                if ((Boolean) mapped) {
                    found = true;
                    result = value;
                    done = !op.startsWith("last");
                }
                break;
            case "joinToString":
                if (index > 0) text.append(argument);
                text.append(value);
                break;
            case "sumOf": case "sum":
                Number a = (Number) result, b = (Number) mapped;
                if (b instanceof Double) result = a.doubleValue() + b.doubleValue();
                else if (b instanceof Float) result = a.floatValue() + b.floatValue();
                else if (b instanceof Long) result = a.longValue() + b.longValue();
                else result = a.intValue() + b.intValue();
                break;
            case "forEach": case "forEachIndexed": break;
            case "toList": case "toArray": output.add(value); break;
            default: throw new IllegalArgumentException(op);
        }
    }

    private boolean found;
    private boolean dropping = true;
    public boolean needsPredicate() { return !op.equals("dropWhile") || dropping; }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public Object finish(Class<?> component, String kind) {
        if (op.startsWith("sortedBy")) {
            Comparator<Map.Entry<Object, Object>> compare = (a,b) -> ((Comparable) a.getKey()).compareTo(b.getKey());
            sorted.sort(op.endsWith("Descending") ? compare.reversed() : compare);
            for (Map.Entry<Object, Object> item : sorted) output.add(item.getValue());
        }
        if (kind.equals("map")) return table;
        if (kind.equals("list")) return output;
        if (kind.equals("array")) {
            Object array = Array.newInstance(component, output.size());
            for (int i = 0; i < output.size(); i++) Array.set(array, i, output.get(i));
            return array;
        }
        if (op.equals("joinToString")) return text.toString();
        if (op.equals("reduce") && index == 0 || (op.equals("first") || op.equals("last")) && !found)
            throw new NoSuchElementException(op + " has no matching element");
        if (op.startsWith("sum") && index == 0) {
            if (kind.equals("J")) return 0L;
            if (kind.equals("F")) return 0F;
            if (kind.equals("D")) return 0D;
        }
        return result;
    }
}
