package com.badmintonclub.common.rule;

@FunctionalInterface
public interface Rule<C> {
    ValidationResult check(C ctx);
}
