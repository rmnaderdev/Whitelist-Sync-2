package net.rmnad.whitelistsyncmod.mixin;

import net.minecraft.server.PlayerConfigEntry;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.dedicated.command.*;
import net.minecraft.text.Text;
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

        @Inject(method = "executeAdd", at = @At("HEAD"))
        private static void injectExecuteAdd(ServerCommandSource source, Collection<PlayerConfigEntry> targets, CallbackInfoReturnable<Integer> cir) {
            for (var target : targets) {
                SyncActions.whitelistAdd(new PlayerRef(target.id(), target.name()));
            }
        }

        @Inject(method = "executeRemove", at = @At("HEAD"))
        private static void injectExecuteRemove(ServerCommandSource source, Collection<PlayerConfigEntry> targets, CallbackInfoReturnable<Integer> cir) {
            for (var target : targets) {
                SyncActions.whitelistRemove(new PlayerRef(target.id(), target.name()));
            }
        }

    }

    @Mixin(OpCommand.class)
    public abstract static class MinecraftOpCommandMixin {

        @Inject(method = "op", at = @At("HEAD"))
        private static void injectOp(ServerCommandSource source, Collection<PlayerConfigEntry> targets, CallbackInfoReturnable<Integer> cir) {
            for (var target : targets) {
                SyncActions.opAdd(new PlayerRef(target.id(), target.name()));
            }
        }

    }

    @Mixin(DeOpCommand.class)
    public abstract static class MinecraftDeOpCommandMixin {

        @Inject(method = "deop", at = @At("HEAD"))
        private static void injectDeop(ServerCommandSource source, Collection<PlayerConfigEntry> targets, CallbackInfoReturnable<Integer> cir) {
            for (var target : targets) {
                SyncActions.opRemove(new PlayerRef(target.id(), target.name()));
            }
        }

    }

    @Mixin(BanCommand.class)
    public abstract static class MinecraftBanCommandMixin {

        @Inject(method = "ban", at = @At("HEAD"))
        private static void injectBan(ServerCommandSource source, Collection<PlayerConfigEntry> targets, Text reason, CallbackInfoReturnable<Integer> cir) {
            for (var target : targets) {
                SyncActions.bannedPlayerAdd(new PlayerRef(target.id(), target.name()), reason != null ? reason.getString() : null);
            }
        }

    }

    @Mixin(PardonCommand.class)
    public abstract static class MinecraftPardonCommandMixin {

        @Inject(method = "pardon", at = @At("HEAD"))
        private static void injectPardon(ServerCommandSource source, Collection<PlayerConfigEntry> targets, CallbackInfoReturnable<Integer> cir) {
            for (var target : targets) {
                SyncActions.bannedPlayerRemove(new PlayerRef(target.id(), target.name()));
            }
        }

    }

    @Mixin(BanIpCommand.class)
    public abstract static class MinecraftBanIpCommandMixin {

        @Inject(method = "banIp", at = @At("HEAD"))
        private static void injectBanIp(ServerCommandSource source, String targetIp, Text reason, CallbackInfoReturnable<Integer> cir) {
            SyncActions.bannedIpAdd(targetIp, reason != null ? reason.getString() : null);
        }

    }

    @Mixin(PardonIpCommand.class)
    public abstract static class MinecraftPardonIpCommandMixin {

        @Inject(method = "pardonIp", at = @At("HEAD"))
        private static void injectPardonIp(ServerCommandSource source, String target, CallbackInfoReturnable<Integer> cir) {
            SyncActions.bannedIpRemove(target);
        }

    }
}
