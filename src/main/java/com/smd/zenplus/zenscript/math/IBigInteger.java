package com.smd.zenplus.zenscript.math;

import crafttweaker.annotations.ZenRegister;
import stanhebben.zenscript.annotations.OperatorType;
import stanhebben.zenscript.annotations.ZenClass;
import stanhebben.zenscript.annotations.ZenMethod;
import stanhebben.zenscript.annotations.ZenOperator;

import java.math.BigInteger;
import java.util.Objects;

@ZenRegister
@ZenClass("mods.zenplus.math.IBigInteger")
public final class IBigInteger {
    private static final IBigInteger ZERO = new IBigInteger(BigInteger.ZERO);
    private static final IBigInteger ONE = new IBigInteger(BigInteger.ONE);
    private static final IBigInteger TEN = new IBigInteger(BigInteger.TEN);
    private final BigInteger value;

    public IBigInteger(BigInteger value) {
        this.value = Objects.requireNonNull(value);
    }

    @ZenMethod
    public static IBigInteger zero() {
        return ZERO;
    }

    @ZenMethod
    public static IBigInteger one() {
        return ONE;
    }

    @ZenMethod
    public static IBigInteger ten() {
        return TEN;
    }

    @ZenMethod
    public static IBigInteger create(String value) {
        return new IBigInteger(new BigInteger(value));
    }

    @ZenMethod
    public static IBigInteger create(String value, int radix) {
        return new IBigInteger(new BigInteger(value, radix));
    }

    @ZenMethod
    public static IBigInteger valueOf(long value) {
        if (value == 0) return ZERO;
        if (value == 1) return ONE;
        if (value == 10) return TEN;
        return new IBigInteger(BigInteger.valueOf(value));
    }

    @ZenMethod
    public IBigDecimal toBigDecimal() {
        return new IBigDecimal(new java.math.BigDecimal(value));
    }

    @ZenMethod
    public int intValueExact() {
        return value.intValueExact();
    }

    @ZenMethod
    public long longValueExact() {
        return value.longValueExact();
    }

    @ZenMethod
    public String toString(int radix) {
        return value.toString(radix);
    }

    @Override
    @ZenMethod
    public String toString() {
        return this.value.toString();
    }

    @ZenMethod
    @ZenOperator(OperatorType.ADD)
    public IBigInteger add(IBigInteger other) {
        return new IBigInteger(this.value.add(other.value));
    }

    @ZenMethod
    @ZenOperator(OperatorType.SUB)
    public IBigInteger subtract(IBigInteger other) {
        return new IBigInteger(this.value.subtract(other.value));
    }

    @ZenMethod
    @ZenOperator(OperatorType.MUL)
    public IBigInteger multiply(IBigInteger other) {
        return new IBigInteger(this.value.multiply(other.value));
    }

    @ZenMethod
    @ZenOperator(OperatorType.DIV)
    public IBigInteger divide(IBigInteger other) {
        return new IBigInteger(this.value.divide(other.value));
    }

    @ZenOperator(OperatorType.EQUALS)
    public boolean equals(IBigInteger other) {
        return other != null && value.equals(other.value);
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof IBigInteger && equals((IBigInteger) other);
    }

    @Override
    public int hashCode() {
        return value.hashCode();
    }

    @ZenMethod
    @ZenOperator(OperatorType.COMPARE)
    public int compareTo(IBigInteger other) {
        return value.compareTo(other.value);
    }

    @ZenMethod
    @ZenOperator(OperatorType.MOD)
    public IBigInteger remainder(IBigInteger divisor) {
        return new IBigInteger(value.remainder(divisor.value));
    }

    @ZenMethod
    public IBigInteger abs() {
        return value.signum() < 0 ? new IBigInteger(value.abs()) : this;
    }

    @ZenMethod
    public IBigInteger pow(int exponent) {
        return new IBigInteger(this.value.pow(exponent));
    }

    @ZenMethod
    public IBigInteger max(IBigInteger other) {
        return new IBigInteger(this.value.max(other.value));
    }

    @ZenMethod
    public IBigInteger min(IBigInteger other) {
        return new IBigInteger(this.value.min(other.value));
    }
}
