
package com.reskillableor;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

import net.bandit.reskillable.common.skills.Requirement;
import net.bandit.reskillable.common.skills.RequirementType;
import net.minecraft.resources.ResourceLocation;

public final class OrRequirementRules {

    public record Rule(
            List<Requirement> all,
            List<Requirement> any
    ) {
        public Rule {
            all = List.copyOf(all);
            any = List.copyOf(any);
        }
    }

    private static final Map<RequirementType, Map<String, Rule>> RULES =
            new EnumMap<>(RequirementType.class);

    private OrRequirementRules() {
    }

    public static synchronized void clear(RequirementType type) {
        RULES.put(type, new HashMap<>());
    }

    public static synchronized void put(
            RequirementType type,
            String target,
            List<Requirement> all,
            List<Requirement> any
    ) {
        RULES.computeIfAbsent(type, key -> new HashMap<>())
                .put(target, new Rule(all, any));
    }

    public static synchronized Rule getRule(
            ResourceLocation target,
            RequirementType type
    ) {
        Map<String, Rule> rules = RULES.get(type);

        if (rules == null || target == null) {
            return null;
        }

        Rule exact = rules.get(target.toString());

        if (exact != null) {
            return exact;
        }

        for (Map.Entry<String, Rule> entry : rules.entrySet()) {
            if (matchesWildcard(entry.getKey(), target.toString())) {
                return entry.getValue();
            }
        }

        return null;
    }

    // Cria uma cópia de todas as regras para enviar ao cliente
    public static synchronized Map<RequirementType, Map<String, Rule>> snapshot() {

        Map<RequirementType, Map<String, Rule>> copy =
                new EnumMap<>(RequirementType.class);

        RULES.forEach((type, rules) ->
                copy.put(type, Map.copyOf(rules))
        );

        return Map.copyOf(copy);
    }

    // Substitui as regras atuais pelas recebidas do servidor
    public static synchronized void replaceAll(
            Map<RequirementType, Map<String, Rule>> newRules
    ) {

        RULES.clear();

        newRules.forEach((type, rules) ->
                RULES.put(type, new HashMap<>(rules))
        );
    }

    private static boolean matchesWildcard(
            String pattern,
            String target
    ) {
        if (!pattern.contains("*")) {
            return false;
        }

        StringBuilder regex = new StringBuilder("^");

        for (int i = 0; i < pattern.length(); i++) {
            char character = pattern.charAt(i);

            if (character == '*') {
                regex.append(".*");
            } else {
                regex.append(Pattern.quote(
                        String.valueOf(character)
                ));
            }
        }

        regex.append("$");

        return target.matches(regex.toString());
    }
}
