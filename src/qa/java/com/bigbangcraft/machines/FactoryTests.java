package com.bigbangcraft.machines;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTest;
public class FactoryTests implements FabricGameTest {
    @GameTest(template=EMPTY_STRUCTURE)
    public void registry(GameTestHelper h) {
        for (Kind k:Kind.values()) h.assertTrue(Machines.BLOCKS.get(k)!=null,k.id);
        h.succeed();
    }
}
