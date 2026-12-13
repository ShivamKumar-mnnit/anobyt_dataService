package in.anobyt.dataservice.common;

import java.util.List;

public final class Categories {

    private Categories() {
    }

    /** Values for an {@code in} query on categoryCodes: the category itself, or an empty list meaning "everyone". */
    public static List<Object> orEveryone(String categoryCode) {
        return List.of(categoryCode, List.of());
    }
}
