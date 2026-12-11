package com.evandev.redomesticate.config;

import com.evandev.redomesticate.Constants;
import com.evandev.redomesticate.platform.Services;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.enchantment.Enchantment;

import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;

public class ModConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final File CONFIG_FILE = Services.PLATFORM.getConfigDirectory().resolve("minepets-base.json").toFile();
    private static ModConfig INSTANCE;

    public boolean trinaryCommandSystem = true;
    public boolean tameableHorse = true;
    public boolean tameableFox = true;
    public boolean swingThroughPets = true;
    public boolean rottenApple = false;
    public boolean petBedRespawns = false;
    public boolean rabbitsScareRavagers = false;
    public int petStoreVillageWeight = 0;
    public boolean disablePetTeleportation = false;
    public boolean petWontAttackWhenInjured = true;
    public double petInjuredStatusHealthRatio = 0.2D;

    public boolean petCurseEnchantmentsLootOnly = true;
    public double blazingProtectionLootChance = 0.0D;
    public double sinisterCarrotLootChance = 0.0D;
    public double bubblingLootChance = 0.0D;
    public double vampirismLootChance = 0.0D;
    public double voidCloudLootChance = 0.0D;
    public double muffledLootChance = 0.0D;
    public double oreScentingLootChance = 0.0D;

    public boolean enableAmphibious = false;
    public boolean enableBlightCurse = false;
    public boolean enableBubbling = false;
    public boolean enableChainLightning = false;
    public boolean enableCharisma = false;
    public boolean enableDiscJockey = false;
    public boolean enableHealthBoost = false;
    public boolean enableImmunityFrame = false;
    public boolean enableFireproof = false;
    public boolean enableDeflection = false;
    public boolean enableSpeedster = false;
    public boolean enableHealingAura = false;
    public boolean enableHealthSiphon = false;
    public boolean enableRejuvenation = false;
    public boolean enableVampire = false;
    public boolean enableLinkedInventory = false;
    public boolean enablePsychicWall = false;
    public boolean enableShepherd = false;
    public boolean enableMagnetic = false;
    public boolean enableInfamyCurse = false;
    public boolean enableGluttonous = false;
    public boolean enableIntimidation = false;
    public boolean enableOreScenting = false;
    public boolean enableMuffled = false;
    public boolean enablePoisonResistance = false;
    public boolean enableFrostFang = false;
    public boolean enableWarpingBite = false;
    public boolean enableShadowHands = false;
    public boolean enableTetheredTeleport = false;
    public boolean enableImmaturityCurse = false;
    public boolean enableBlazingProtection = false;
    public boolean enableTotalRecall = false;
    public boolean enableDefusal = false;
    public boolean enableVoidCloud = false;
    public boolean enableUndeadCurse = false;
    public boolean enablePetRoamingRadius = false;
    public int petRoamingRadius = 32;

    public static ModConfig get() {
        if (INSTANCE == null) {
            load();
        }
        INSTANCE.petBedRespawns = false;
        INSTANCE.enablePetRoamingRadius = false;
        INSTANCE.petStoreVillageWeight = 0;
        return INSTANCE;
    }

    public static void load() {
        if (CONFIG_FILE.exists()) {
            try (FileReader reader = new FileReader(CONFIG_FILE)) {
                INSTANCE = GSON.fromJson(reader, ModConfig.class);
            } catch (Exception e) {
                Constants.LOG.error("Failed to load " + Constants.MOD_ID + ".json", e);
                INSTANCE = new ModConfig();
                save();
            }
        } else {
            INSTANCE = new ModConfig();
            save();
        }
    }

    public static void save() {
        try (FileWriter writer = new FileWriter(CONFIG_FILE)) {
            GSON.toJson(INSTANCE, writer);
        } catch (IOException e) {
            Constants.LOG.error("Failed to save " + Constants.MOD_ID + ".json", e);
        }
    }

    public boolean isEnchantmentEnabled(ResourceKey<Enchantment> enchantKey) {
        return enchantKey != null && isEnchantmentEnabled(enchantKey.identifier());
    }

    public boolean isEnchantmentEnabled(Identifier location) {
        if (location == null) return true;

        return switch (location.getPath()) {
            case "amphibious" -> enableAmphibious;
            case "blight_curse" -> enableBlightCurse;
            case "bubbling" -> enableBubbling;
            case "chain_lightning" -> enableChainLightning;
            case "charisma" -> enableCharisma;
            case "disc_jockey" -> enableDiscJockey;
            case "health_boost" -> enableHealthBoost;
            case "immunity_frame" -> enableImmunityFrame;
            case "fireproof" -> enableFireproof;
            case "deflection" -> enableDeflection;
            case "speedster" -> enableSpeedster;
            case "healing_aura" -> enableHealingAura;
            case "health_siphon" -> enableHealthSiphon;
            case "rejuvenation" -> enableRejuvenation;
            case "vampire" -> enableVampire;
            case "linked_inventory" -> enableLinkedInventory;
            case "psychic_wall" -> enablePsychicWall;
            case "herding" -> enableShepherd;
            case "magnetic" -> enableMagnetic;
            case "infamy_curse" -> enableInfamyCurse;
            case "gluttonous" -> enableGluttonous;
            case "intimidation" -> enableIntimidation;
            case "ore_scenting" -> enableOreScenting;
            case "muffled" -> enableMuffled;
            case "poison_resistance" -> enablePoisonResistance;
            case "frost_fang" -> enableFrostFang;
            case "warping_bite" -> enableWarpingBite;
            case "shadow_hands" -> enableShadowHands;
            case "tethered_teleport" -> enableTetheredTeleport;
            case "immaturity_curse" -> enableImmaturityCurse;
            case "blazing_protection" -> enableBlazingProtection;
            case "total_recall" -> enableTotalRecall;
            case "defusal" -> enableDefusal;
            case "void_cloud" -> enableVoidCloud;
            case "undead_curse" -> enableUndeadCurse;
            default -> true;
        };
    }
}