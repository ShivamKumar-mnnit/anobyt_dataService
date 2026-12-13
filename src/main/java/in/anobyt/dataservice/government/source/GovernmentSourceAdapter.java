package in.anobyt.dataservice.government.source;

import in.anobyt.dataservice.government.GovernmentJob;
import in.anobyt.dataservice.government.GovernmentResult;

import java.util.List;

/**
 * Reads one website. To add a source, add a bean that implements this interface. Check the robots rules and terms of
 * the website first, and leave it alone if it refuses automated access.
 */
public interface GovernmentSourceAdapter {

    /** Records need a title and a sourceKey that stays the same on every run. */
    record Records(List<GovernmentJob> jobs, List<GovernmentResult> results) {
    }

    String id();

    String name();

    String homepage();

    default boolean enabledByDefault() {
        return true;
    }

    /** @throws SourceException if the source cannot be read */
    Records fetch();
}
