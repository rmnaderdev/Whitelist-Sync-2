package net.rmnad.whitelistsyncmod;

import net.minecraft.command.CommandBase;
import net.minecraft.command.ICommandSender;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.EnumChatFormatting;
import net.rmnad.core.sync.SyncCommands;

import java.util.List;

/**
 * /wl command, a thin wrapper around the shared SyncCommands implementation.
 */
public class WhitelistSyncCommand extends CommandBase {

    @Override
    public String getCommandName() {
        return "wl";
    }

    @Override
    public String getCommandUsage(ICommandSender sender) {
        return SyncCommands.USAGE;
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 3;
    }

    @Override
    public void processCommand(ICommandSender sender, String[] args) {
        for (SyncCommands.Result result : SyncCommands.execute(args)) {
            ChatComponentText message = new ChatComponentText(result.getMessage());
            if (!result.isSuccess()) {
                message.getChatStyle().setColor(EnumChatFormatting.RED);
            }
            sender.addChatMessage(message);
        }
    }

    @Override
    public List<String> addTabCompletionOptions(ICommandSender sender, String[] args) {
        return SyncCommands.complete(args);
    }
}
