package pl.dyniobot;

import java.util.ArrayDeque;
import java.util.Deque;
import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

public class Bot {
    public static int length = 9, width = 9, floors = 1, spacing = 4;
    public static boolean running;
    public static int done, total;

    private enum Phase { FARM, CLIMB, EXIT }
    private record Cell(int w, int l) {}

    private static final Deque<Cell> path = new ArrayDeque<>();
    private static Phase phase;
    private static BlockPos origin;
    private static Direction forward, right;
    private static int floor, stuck;
    private static Vec3d last;

    private static boolean autoJump;

    // puszcza atak, gdy celownik zjedzie z dyni, zanim gra zdazy uderzyc w lodyge
    public static void guard(MinecraftClient mc) {
        if (!running || mc.world == null) return;
        if (!(mc.crosshairTarget instanceof BlockHitResult hit
                && mc.world.getBlockState(hit.getBlockPos()).isOf(Blocks.PUMPKIN)))
            mc.options.attackKey.setPressed(false);
    }

    public static void start(MinecraftClient mc) {
        if (mc.player == null) return;
        ClientPlayerEntity p = mc.player;
        origin = BlockPos.ofFloored(p.getX(), p.getY() + 0.5, p.getZ());
        forward = p.getHorizontalFacing();
        right = forward.rotateYClockwise();
        floor = 0;
        done = 0;
        returning = false;
        total = length * width * floors;
        stuck = 0;
        last = p.getEntityPos();
        planFloor();
        autoJump = mc.options.getAutoJump().getValue();
        mc.options.getAutoJump().setValue(false);
        running = true;
    }

    public static void stop(String why) {
        if (!running) return;
        running = false;
        MinecraftClient mc = MinecraftClient.getInstance();
        release(mc);
        mc.options.getAutoJump().setValue(autoJump);
        if (mc.player != null) mc.player.sendMessage(Text.literal("Dyniobot: " + why), false);
    }

    private static void release(MinecraftClient mc) {
        mc.options.forwardKey.setPressed(false);
        mc.options.jumpKey.setPressed(false);
        mc.options.attackKey.setPressed(false);
    }

    private static int endW, endL; // gdzie kończy się trasa na piętrze

    // tylko rzędy, w których właśnie leżą dynie
    private static void planFloor() {
        phase = Phase.FARM;
        path.clear();
        var world = MinecraftClient.getInstance().world;
        int w = 0, l = 0;
        for (int col = 0; col < width; col++) {
            boolean pumpkins = false;
            for (int i = 0; i < length; i++)
                if (world.getBlockState(pos(col, i)).isOf(Blocks.PUMPKIN)) { pumpkins = true; break; }
            if (!pumpkins) continue;
            while (w < col) path.add(new Cell(++w, l)); // przejście w bok na końcu rzędu
            int goal = l == 0 ? length - 1 : 0;
            if (l == 0) path.add(new Cell(w, 0));
            while (l != goal) { l += goal > l ? 1 : -1; path.add(new Cell(w, l)); }
        }
        endW = w;
        endL = l;
        done = 0;
        total = path.size();
    }

    private static BlockPos pos(int w, int l) {
        return origin.offset(forward, l).offset(right, w).up(floor * spacing);
    }

    public static void tick(MinecraftClient mc) {
        if (!running) return;
        if (mc.player == null || mc.world == null) { running = false; release(mc); return; }
        if (mc.currentScreen != null) { release(mc); return; } // pauza przy otwartym oknie
        ClientPlayerEntity p = mc.player;
        release(mc);

        if (p.getEntityPos().squaredDistanceTo(last) > 0.04) { last = p.getEntityPos(); stuck = 0; }
        else if (++stuck > 100) { stop("utknąłem, sprawdź farmę"); return; }

        if (phase == Phase.CLIMB) {
            double targetY = origin.getY() + floor * spacing;
            mc.options.jumpKey.setPressed(true);
            if (p.getY() >= targetY + 0.4) phase = Phase.EXIT;
            return;
        }
        if (phase == Phase.EXIT) {
            Vec3d start = Vec3d.ofCenter(pos(0, 0));
            double along = (p.getX() - start.x) * forward.getOffsetX()
                    + (p.getZ() - start.z) * forward.getOffsetZ();
            if (along < -0.3) {
                p.setYaw(forward.getPositiveHorizontalDegrees());
                mc.options.forwardKey.setPressed(true);
                mc.options.jumpKey.setPressed(along < -0.6);
            } else planFloor();
            return;
        }

        Cell c = path.peek();
        if (c == null) { nextFloor(); return; }
        BlockPos target = pos(c.w(), c.l());

        if (mc.world.getBlockState(target).isOf(Blocks.PUMPKIN)) {
            stuck = 0;
            look(p, Vec3d.ofCenter(target));
            if (mc.crosshairTarget instanceof BlockHitResult hit && hit.getBlockPos().equals(target))
                mc.options.attackKey.setPressed(true);
            return;
        }

        Vec3d center = Vec3d.ofCenter(target);
        double dx = center.x - p.getX(), dz = center.z - p.getZ();
        if (dx * dx + dz * dz < 0.09) {
            path.poll();
            if (!returning && done < total) done++;
            return;
        }
        if (!look(p, new Vec3d(center.x, p.getEyeY() - 0.5, center.z))) return; // najpierw obrót
        mc.options.forwardKey.setPressed(true);
        // sprint tylko na farmie, nie przy wchodzeniu na drabinę
        if (!returning && p.getHungerManager().getFoodLevel() > 6) p.setSprinting(true);
    }

    // powrót na start i wejście w drabinę/wodę za plecami
    private static boolean returning;

    private static void nextFloor() {
        if (floor + 1 >= floors) { stop("farma zebrana"); return; }
        if (!returning) {
            returning = true;
            int w = endW;
            int l = endL;
            while (l > 0) path.add(new Cell(w, --l));
            while (w > 0) path.add(new Cell(--w, 0));
            path.add(new Cell(0, -1));
        } else {
            returning = false;
            floor++;
            phase = Phase.CLIMB;
        }
    }

    // płynny obrót: szybki na początku, łagodny przy celu; zwraca true, gdy można iść
    private static boolean look(ClientPlayerEntity p, Vec3d to) {
        Vec3d d = to.subtract(p.getEyePos());
        float yaw = (float) MathHelper.atan2(-d.x, d.z) * MathHelper.DEGREES_PER_RADIAN;
        float pitch = (float) -MathHelper.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z))
                * MathHelper.DEGREES_PER_RADIAN;
        float dYaw = MathHelper.wrapDegrees(yaw - p.getYaw());
        p.setYaw(p.getYaw() + MathHelper.clamp(dYaw * 0.4f, -25f, 25f));
        p.setPitch(p.getPitch() + MathHelper.clamp((pitch - p.getPitch()) * 0.35f, -15f, 15f));
        return Math.abs(dYaw) < 25f;
    }

}
