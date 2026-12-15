package net.rmnad.core.testutil;

import net.rmnad.core.callbacks.IServerControl;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * In-memory {@link IServerControl} for unit tests: does nothing but record
 * every call so tests can assert exactly which sync operations the core
 * asked the (fake) server to apply, in order.
 */
public class FakeServerControl implements IServerControl {

    public static final class Call {
        public final String method;
        public final Object[] args;

        Call(String method, Object... args) {
            this.method = method;
            this.args = args;
        }

        @Override
        public String toString() {
            StringBuilder sb = new StringBuilder(method).append('(');
            for (int i = 0; i < args.length; i++) {
                if (i > 0) sb.append(", ");
                sb.append(args[i]);
            }
            return sb.append(')').toString();
        }
    }

    public final List<Call> calls = new ArrayList<>();

    public long count(String method) {
        return calls.stream().filter(c -> c.method.equals(method)).count();
    }

    public Call single(String method) {
        List<Call> matching = new ArrayList<>();
        for (Call c : calls) {
            if (c.method.equals(method)) matching.add(c);
        }
        if (matching.size() != 1) {
            throw new AssertionError("expected exactly one " + method + " call, got " + matching.size()
                    + " — all calls: " + calls);
        }
        return matching.get(0);
    }

    @Override
    public void addWhitelistPlayer(UUID uuid, String name) {
        calls.add(new Call("addWhitelistPlayer", uuid, name));
    }

    @Override
    public void removeWhitelistPlayer(UUID uuid, String name) {
        calls.add(new Call("removeWhitelistPlayer", uuid, name));
    }

    @Override
    public void addOpPlayer(UUID uuid, String name) {
        calls.add(new Call("addOpPlayer", uuid, name));
    }

    @Override
    public void removeOpPlayer(UUID uuid, String name) {
        calls.add(new Call("removeOpPlayer", uuid, name));
    }

    @Override
    public void addBannedPlayer(UUID uuid, String name, String reason) {
        calls.add(new Call("addBannedPlayer", uuid, name, reason));
    }

    @Override
    public void removeBannedPlayer(UUID uuid, String name) {
        calls.add(new Call("removeBannedPlayer", uuid, name));
    }

    @Override
    public void addBannedIp(String ip, String reason) {
        calls.add(new Call("addBannedIp", ip, reason));
    }

    @Override
    public void removeBannedIp(String ip) {
        calls.add(new Call("removeBannedIp", ip));
    }

    @Override
    public void checkWhitelistEnabled() {
        calls.add(new Call("checkWhitelistEnabled"));
    }

    @Override
    public void versionCheck() {
        calls.add(new Call("versionCheck"));
    }
}
