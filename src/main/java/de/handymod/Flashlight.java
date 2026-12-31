package de.handymod;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Licht nur auf deinem PC, der Server bekommt nichts davon mit.
 * Realistisch: unsichtbarer Lichtblock, der mit dir wandert. Fullbright: Nachtsicht-Effekt.
 */
public final class Flashlight {
    private Flashlight() {}

    private static Object level;
    private static BlockPos placed;
    private static BlockState before;
    private static MobEffectInstance ownEffect;

    public static void tick(Minecraft mc) {
        if (mc.level != level) {              // neue Welt: alte Positionen vergessen
            level = mc.level;
            placed = null;
            ownEffect = null;
        }
        if (mc.level == null || mc.player == null) return;
        Config c = HandyMod.config;
        boolean full = c.lamp && c.lampFullbright;

        if (full && !mc.player.hasEffect(MobEffects.NIGHT_VISION)) {
            ownEffect = new MobEffectInstance(MobEffects.NIGHT_VISION, -1, 0, false, false, false);
            mc.player.addEffect(ownEffect);
        } else if (!full && ownEffect != null) {
            // echte Nachtsicht vom Server nicht wegnehmen
            if (mc.player.getEffect(MobEffects.NIGHT_VISION) == ownEffect) mc.player.removeEffect(MobEffects.NIGHT_VISION);
            ownEffect = null;
        }

        int light = c.lamp && !c.lampFullbright ? 15 : 0;
        if (c.handLight)
            light = Math.max(light, Math.max(emission(mc.player.getMainHandItem()), emission(mc.player.getOffhandItem())));
        place(mc, light);
    }

    private static int emission(ItemStack stack) {
        return stack.isEmpty() ? 0 : Block.byItem(stack.getItem()).defaultBlockState().getLightEmission();
    }

    private static void place(Minecraft mc, int light) {
        BlockPos target = null;
        if (light > 0) {
            BlockPos feet = mc.player.blockPosition();
            for (BlockPos p : new BlockPos[]{feet.above(), feet, feet.above(2)}) {
                if (p.equals(placed) || mc.level.getBlockState(p).isAir()) { target = p; break; }
            }
        }
        if (placed != null && !placed.equals(target)) {
            if (mc.level.getBlockState(placed).is(Blocks.LIGHT)) mc.level.setBlock(placed, before, 3);
            placed = null;
        }
        if (target == null) return;
        BlockState wanted = Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, light);
        BlockState now = mc.level.getBlockState(target);
        if (now.equals(wanted)) return;
        if (placed == null) before = now;
        placed = target.immutable();
        mc.level.setBlock(placed, wanted, 3);
    }
}
