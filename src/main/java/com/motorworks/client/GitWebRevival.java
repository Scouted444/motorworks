package com.motorworks.client;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Brings the Devices Mod's GitWeb browser back to life.
 *
 * GitWeb turns an address like "mine.craft/agenda" into a file on a web server ("craft/mine/agenda/index") and
 * renders it. Over the years the servers moved and shut down: the original community sites only survive in
 * MrCrayfish's GitHub archive, which the current site list doesn't point at, some Ultreon/Jab125 servers are gone,
 * and GitWeb shows a raw "404: Not Found" when a page is missing.
 *
 * Motorworks fixes that on the client. Every address is looked up on OmniNet first (Scouted444/OmniNet, a web ring
 * anyone can add sites to), then in the archive that still has the classic sites, then in every other archive, and
 * if nothing has the page, GitWeb shows a proper "site not found" page.
 *
 * The network can be changed in config/motorworks-gitweb.json, e.g. to point GitWeb at a server's own site repo.
 */
@Environment(EnvType.CLIENT)
public final class GitWebRevival {
    /** OmniNet: the web ring GitWeb reads first (homepage, directory, .omni sites, motorworks.app). */
    public static final String OMNINET = "https://raw.githubusercontent.com/Scouted444/OmniNet/main/";
    public static final String ULTREON = "https://raw.githubusercontent.com/Ultreon/gitweb-sites/main/";
    public static final String CRAYFISH = "https://raw.githubusercontent.com/MrCrayfish/GitWeb-Sites/master/";
    public static final String JAB125 = "https://raw.githubusercontent.com/Jab125/gitweb-sites/main/";

    /** Every place GitWeb pages have lived (older aliases first, normalised to the raw GitHub host). */
    private static final String[][] ALIASES = {
            {"https://github.com/Ultreon/gitweb-sites/raw/main/", ULTREON},
            {"https://github.com/Jab125/gitweb-sites/raw/main/", JAB125},
            {"https://github.com/MrCrayfish/GitWeb-Sites/raw/master/", CRAYFISH},
            {"https://ultreon.gitlab.io/gitweb/pages/", "https://ultreon.gitlab.io/gitweb/pages/"},
            {"https://jab125.com/gitweb/", "https://jab125.com/gitweb/"},
    };
    private static final List<String> ARCHIVES = List.of(ULTREON, CRAYFISH, JAB125);
    private static String network;

    /** The site network GitWeb reads first (OmniNet unless config/motorworks-gitweb.json says otherwise). */
    public static String network() {
        if (network == null) {
            network = GitWebConfig.load();
        }
        return network;
    }
    /** Endings whose sites only survive in MrCrayfish's archive. */
    private static final Set<String> CRAYFISH_EXTENSIONS = Set.of("craft", "web", "wiki", "app");

    private static final Pattern ADDRESS = Pattern.compile("(?<domain>[\\w\\-]+)\\.(?<extension>\\w+)(?<directory>(/[\\w\\-]+)*)/?");
    private static final Map<String, String> CACHE = new ConcurrentHashMap<>();
    private static HttpClient http;

    private GitWebRevival() {
    }

    /** Where a page path ("craft/mine/agenda") is kept, or null to leave GitWeb's choice alone. */
    static String home(String path) {
        String ext = path.contains("/") ? path.substring(0, path.indexOf('/')) : path;
        if (CRAYFISH_EXTENSIONS.contains(ext) || path.startsWith("official/thegreatwiki")) {
            return CRAYFISH;
        }
        if (ext.equals("test") || path.startsWith("official/endermail") || path.startsWith("official/test")) {
            return JAB125;
        }
        return null;
    }

    /** "mine.craft/agenda" -> "craft/mine/agenda", or null if it isn't a GitWeb address. */
    static String path(String website) {
        Matcher m = ADDRESS.matcher(website.trim());
        if (!m.matches()) {
            return null;
        }
        String dir = m.group("directory") == null ? "" : m.group("directory");
        return m.group("extension") + "/" + m.group("domain") + dir;
    }

    /** Hook for SiteRegistration.getURL: the base URL GitWeb should load an address from. */
    public static String route(String website, String chosen) {
        return path(website) != null ? network() : normalise(chosen);
    }

    private static String normalise(String base) {
        if (base == null) {
            return ULTREON;
        }
        for (String[] a : ALIASES) {
            if (base.startsWith(a[0])) {
                return a[1] + base.substring(a[0].length());
            }
        }
        return base;
    }

    /** Whether a URL GitWeb is about to load is a GitWeb page (as opposed to a link to an arbitrary file). */
    public static boolean handles(String url) {
        return relative(normalise(url)) != null && url.endsWith("/index");
    }

    private static String relative(String url) {
        for (String base : bases()) {
            if (url.startsWith(base)) {
                return url.substring(base.length());
            }
        }
        for (String[] a : ALIASES) {
            if (url.startsWith(a[1])) {
                return url.substring(a[1].length());
            }
        }
        return null;
    }

    /**
     * Loads a GitWeb page, trying the URL GitWeb picked first and then every other archive, and hands the page's
     * text to {@code done} (on a background thread, like GitWeb's own loader). Never fails: if no archive has the
     * page, {@code done} gets a "site not found" page.
     */
    public static void fetch(String url, Consumer<String> done) {
        String first = normalise(url);
        String rel = relative(first);
        List<String> tries = new ArrayList<>();
        tries.add(first);
        String page = rel.endsWith("/index") ? rel.substring(0, rel.length() - 6) : rel;
        String archive = home(page);
        List<String> order = new ArrayList<>();
        order.add(network());
        if (archive != null) {
            order.add(archive);
        }
        order.addAll(ARCHIVES);
        for (String base : order) {
            String u = base + rel;
            if (!tries.contains(u)) {
                tries.add(u);
            }
        }
        String cached = CACHE.get(rel);
        if (cached != null) {
            CompletableFuture.runAsync(() -> done.accept(cached));
            return;
        }
        CompletableFuture.runAsync(() -> {
            for (String u : tries) {
                String body = get(u);
                if (body != null) {
                    CACHE.put(rel, body);
                    done.accept(body);
                    return;
                }
            }
            done.accept(notFound(rel));
        });
    }

    private static List<String> bases() {
        List<String> all = new ArrayList<>();
        all.add(network());
        all.addAll(ARCHIVES);
        return all;
    }

    private static String get(String url) {
        try {
            if (http == null) {
                http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8)).followRedirects(HttpClient.Redirect.NORMAL).build();
            }
            HttpRequest req = HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(10))
                    .header("User-Agent", "Motorworks-GitWeb/1.0").GET().build();
            HttpResponse<String> res = http.send(req, HttpResponse.BodyHandlers.ofString());
            if (res.statusCode() == 200 && !res.body().isBlank() && !res.body().startsWith("404: Not Found")) {
                return res.body();
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    /** The page shown when no archive has a site. */
    static String notFound(String rel) {
        String address = rel;
        String[] parts = rel.replaceAll("/index$", "").split("/");
        if (parts.length >= 2) {
            StringBuilder sb = new StringBuilder(parts[1]).append('.').append(parts[0]);
            for (int i = 2; i < parts.length; i++) {
                sb.append('/').append(parts[i]);
            }
            address = sb.toString();
        }
        return "#header\ntext=&c&lSite not found\nscale=3\npadding=10\n\n"
                + "#paragraph\ntext=There's no GitWeb site at &e" + address + "&r. It may never have existed, or it was on one of the"
                + " old servers that have shut down. Check the address, or browse every site that still exists.\npadding=10\n\n"
                + "#navigation\nitem-link-1=welcome.official\nitem-label-1=Home\nitem-icon-1=HOME\n"
                + "item-link-2=welcome.official/websites\nitem-label-2=All Websites\nitem-icon-2=CONTACTS\n";
    }
}
