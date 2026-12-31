package com.bigbangcraft.machines;

import java.util.*;
import net.fabricmc.api.ModInitializer;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
public final class Machines implements ModInitializer {
    public static final String ID="bigbangmachines";
    public static final Map<Kind, Block> BLOCKS=new EnumMap<>(Kind.class);
    public static ResourceLocation id(String path) {return ResourceLocation.fromNamespaceAndPath(ID,path);}
    @Override public void onInitialize() {
        Parts.register();
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STARTING.register(s -> Rules.reload());
        for (Kind k:Kind.values()) {
            var block = new Block(BlockBehaviour.Properties.of().strength(3,3600000).noOcclusion());
            Registry.register(BuiltInRegistries.BLOCK,id(k.id),block);
            BLOCKS.put(k,block);
            Registry.register(BuiltInRegistries.ITEM,id(k.id),new BlockItem(block,new Item.Properties()));
        }
    }
}
