package in.anobyt.dataservice.government;

import java.net.URI;
import java.util.List;

/** Links to other websites are only stored and handed out when they are HTTPS links to a known official domain. */
public final class OfficialUrls {

    private static final List<String> TRUSTED = List.of(
            "gov.in", "nic.in", "bank.in", "res.in", "ac.in", "edu.in", "ibps.in", "sbi.co.in");

    private OfficialUrls() {
    }

    /** The link, upgraded from http to https, or null if it is not trusted. */
    public static String clean(String url) {
        if (url == null || url.isBlank()) {
            return null;
        }
        String https = url.strip().replace(" ", "%20").replaceFirst("(?i)^http://", "https://");
        return isTrusted(https) ? https : null;
    }

    public static boolean isTrusted(String url) {
        try {
            URI uri = new URI(url);
            String host = uri.getHost();
            return "https".equalsIgnoreCase(uri.getScheme()) && host != null && uri.getUserInfo() == null
                    && TRUSTED.stream().anyMatch(d -> host.equalsIgnoreCase(d)
                    || host.toLowerCase().endsWith("." + d));
        } catch (Exception e) {
            return false;
        }
    }
}
