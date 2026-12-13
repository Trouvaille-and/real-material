package dev.real.material.api;

import java.util.Map;
import net.minecraft.resources.ResourceLocation;

public record Material(ResourceLocation id, String category, Map<ResourceLocation, Double> composition,
        double density, double meltingK, double tensileStrengthMPa, double conductivity,
        double thermalConductivity, double specificHeat, double hardnessHv) {
    public Material {
        composition = Map.copyOf(composition);
    }
}
