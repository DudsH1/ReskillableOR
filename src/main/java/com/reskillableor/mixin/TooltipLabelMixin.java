
package com.reskillableor.mixin;

import java.util.List;

import com.reskillableor.OrRequirementRules;
import com.reskillableor.OrRequirementRules.Rule;

import net.bandit.reskillable.client.Tooltip;
import net.bandit.reskillable.common.capabilities.SkillModel;
import net.bandit.reskillable.common.skills.Requirement;
import net.bandit.reskillable.common.skills.RequirementType;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;

import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = Tooltip.class, remap = false)
public abstract class TooltipLabelMixin {

    @Unique
    private int reskillableor$requirementIndex = 0;

    @Inject(
        method = "onTooltipDisplay",
        at = @At("HEAD"),
        remap = false
    )
    private void reskillableor$resetCounter(
            ItemTooltipEvent event,
            CallbackInfo ci
    ) {
        reskillableor$requirementIndex = 0;
    }

    // Intercepta a adição de cada requisito ao tooltip original
    @Redirect(
        method = "onTooltipDisplay",
        at = @At(
            value = "INVOKE",
            target = "Ljava/util/List;add(Ljava/lang/Object;)Z",
            ordinal = 2
        ),
        remap = false
    )
    private boolean reskillableor$addRequirementLabel(
            List<Component> tooltip,
            Object component,
            ItemTooltipEvent event
    ) {

        ResourceLocation itemId =
                BuiltInRegistries.ITEM.getKey(
                        event.getItemStack().getItem()
                );

        Rule rule = itemId == null
                ? null
                : OrRequirementRules.getRule(
                        itemId,
                        RequirementType.USE
                );

        int index = reskillableor$requirementIndex;

        // Primeiro grupo de requisitos
        if (index == 0) {

            boolean hasAlternatives =
                    rule != null && !rule.any().isEmpty();

            if (hasAlternatives && rule.all().isEmpty()) {

                addLabel(tooltip, "reskillableor.tooltip.any");

            } else {

                addLabel(tooltip, "reskillableor.tooltip.all");

            }
        }

        // Início do grupo OR quando existe AND + OR
        if (rule != null
                && !rule.all().isEmpty()
                && !rule.any().isEmpty()
                && index == rule.all().size()) {

            addLabel(tooltip, "reskillableor.tooltip.any");
        }

        Component displayComponent = (Component) component;

        // Verifica se a linha pertence ao grupo OR
        if (rule != null
                && !rule.any().isEmpty()
                && index >= rule.all().size()) {

            int alternativeIndex = index - rule.all().size();

            if (alternativeIndex < rule.any().size()) {

                Requirement requirement =
                        rule.any().get(alternativeIndex);

                var player = Minecraft.getInstance().player;

                if (player != null) {

                    SkillModel skillModel = SkillModel.get(player);

                    if (skillModel != null) {

                        boolean requirementMet =
                                skillModel.getSkillLevel(requirement.skill)
                                        >= requirement.level;

                        // Alternativa não atendida fica amarela
                        if (!requirementMet) {

                            displayComponent =
                                    ((MutableComponent) displayComponent)
                                            .copy()
                                            .withStyle(ChatFormatting.YELLOW);
                        }
                    }
                }
            }
        }

        reskillableor$requirementIndex++;

        // Mantém a linha original do Reskillable
        return tooltip.add(displayComponent);
    }

    @Unique
    private void addLabel(
            List<Component> tooltip,
            String translationKey
    ) {
        tooltip.add(
                Component.translatable(translationKey)
                        .withStyle(ChatFormatting.GRAY)
        );
    }
}