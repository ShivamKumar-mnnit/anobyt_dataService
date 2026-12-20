package in.anobyt.dataservice.common;

import in.anobyt.dataservice.exception.ApiException;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** A choice question without a valid answer key would silently mark every student wrong. */
public final class ChoiceRules {

    private ChoiceRules() {
    }

    public static void check(List<String> optionKeys, List<String> correctOptions, boolean single, String question) {
        Set<String> keys = new HashSet<>(optionKeys);
        if (optionKeys.size() < 2 || keys.size() != optionKeys.size()) {
            throw ApiException.badRequest("INVALID_QUESTION", "Choice questions need at least two options with different keys: " + question);
        }
        if (correctOptions.isEmpty() || !keys.containsAll(correctOptions) || (single && correctOptions.size() != 1)) {
            throw ApiException.badRequest("INVALID_QUESTION", "correctOptions must name " + (single ? "exactly one" : "existing") + " option: " + question);
        }
    }
}
