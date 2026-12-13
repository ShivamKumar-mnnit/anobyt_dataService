package in.anobyt.dataservice.support;

import de.flapdoodle.embed.mongo.commands.ServerAddress;
import de.flapdoodle.embed.mongo.distribution.Version;
import de.flapdoodle.embed.mongo.transitions.Mongod;
import de.flapdoodle.embed.mongo.transitions.RunningMongodProcess;
import de.flapdoodle.reverse.TransitionWalker;

/** One embedded MongoDB for the whole test run, so tests can never touch the real database. */
public final class EmbeddedMongo {

    private static TransitionWalker.ReachedState<RunningMongodProcess> running;

    private EmbeddedMongo() {
    }

    public static synchronized String uri() {
        if (running == null) {
            running = Mongod.instance().start(Version.Main.V7_0);
            Runtime.getRuntime().addShutdownHook(new Thread(() -> running.close()));
        }
        ServerAddress address = running.current().getServerAddress();
        return "mongodb://" + address.getHost() + ":" + address.getPort();
    }
}
