package net.rmnad.core.testutil;

import io.reactivex.rxjava3.annotations.Nullable;
import net.rmnad.core.models.BannedPlayer;
import net.rmnad.core.models.OppedPlayer;
import net.rmnad.core.models.WhitelistedPlayer;
import net.rmnad.core.services.BaseService;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * In-memory {@link BaseService} for unit tests. Records mutating calls and
 * serves reads from plain collections — no database, no threads, no I/O.
 */
public class FakeBaseService implements BaseService {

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
    public boolean initializeDatabase() {
        return true;
    }

    @Override
    public ArrayList<WhitelistedPlayer> getWhitelistedPlayersFromDatabase() {
        return new ArrayList<>();
    }

    @Override
    public ArrayList<OppedPlayer> getOppedPlayersFromDatabase() {
        return new ArrayList<>();
    }

    @Override
    public ArrayList<BannedPlayer> getBannedPlayersFromDatabase() {
        return new ArrayList<>();
    }

    @Override
    public ArrayList<String> getBannedIpsFromDatabase() {
        return new ArrayList<>();
    }

    @Override
    public boolean pushLocalWhitelistToDatabase() {
        return true;
    }

    @Override
    public boolean pushLocalOpsToDatabase() {
        return true;
    }

    @Override
    public boolean pushLocalBannedPlayersToDatabase() {
        return true;
    }

    @Override
    public boolean pushLocalBannedIpsToDatabase() {
        return true;
    }

    @Override
    public boolean pullDatabaseWhitelistToLocal() {
        return true;
    }

    @Override
    public boolean pullDatabaseOpsToLocal() {
        return true;
    }

    @Override
    public boolean pullDatabaseBannedPlayersToLocal() {
        return true;
    }

    @Override
    public boolean pullDatabaseBannedIpsToLocal() {
        return true;
    }

    @Override
    public boolean addWhitelistPlayer(UUID uuid, String name) {
        calls.add(new Call("addWhitelistPlayer", uuid, name));
        return true;
    }

    @Override
    public boolean addOppedPlayer(UUID uuid, String name) {
        calls.add(new Call("addOppedPlayer", uuid, name));
        return true;
    }

    @Override
    public boolean addBannedPlayer(UUID uuid, String name, @Nullable String reason) {
        calls.add(new Call("addBannedPlayer", uuid, name, reason));
        return true;
    }

    @Override
    public boolean addBannedIp(String ip, @Nullable String reason) {
        calls.add(new Call("addBannedIp", ip, reason));
        return true;
    }

    @Override
    public boolean removeWhitelistPlayer(UUID uuid, String name) {
        calls.add(new Call("removeWhitelistPlayer", uuid, name));
        return true;
    }

    @Override
    public boolean removeOppedPlayer(UUID uuid, String name) {
        calls.add(new Call("removeOppedPlayer", uuid, name));
        return true;
    }

    @Override
    public boolean removeBannedPlayer(UUID uuid, String name) {
        calls.add(new Call("removeBannedPlayer", uuid, name));
        return true;
    }

    @Override
    public boolean removeBannedIp(String ip) {
        calls.add(new Call("removeBannedIp", ip));
        return true;
    }
}
