package com.evandev.redomesticate.api;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;

import java.util.Map;

public interface IPetbedDataEntity {
    Map<Identifier, Integer> redomesticate$getCachedEnchants();

    void redomesticate$setCachedEnchants(Map<Identifier, Integer> enchants);

    CompoundTag redomesticate$getEntityData();

    void redomesticate$setEntityData(CompoundTag nbt);
}
