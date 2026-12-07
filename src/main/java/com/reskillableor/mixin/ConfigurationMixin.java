
package com.reskillableor.mixin;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import com.reskillableor.ReskillableOr;
import com.reskillableor.OrRequirementRules;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import net.bandit.reskillable.Configuration;
import net.bandit.reskillable.common.skills.Requirement;
import net.bandit.reskillable.common.skills.RequirementType;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = Configuration.class, remap = false)
public abstract class ConfigurationMixin {

    @Inject(
        method = "loadJsonConfig",
        at = @At("HEAD"),
        cancellable = true,
        remap = false
    )
    private static void reskillableor$loadJsonConfig(
            String filePath,
            String defaultJson,
            String configKey,
            CallbackInfoReturnable<Map<String, Map<String, List<String>>>> cir
    ) {

        try {

            Path file = Path.of(filePath);

            // Cria o arquivo padrão caso ainda não exista
            if (!Files.exists(file)) {

                if (file.getParent() != null) {
                    Files.createDirectories(file.getParent());
                }

                Files.writeString(
                        file,
                        defaultJson,
                        StandardCharsets.UTF_8
                );

                ReskillableOr.LOGGER.info(
                        "[Reskillable OR] Arquivo criado: {}",
                        file
                );
            }

            // Lê o JSON original
            JsonElement rootElement = JsonParser.parseString(
                    Files.readString(file, StandardCharsets.UTF_8)
            );

            if (!rootElement.isJsonObject()) {
                throw new IllegalArgumentException(
                        "A raiz do JSON precisa ser um objeto."
                );
            }

            JsonObject root = rootElement.getAsJsonObject();

            RequirementType type = getRequirementType(configKey);

            if (type != null) {
                OrRequirementRules.clear(type);
            }

            JsonElement sectionElement = root.get(configKey);

            Map<String, List<String>> normalizedSection =
                    new LinkedHashMap<>();

            int legacyCount = 0;
            int orCount = 0;

            if (sectionElement != null && sectionElement.isJsonObject()) {

                JsonObject section = sectionElement.getAsJsonObject();

                for (Map.Entry<String, JsonElement> entry
                        : section.entrySet()) {

                    String target = entry.getKey();
                    JsonElement value = entry.getValue();

                    // FORMATO ANTIGO: lista de requisitos
                    if (value.isJsonArray()) {

                        List<String> requirements =
                                readStringArray(value, target, "lista antiga");

                        normalizedSection.put(target, requirements);

                        legacyCount++;

                        continue;
                    }

                    // FORMATO NOVO: objeto contendo all e any
                    if (value.isJsonObject()) {

                        JsonObject ruleObject = value.getAsJsonObject();

                        List<String> allStrings = readStringArray(
                                ruleObject.get("all"),
                                target,
                                "all"
                        );

                        List<String> anyStrings = readStringArray(
                                ruleObject.get("any"),
                                target,
                                "any"
                        );

                        List<Requirement> allRequirements =
                                parseRequirements(allStrings, target);

                        List<Requirement> anyRequirements =
                                parseRequirements(anyStrings, target);

                        // Guarda a regra para utilização posterior
                        if (type != null &&
                                (!allRequirements.isEmpty()
                                || !anyRequirements.isEmpty())) {

                            OrRequirementRules.put(
                                    type,
                                    target,
                                    allRequirements,
                                    anyRequirements
                            );

                            orCount++;
                        }

                        // Converte all + any em uma lista
                        // para manter a compatibilidade com o Reskillable
                        List<String> combined = new ArrayList<>(allStrings);
                        combined.addAll(anyStrings);

                        normalizedSection.put(target, combined);

                        continue;
                    }

                    ReskillableOr.LOGGER.warn(
                            "[Reskillable OR] Formato inválido para: {}",
                            target
                    );
                }
            }

            // Reconstrói o formato esperado pelo Reskillable
            Map<String, Map<String, List<String>>> result =
                    new LinkedHashMap<>();

            result.put(configKey, normalizedSection);

            // Impede que o carregador original tente interpretar
            // diretamente objetos all/any como listas de texto
            cir.setReturnValue(result);

            ReskillableOr.LOGGER.info(
                    "[Reskillable OR] {} carregado: {} regras antigas, {} regras AND/OR.",
                    configKey,
                    legacyCount,
                    orCount
            );

        } catch (Exception exception) {

            ReskillableOr.LOGGER.error(
                    "[Reskillable OR] Erro ao interpretar {}!",
                    filePath,
                    exception
            );

            // Em caso de erro, não interrompe o carregamento do jogo
            Map<String, Map<String, List<String>>> emptyResult =
                    new LinkedHashMap<>();

            emptyResult.put(configKey, new LinkedHashMap<>());

            cir.setReturnValue(emptyResult);
        }
    }

    private static RequirementType getRequirementType(String configKey) {

        return switch (configKey) {
            case "skillLocks" -> RequirementType.USE;
            case "craftSkillLocks" -> RequirementType.CRAFT;
            case "attackSkillLocks" -> RequirementType.ATTACK;
            default -> null;
        };
    }

    private static List<String> readStringArray(
            JsonElement element,
            String target,
            String field
    ) {

        List<String> result = new ArrayList<>();

        if (element == null) {
            return result;
        }

        if (!element.isJsonArray()) {

            ReskillableOr.LOGGER.warn(
                    "[Reskillable OR] Campo {} de {} precisa ser uma lista.",
                    field,
                    target
            );

            return result;
        }

        JsonArray array = element.getAsJsonArray();

        for (JsonElement value : array) {

            if (!value.isJsonPrimitive()
                    || !value.getAsJsonPrimitive().isString()) {

                ReskillableOr.LOGGER.warn(
                        "[Reskillable OR] Valor inválido em {} de {}.",
                        field,
                        target
                );

                continue;
            }

            result.add(value.getAsString().trim());
        }

        return result;
    }

    private static List<Requirement> parseRequirements(
            List<String> values,
            String target
    ) {

        List<Requirement> result = new ArrayList<>();

        for (String value : values) {

            // O formato original do Reskillable é skill:level
            int separator = value.indexOf(':');

            if (separator <= 0
                    || separator != value.lastIndexOf(':')
                    || separator == value.length() - 1) {

                ReskillableOr.LOGGER.warn(
                        "[Reskillable OR] Requisito inválido em {}: {}",
                        target,
                        value
                );

                continue;
            }

            String skill = value.substring(0, separator)
                    .trim()
                    .toLowerCase(Locale.ROOT);

            try {

                int level = Integer.parseInt(
                        value.substring(separator + 1).trim()
                );

                if (skill.isEmpty()) {
                    continue;
                }

                result.add(new Requirement(skill, level));

            } catch (NumberFormatException exception) {

                ReskillableOr.LOGGER.warn(
                        "[Reskillable OR] Nível inválido em {}: {}",
                        target,
                        value
                );
            }
        }

        return result;
    }
}
