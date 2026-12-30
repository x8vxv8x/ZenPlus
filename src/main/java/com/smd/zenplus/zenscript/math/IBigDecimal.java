package com.smd.zenplus.zenscript.math;

import crafttweaker.annotations.ZenRegister;
import stanhebben.zenscript.annotations.OperatorType;
import stanhebben.zenscript.annotations.ZenClass;
import stanhebben.zenscript.annotations.ZenMethod;
import stanhebben.zenscript.annotations.ZenOperator;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.util.Objects;

@ZenRegister
@ZenClass("mods.zenplus.math.IBigDecimal")
public final class IBigDecimal {
    private static final IBigDecimal ZERO = new IBigDecimal(BigDecimal.ZERO);
    private static final IBigDecimal ONE = new IBigDecimal(BigDecimal.ONE);
    private static final IBigDecimal TEN = new IBigDecimal(BigDecimal.TEN);
    private final BigDecimal value;

    public IBigDecimal(BigDecimal value) {
        this.value = Objects.requireNonNull(value);
    }

    @ZenMethod
    public static IBigDecimal zero() {
        return ZERO;
    }

    @ZenMethod
    public static IBigDecimal one() {
        return ONE;
    }

    @ZenMethod
    public static IBigDecimal ten() {
        return TEN;
    }

    @ZenMethod
    public static IBigDecimal create(String value) {
        return new IBigDecimal(new BigDecimal(value));
    }

    @ZenMethod
    public static IBigDecimal valueOf(long value) {
        if (value == 0) return ZERO;
        if (value == 1) return ONE;
        if (value == 10) return TEN;
        return new IBigDecimal(BigDecimal.valueOf(value));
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
    public String toPlainString() {
        return value.toPlainString();
    }

    @ZenMethod
    public String toStringScale0() {
        return value.toBigInteger().toString();
    }

    @ZenMethod
    public IBigInteger toBigInteger() {
        return new IBigInteger(value.toBigInteger());
    }

    @ZenMethod
    public IBigInteger toBigIntegerExact() {
        return new IBigInteger(value.toBigIntegerExact());
    }

    @ZenMethod
    public IBigDecimal setScale(int scale, String rounding) {
        return new IBigDecimal(value.setScale(scale, RoundingMode.valueOf(rounding)));
    }

    @ZenMethod
    public IBigDecimal divide(IBigDecimal divisor, int scale, String rounding) {
        return new IBigDecimal(value.divide(divisor.value, scale, RoundingMode.valueOf(rounding)));
    }

    @Override
    @ZenMethod
    public String toString() {
        return this.value.toString();
    }

    @ZenMethod
    @ZenOperator(OperatorType.ADD)
    public IBigDecimal add(IBigDecimal other) {
        return new IBigDecimal(this.value.add(other.value));
    }

    @ZenMethod
    @ZenOperator(OperatorType.SUB)
    public IBigDecimal subtract(IBigDecimal other) {
        return new IBigDecimal(this.value.subtract(other.value));
    }

    @ZenMethod
    @ZenOperator(OperatorType.MUL)
    public IBigDecimal multiply(IBigDecimal other) {
        return new IBigDecimal(this.value.multiply(other.value));
    }

    @ZenMethod
    @ZenOperator(OperatorType.DIV)
    public IBigDecimal divide(IBigDecimal other) {
        if (other.value.signum() == 0) throw new ArithmeticException("Division by zero");
        try {
            return new IBigDecimal(value.divide(other.value));
        } catch (ArithmeticException nonTerminating) {
            return new IBigDecimal(value.divide(other.value, MathContext.DECIMAL128));
        }
    }

    @ZenOperator(OperatorType.EQUALS)
    public boolean equals(IBigDecimal other) {
        return other != null && value.compareTo(other.value) == 0;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof IBigDecimal && equals((IBigDecimal) other);
    }

    @Override
    public int hashCode() {
        return value.stripTrailingZeros().hashCode();
    }

    @ZenMethod
    @ZenOperator(OperatorType.COMPARE)
    public int compareTo(IBigDecimal other) {
        return value.compareTo(other.value);
    }

    @ZenMethod
    @ZenOperator(OperatorType.MOD)
    public IBigDecimal remainder(IBigDecimal divisor) {
        return new IBigDecimal(value.remainder(divisor.value));
    }

    @ZenMethod
    public IBigDecimal abs() {
        return value.signum() < 0 ? new IBigDecimal(value.abs()) : this;
    }

    @ZenMethod
    public IBigDecimal pow(int exponent) {
        return new IBigDecimal(this.value.pow(exponent));
    }

    @ZenMethod
    public IBigDecimal max(IBigDecimal other) {
        return new IBigDecimal(this.value.max(other.value));
    }

    @ZenMethod
    public IBigDecimal min(IBigDecimal other) {
        return new IBigDecimal(this.value.min(other.value));
    }
}
