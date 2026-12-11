package dd.screens;

import com.dreamdisplays.platform.server.managers.SelectionManager;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;

/**
 * Builds two side-by-side displays in a fresh flat world, links them into a Sync Group, then
 * screenshots the display menu, the Admin screen and the displays in the world. Screenshots land
 * in the run directory's screenshots/ folder, where the workflow picks them up.
 */
public class DreamDisplaysScreenshots implements FabricClientGameTest {
    private static final String WORLD = "minecraft:overworld";

    @Override
    public void runTest(ClientGameTestContext context) {
        try (TestSingleplayerContext sp = context.worldBuilder().create()) {
            // Let the world finish loading (the chunk-render wait's accessor name varies by version).
            context.waitTicks(100);

            sp.getServer().runCommand("op @a");
            sp.getServer().runCommand("gamemode creative @a");
            sp.getServer().runCommand("time set 6000");
            sp.getServer().runCommand("weather clear");
            sp.getServer().runCommand("fill -6 -61 -9 6 -50 3 minecraft:air");
            sp.getServer().runCommand("fill -6 -61 -9 6 -61 3 minecraft:smooth_stone");
            // Two 4x3 walls side by side, facing south, so the displays touch and can be linked.
            sp.getServer().runCommand("fill -4 -60 -6 3 -58 -6 minecraft:black_concrete");
            sp.getServer().runCommand("tp @a 0.5 -60 0.5 180 0");
            context.waitTicks(20);

            createDisplay(context, sp, new BlockPos(-4, -60, -6), new BlockPos(-1, -58, -6));
            createDisplay(context, sp, new BlockPos(0, -60, -6), new BlockPos(3, -58, -6));

            lookAt(context, sp, "-2 -59 -6");
            command(context, "display name this Lobby-Left");
            lookAt(context, sp, "2 -59 -6");
            command(context, "display name this Lobby-Right");
            command(context, "display link this Lobby-Left");
            context.waitTicks(20);

            // The two screens in the world.
            sp.getServer().runCommand("tp @a 0.5 -59.5 4.5 180 5");
            context.waitTicks(40);
            context.takeScreenshot("dd-displays-in-world");

            // Display menu: sneak + use while looking at the right-hand display.
            lookAt(context, sp, "2 -59 -6");
            context.getInput().holdKey(options -> options.keyShift);
            context.waitTicks(5);
            context.getInput().pressKey(options -> options.keyUse);
            context.waitTicks(5);
            context.getInput().releaseKey(options -> options.keyShift);
            context.waitTicks(60);
            context.takeScreenshot("dd-display-menu");
            context.setScreen(() -> null);
            context.waitTicks(10);

            // Admin screen.
            command(context, "display admin");
            context.waitTicks(60);
            context.takeScreenshot("dd-admin-screen");
            context.setScreen(() -> null);
        }
    }

    private static void createDisplay(ClientGameTestContext context, TestSingleplayerContext sp, BlockPos a, BlockPos b) {
        sp.getServer().runOnServer(server -> {
            ServerPlayer player = server.getPlayerList().getPlayers().get(0);
            SelectionManager.INSTANCE.setFirstPoint(player, a, WORLD, Direction.SOUTH);
            SelectionManager.INSTANCE.setSecondPoint(player, b, WORLD);
        });
        context.waitTicks(2);
        command(context, "display create");
        context.waitTicks(20);
    }

    private static void lookAt(ClientGameTestContext context, TestSingleplayerContext sp, String target) {
        sp.getServer().runCommand("tp @a 0.5 -60 0.5 facing " + target);
        context.waitTicks(10);
    }

    private static void command(ClientGameTestContext context, String command) {
        context.runOnClient(client -> client.player.connection.sendCommand(command));
        context.waitTicks(10);
    }
}
