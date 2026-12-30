package net.rmnad.whitelistsyncmod;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.Mod;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.event.FMLServerStartedEvent;
import cpw.mods.fml.common.event.FMLServerStartingEvent;
import cpw.mods.fml.common.event.FMLServerStoppingEvent;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import net.minecraft.server.MinecraftServer;
import net.minecraftforge.common.MinecraftForge;
import net.rmnad.core.Log;
import net.rmnad.core.WhitelistSyncCore;
import net.rmnad.core.logging.LogMessages;
import net.rmnad.core.sync.MainThreadServerControl;

import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;

// acceptableRemoteVersions = "*": players can join without having the mod installed.
@Mod(modid = WhitelistSync2.MODID, name = "Whitelist Sync 2", version = Tags.VERSION, acceptableRemoteVersions = "*")
public class WhitelistSync2 {

    public static final String MODID = "whitelistsync2";

    // Forge 1.7.10 has no way to run a task on the server thread, so onServerTick does it.
    private final Queue<Runnable> serverThreadTasks = new ConcurrentLinkedQueue<>();

    @Mod.EventHandler
    public void onPreInit(FMLPreInitializationEvent event) {
        Log.setLogger(new ForgeLogger());
        Log.info(LogMessages.HELLO_MESSAGE);

        WhitelistSyncCore.LoadConfig(event.getModConfigurationDirectory());
    }

    @Mod.EventHandler
    public void onServerStarting(FMLServerStartingEvent event) {
        if (event.getServer().isDedicatedServer()) {
            event.registerServerCommand(new WhitelistSyncCommand());
        }
    }

    @Mod.EventHandler
    public void onServerStarted(FMLServerStartedEvent event) {
        MinecraftServer server = MinecraftServer.getServer();
        // Single-player worlds have no whitelist to sync, and lack some of the server
        // methods the mod calls.
        if (!server.isDedicatedServer()) {
            return;
        }

        FMLCommonHandler.instance().bus().register(this);
        MinecraftForge.EVENT_BUS.register(new CommandsListener());
        WhitelistSyncCore.SetupWhitelistSync(new MainThreadServerControl(new ServerControl(server), serverThreadTasks::add));
    }

    @SubscribeEvent
    public void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase == TickEvent.Phase.START) {
            Runnable task = serverThreadTasks.poll();
            if (task != null) {
                task.run();
            }
        }
    }

    @Mod.EventHandler
    public void onServerStopping(FMLServerStoppingEvent event) {
        WhitelistSyncCore.ShutdownWhitelistSync();
    }
}
