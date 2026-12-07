
package com.reskillableor.network;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.reskillableor.OrRequirementRules;
import com.reskillableor.OrRequirementRules.Rule;
import com.reskillableor.ReskillableOr;

import net.bandit.reskillable.Configuration;
import net.bandit.reskillable.common.skills.Requirement;
import net.bandit.reskillable.common.skills.RequirementType;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;

import net.minecraft.server.level.ServerPlayer;

import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public final class NetworkHandler {

    private NetworkHandler() {
    }

    // Registra nosso pacote de sincronização
    public static void register(RegisterPayloadHandlersEvent event) {

        event.registrar("1").playToClient(
                RulesSyncPayload.TYPE,
                RulesSyncPayload.STREAM_CODEC,
                NetworkHandler::handleRulesSync
        );

    }

    // Executado quando um jogador entra no servidor
    public static void onPlayerLoggedIn(
            PlayerEvent.PlayerLoggedInEvent event
    ) {

        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }

        CompoundTag data = createSyncData();

        PacketDistributor.sendToPlayer(
                player,
                new RulesSyncPayload(data)
        );

        ReskillableOr.LOGGER.info(
                "[Reskillable OR] Regras enviadas para {}",
                player.getName().getString()
        );
    }

    // Prepara todas as configurações do servidor
    private static CompoundTag createSyncData() {

        CompoundTag data = new CompoundTag();

        // Requisitos convencionais do Reskillable
        data.put("use", writeRequirementMap(
                Configuration.getSkillLocks()
        ));

        data.put("craft", writeRequirementMap(
                Configuration.getCraftSkillLocks()
        ));

        data.put("attack", writeRequirementMap(
                Configuration.getAttackSkillLocks()
        ));

        // Requisitos personalizados AND/OR
        data.put("orRules", writeOrRules());

        return data;
    }

    // Converte o mapa original de requisitos para NBT
    private static CompoundTag writeRequirementMap(
            Map<String, Requirement[]> source
    ) {

        CompoundTag result = new CompoundTag();

        if (source == null) {
            return result;
        }

        source.forEach((target, requirements) -> {

            ListTag list = new ListTag();

            if (requirements != null) {

                for (Requirement requirement : requirements) {

                    if (requirement == null) {
                        continue;
                    }

                    CompoundTag entry = writeRequirement(requirement);

                    list.add(entry);
                }
            }

            result.put(target, list);
        });

        return result;
    }

    // Converte uma lista de regras AND/OR
    private static ListTag writeRequirementList(
            List<Requirement> requirements
    ) {

        ListTag result = new ListTag();

        for (Requirement requirement : requirements) {
            result.add(writeRequirement(requirement));
        }

        return result;
    }

    private static CompoundTag writeRequirement(Requirement requirement) {

        CompoundTag result = new CompoundTag();

        result.putString("skill", requirement.skill);
        result.putInt("level", requirement.level);

        return result;
    }

    // Prepara os grupos AND/OR para transmissão
    private static CompoundTag writeOrRules() {

        CompoundTag result = new CompoundTag();

        Map<RequirementType, Map<String, Rule>> snapshot =
                OrRequirementRules.snapshot();

        for (RequirementType type : RequirementType.values()) {

            CompoundTag targets = new CompoundTag();

            Map<String, Rule> rules = snapshot.get(type);

            if (rules != null) {

                rules.forEach((target, rule) -> {

                    CompoundTag ruleTag = new CompoundTag();

                    ruleTag.put(
                            "all",
                            writeRequirementList(rule.all())
                    );

                    ruleTag.put(
                            "any",
                            writeRequirementList(rule.any())
                    );

                    targets.put(target, ruleTag);
                });
            }

            result.put(type.name(), targets);
        }

        return result;
    }

    // Recebe os dados no cliente e aplica as configurações
    private static void handleRulesSync(
            RulesSyncPayload payload,
            IPayloadContext context
    ) {

        CompoundTag data = payload.data();

        // Recupera os requisitos convencionais
        Map<String, Requirement[]> use =
                readRequirementMap(data.getCompound("use"));

        Map<String, Requirement[]> craft =
                readRequirementMap(data.getCompound("craft"));

        Map<String, Requirement[]> attack =
                readRequirementMap(data.getCompound("attack"));

        // O setter do Reskillable para USE adiciona as entradas.
        // Por isso, limpamos o mapa anterior primeiro.
        Map<String, Requirement[]> oldUse =
                Configuration.getSkillLocks();

        if (oldUse != null) {
            oldUse.clear();
        }

        Configuration.setSkillLocks(use);
        Configuration.setCraftSkillLocks(craft);
        Configuration.setAttackSkillLocks(attack);

        // Recupera e substitui as regras AND/OR
        OrRequirementRules.replaceAll(
                readOrRules(data.getCompound("orRules"))
        );

        ReskillableOr.LOGGER.info(
                "[Reskillable OR] Configurações do servidor sincronizadas com sucesso."
        );
    }

    // Reconstrói os mapas convencionais
    private static Map<String, Requirement[]> readRequirementMap(
            CompoundTag source
    ) {

        Map<String, Requirement[]> result = new HashMap<>();

        for (String target : source.getAllKeys()) {

            ListTag list = source.getList(
                    target,
                    Tag.TAG_COMPOUND
            );

            Requirement[] requirements = new Requirement[list.size()];

            for (int i = 0; i < list.size(); i++) {
                requirements[i] = readRequirement(list.getCompound(i));
            }

            result.put(target, requirements);
        }

        return result;
    }

    // Reconstrói uma lista de requisitos
    private static List<Requirement> readRequirementList(
            ListTag source
    ) {

        List<Requirement> result = new ArrayList<>();

        for (int i = 0; i < source.size(); i++) {
            result.add(readRequirement(source.getCompound(i)));
        }

        return result;
    }

    private static Requirement readRequirement(CompoundTag source) {

        return new Requirement(
                source.getString("skill"),
                source.getInt("level")
        );
    }

    // Reconstrói os grupos AND/OR
    private static Map<RequirementType, Map<String, Rule>> readOrRules(
            CompoundTag source
    ) {

        Map<RequirementType, Map<String, Rule>> result =
                new EnumMap<>(RequirementType.class);

        for (RequirementType type : RequirementType.values()) {

            CompoundTag targets = source.getCompound(type.name());

            Map<String, Rule> rules = new HashMap<>();

            for (String target : targets.getAllKeys()) {

                CompoundTag ruleTag = targets.getCompound(target);

                List<Requirement> all = readRequirementList(
                        ruleTag.getList("all", Tag.TAG_COMPOUND)
                );

                List<Requirement> any = readRequirementList(
                        ruleTag.getList("any", Tag.TAG_COMPOUND)
                );

                rules.put(target, new Rule(all, any));
            }

            result.put(type, rules);
        }

        return result;
    }
}
