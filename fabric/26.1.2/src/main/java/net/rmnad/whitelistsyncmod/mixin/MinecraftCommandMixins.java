package net.rmnad.whitelistsyncmod.mixin;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.server.commands.*;
import net.minecraft.server.players.NameAndId;
import net.rmnad.core.models.PlayerRef;
import net.rmnad.core.sync.SyncActions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Collection;

public class MinecraftCommandMixins {

    @Mixin(WhitelistCommand.class)
    public abstract static class MinecraftWhitelistCommandMixin {

        @Inject(method = "addPlayers", at = @At("HEAD"))
        private static void injectExecuteAdd(CommandSourceStack source, Collection<NameAndId> targets, CallbackInfoReturnable<Integer> cir) {
            for (var target : targets) {
                SyncActions.whitelistAdd(new PlayerRef(target.id(), target.name()));
            }
        }

        @Inject(method = "removePlayers", at = @At("HEAD"))
        private static void injectExecuteRemove(CommandSourceStack source, Collection<NameAndId> targets, CallbackInfoReturnable<Integer> cir) {
            for (var target : targets) {
                SyncActions.whitelistRemove(new PlayerRef(target.id(), target.name()));
            }
        }

    }

    @Mixin(OpCommand.class)
    public abstract static class MinecraftOpCommandMixin {

        @Inject(method = "opPlayers", at = @At("HEAD"))
        private static void injectOp(CommandSourceStack source, Collection<NameAndId> targets, CallbackInfoReturnable<Integer> cir) {
            for (var target : targets) {
                SyncActions.opAdd(new PlayerRef(target.id(), target.name()));
            }
        }

    }

    @Mixin(DeOpCommands.class)
    public abstract static class MinecraftDeOpCommandMixin {

        @Inject(method = "deopPlayers", at = @At("HEAD"))
        private static void injectDeop(CommandSourceStack source, Collection<NameAndId> players, CallbackInfoReturnable<Integer> cir) {
            for (var player : players) {
                SyncActions.opRemove(new PlayerRef(player.id(), player.name()));
            }
        }

    }

    @Mixin(BanPlayerCommands.class)
    public abstract static class MinecraftBanCommandMixin {

        @Inject(method = "banPlayers", at = @At("HEAD"))
        private static void injectBan(CommandSourceStack source, Collection<NameAndId> players, Component reason, CallbackInfoReturnable<Integer> cir) {
            for (var player : players) {
                SyncActions.bannedPlayerAdd(new PlayerRef(player.id(), player.name()), reason != null ? reason.getString() : null);
            }
        }

    }

    @Mixin(PardonCommand.class)
    public abstract static class MinecraftPardonCommandMixin {

        @Inject(method = "pardonPlayers", at = @At("HEAD"))
        private static void injectPardon(CommandSourceStack source, Collection<NameAndId> players, CallbackInfoReturnable<Integer> cir) {
            for (var player : players) {
                SyncActions.bannedPlayerRemove(new PlayerRef(player.id(), player.name()));
            }
        }

    }

    @Mixin(BanIpCommands.class)
    public abstract static class MinecraftBanIpCommandMixin {

        @Inject(method = "banIp", at = @At("HEAD"))
        private static void injectBanIp(CommandSourceStack source, String ip, Component reason, CallbackInfoReturnable<Integer> cir) {
            SyncActions.bannedIpAdd(ip, reason != null ? reason.getString() : null);
        }

    }

    @Mixin(PardonIpCommand.class)
    public abstract static class MinecraftPardonIpCommandMixin {

        @Inject(method = "unban", at = @At("HEAD"))
        private static void injectPardonIp(CommandSourceStack source, String ip, CallbackInfoReturnable<Integer> cir) {
            SyncActions.bannedIpRemove(ip);
        }

    }
}
