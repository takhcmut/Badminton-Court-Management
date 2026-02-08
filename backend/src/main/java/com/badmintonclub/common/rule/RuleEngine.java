package com.badmintonclub.common.rule;
import java.util.List;

public class RuleEngine<C> {
    private final List<Rule<C>> rules;
    public RuleEngine(List<Rule<C>> rules) { this.rules = rules; }

    public ValidationResult validate(C ctx) {
        for (var r : rules) {
            var res = r.check(ctx);
            if (!res.isOk()) return res;
        }
        return ValidationResult.ok();
    }
}
