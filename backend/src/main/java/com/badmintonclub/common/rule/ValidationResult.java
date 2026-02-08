package com.badmintonclub.common.rule;
public final class ValidationResult {
    private static final ValidationResult OK = new ValidationResult(null);
    private final ValidationError error;

    private ValidationResult(ValidationError e) { this.error = e; }

    public static ValidationResult ok() { return OK; }
    public static ValidationResult fail(String code, String msg) {
        return new ValidationResult(new ValidationError(code, msg));
    }

    public boolean isOk() { return error == null; }
    public ValidationError error() { return error; }
}


