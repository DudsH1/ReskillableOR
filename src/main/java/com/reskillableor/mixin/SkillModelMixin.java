
package com.reskillableor.mixin;

import java.util.ArrayList;
import java.util.List;

import com.reskillableor.OrRequirementRules;
import com.reskillableor.OrRequirementRules.Rule;

import net.bandit.reskillable.common.capabilities.SkillModel;
import net.bandit.reskillable.common.skills.Requirement;
import net.bandit.reskillable.common.skills.RequirementType;

import net.minecraft.resources.ResourceLocation;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = SkillModel.class, remap = false)
public abstract class SkillModelMixin {

    @Inject(
        method = "getUnmetRequirements",
        at = @At("HEAD"),
        cancellable = true,
        remap = false
    )
    private void reskillableor$applyAndOr(
            ResourceLocation target,
            RequirementType type,
            CallbackInfoReturnable<List<Requirement>> cir
    ) {

        Rule rule = OrRequirementRules.getRule(target, type);

        if (rule == null) {
            return;
        }

        SkillModel model = (SkillModel) (Object) this;

        List<Requirement> unmet = new ArrayList<>();

        // Requisitos obrigatórios (AND)
        for (Requirement requirement : rule.all()) {

            int currentLevel = model.getSkillLevel(requirement.skill);

            if (currentLevel < requirement.level) {
                unmet.add(requirement);
            }
        }

        // Requisitos alternativos (OR)
        if (!rule.any().isEmpty()) {

            boolean atLeastOneMet = false;

            for (Requirement requirement : rule.any()) {

                int currentLevel = model.getSkillLevel(requirement.skill);

                if (currentLevel >= requirement.level) {
                    atLeastOneMet = true;
                    break;
                }
            }

            if (!atLeastOneMet) {
                unmet.addAll(rule.any());
            }
        }

        cir.setReturnValue(unmet);
    }
}