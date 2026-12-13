package dev.real.material.api;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import dev.real.material.RealMaterial;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

public final class MaterialApi {
    private static final Map<ResourceLocation, Material> MATERIALS = new ConcurrentHashMap<>();
    private static volatile List<Provider> providers = List.of();

    private MaterialApi() {}

    static {
        metal("copper", 8.96, 1084.62, 220, 5.96e7, 401, 385, 50);
        metal("tin", 7.31, 231.93, 15, 9.1e6, 67, 228, 7);
        metal("zinc", 7.14, 419.53, 120, 1.69e7, 116, 388, 45);
        metal("iron", 7.87, 1538, 250, 1.0e7, 80, 450, 90);
        metal("carbon", 2.26, 3550, 20, 1.0e5, 120, 710, 10);
        registerMaterial(copperTin(0.1));
        alloy("brass", Map.of(id("copper"), 0.7, id("zinc"), 0.3), 930, 1.5, 0.31, 2.1);
        alloy("steel", Map.of(id("iron"), 0.99, id("carbon"), 0.01), 1500, 1.7, 0.65, 1.7);
    }

    private static ResourceLocation id(String name) { return ResourceLocation.fromNamespaceAndPath("real", name); }

    private static void metal(String name, double density, double celsius, double strength, double conductivity, double thermal, double heat, double hardness) {
        registerMaterial(new Material(id(name), "element", Map.of(id(name), 1.0), density, celsius + 273.15,
                strength, conductivity, thermal, heat, hardness));
    }

    private static void alloy(String name, Map<ResourceLocation, Double> ratios, double celsius, double strength, double conductivity, double hardness) {
        registerMaterial(mix(name, ratios, celsius, strength, conductivity, hardness));
    }

    private static Material mix(String name, Map<ResourceLocation, Double> ratios, double celsius, double strength, double conductivity, double hardness) {
        double density = 0, tensile = 0, electrical = 0, thermal = 0, heat = 0, hv = 0;
        for (var entry : ratios.entrySet()) {
            Material metal = MATERIALS.get(entry.getKey());
            double fraction = entry.getValue();
            density += fraction * metal.density();
            tensile += fraction * metal.tensileStrengthMPa();
            electrical += fraction * metal.conductivity();
            thermal += fraction * metal.thermalConductivity();
            heat += fraction * metal.specificHeat();
            hv += fraction * metal.hardnessHv();
        }
        return new Material(id(name), "alloy", ratios, density, celsius + 273.15, tensile * strength,
                electrical * conductivity, thermal * conductivity, heat, hv * hardness);
    }

    public static Material copperTin(double tinFraction) {
        if (!(tinFraction >= 0 && tinFraction <= 0.2)) throw new IllegalArgumentException("Tin fraction must be in [0, 0.2]");
        return mix("bronze", Map.of(id("copper"), 1 - tinFraction, id("tin"), tinFraction),
                1084.62 - 1346.2 * tinFraction, 1 + 5 * tinFraction, 1 / (1 + 50 * tinFraction), 1 + 20 * tinFraction);
    }

    public static void registerMaterial(Material material) { MATERIALS.putIfAbsent(material.id(), material); }
    public static Optional<Material> byId(ResourceLocation id) { return Optional.ofNullable(MATERIALS.get(id)); }
    public static double density(ResourceLocation id) { return byId(id).map(Material::density).orElse(0.0); }
    public static double tensileStrengthMPa(ResourceLocation id) { return byId(id).map(Material::tensileStrengthMPa).orElse(0.0); }
    public static double conductivity(ResourceLocation id) { return byId(id).map(Material::conductivity).orElse(0.0); }
    public static double meltingK(ResourceLocation id) { return byId(id).map(Material::meltingK).orElse(Double.NaN); }

    public static ItemStack cast(ResourceLocation material, CastType type, int amount) {
        if (amount < 1 || amount > 64) return ItemStack.EMPTY;
        if (id("bronze").equals(material)) {
            return new ItemStack(RealMaterial.item(switch (type) {
                case INGOT -> "bronze_ingot";
                case PIPE -> "bronze_pipe";
                case TOOL_HEAD -> "bronze_tool_head";
            }), amount);
        }
        if (type != CastType.INGOT) return ItemStack.EMPTY;
        if (id("copper").equals(material)) return new ItemStack(Items.COPPER_INGOT, amount);
        if (id("brass").equals(material)) return new ItemStack(RealMaterial.item("brass_ingot"), amount);
        if (id("steel").equals(material)) return new ItemStack(RealMaterial.item("steel_ingot"), amount);
        return ItemStack.EMPTY;
    }

    @FunctionalInterface
    public interface TemperatureProvider {
        // Return NaN where this provider does not own the workshop temperature.
        double temperatureK(Level level, BlockPos pos);
    }

    private record Provider(String id, int priority, TemperatureProvider source) {}
    private record Reading(String source, double kelvin) {}

    public static synchronized void registerTemperatureProvider(String id, int priority, TemperatureProvider provider) {
        var next = new ArrayList<>(providers);
        next.removeIf(existing -> existing.id.equals(id));
        next.add(new Provider(id, priority, provider));
        next.sort(Comparator.comparingInt(Provider::priority).reversed().thenComparing(Provider::id));
        providers = List.copyOf(next);
    }

    private static Reading sample(Level level, BlockPos pos, double fallbackK) {
        for (Provider provider : providers) {
            double kelvin = provider.source.temperatureK(level, pos);
            if (Double.isFinite(kelvin) && kelvin > 0) return new Reading(provider.id, kelvin);
        }
        return new Reading("real_material", fallbackK);
    }

    public static double temperatureK(Level level, BlockPos pos, double fallbackK) { return sample(level, pos, fallbackK).kelvin; }
    public static String temperatureSource(Level level, BlockPos pos) { return sample(level, pos, 293.15).source; }
}
