package com.infotainer.util;

import com.infotainer.config.ModConfig;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Fetches RSS/Atom feeds in the background. Callers only read the cached
 * items, so rendering never blocks on the network.
 */
public final class RSSFeedClient {
    private static final Logger LOGGER = LoggerFactory.getLogger("infotainer");
    private static final HttpClient HTTP_CLIENT = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();
    private static final AtomicBoolean FETCH_IN_FLIGHT = new AtomicBoolean(false);
    private static final Pattern ITEM_PATTERN =
            Pattern.compile("<(?:item|entry)(?:\\s[^>]*)?>(.*?)</(?:item|entry)>",
                    Pattern.DOTALL | Pattern.CASE_INSENSITIVE);

    private static volatile List<RSSItem> cachedItems = List.of();
    private static volatile long lastAttemptTime = 0;
    private static volatile String lastFeedUrl = "";

    private RSSFeedClient() {
    }

    public record RSSItem(String title, String description, String link, String pubDate) {
    }

    /**
     * Returns the cached feed items and triggers an asynchronous refresh
     * when they are stale or the feed URL changed.
     */
    public static List<RSSItem> getItems(String feedUrl) {
        String url = feedUrl == null ? "" : feedUrl.trim();
        if (url.isEmpty()) {
            cachedItems = List.of();
            lastFeedUrl = "";
            return cachedItems;
        }

        if (!url.equals(lastFeedUrl)) {
            lastFeedUrl = url;
            cachedItems = List.of();
            lastAttemptTime = 0;
        }

        long now = System.currentTimeMillis();
        long intervalMillis = Math.max(30, ModConfig.get().rssUpdateInterval) * 1000L;
        if (now - lastAttemptTime >= intervalMillis && FETCH_IN_FLIGHT.compareAndSet(false, true)) {
            lastAttemptTime = now;
            CompletableFuture
                    .supplyAsync(() -> fetchFeed(url))
                    .whenComplete((items, error) -> {
                        FETCH_IN_FLIGHT.set(false);
                        if (error != null) {
                            LOGGER.warn("Could not fetch RSS feed {}", url, error);
                        } else if (items != null && url.equals(lastFeedUrl)) {
                            cachedItems = List.copyOf(items);
                        }
                    });
        }

        return cachedItems;
    }

    private static List<RSSItem> fetchFeed(String feedUrl) {
        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(feedUrl))
                    .timeout(Duration.ofSeconds(15))
                    .header("User-Agent", "Infotainer Minecraft Mod")
                    .GET()
                    .build();
            HttpResponse<String> response =
                    HTTP_CLIENT.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (response.statusCode() != 200) {
                LOGGER.warn("RSS feed {} failed with HTTP {}", feedUrl, response.statusCode());
                return null;
            }
            return parseFeed(response.body());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return null;
        } catch (Exception e) {
            LOGGER.warn("Could not fetch RSS feed {}", feedUrl, e);
            return null;
        }
    }

    static List<RSSItem> parseFeed(String xmlContent) {
        List<RSSItem> items = new ArrayList<>();
        if (xmlContent == null) {
            return items;
        }

        Matcher itemMatcher = ITEM_PATTERN.matcher(xmlContent);
        while (itemMatcher.find()) {
            String itemContent = itemMatcher.group(1);
            String title = cleanText(extractTag(itemContent, "title"));
            if (title.isEmpty()) {
                continue;
            }
            String description = cleanText(extractTag(itemContent, "description"));
            if (description.isEmpty()) {
                description = cleanText(extractTag(itemContent, "summary"));
            }
            if (description.length() > 100) {
                description = description.substring(0, 100) + "...";
            }
            String link = cleanText(extractTag(itemContent, "link"));
            if (link.isEmpty()) {
                link = extractLinkHref(itemContent);
            }
            String pubDate = cleanText(extractTag(itemContent, "pubDate"));
            if (pubDate.isEmpty()) {
                pubDate = cleanText(extractTag(itemContent, "published"));
            }
            items.add(new RSSItem(title, description, link, pubDate));
        }
        return items;
    }

    private static String extractTag(String content, String tagName) {
        Pattern pattern = Pattern.compile(
                "<" + Pattern.quote(tagName) + "(?:\\s[^>]*)?>(.*?)</" + Pattern.quote(tagName) + ">",
                Pattern.DOTALL | Pattern.CASE_INSENSITIVE);
        Matcher matcher = pattern.matcher(content);
        return matcher.find() ? matcher.group(1).trim() : "";
    }

    private static String extractLinkHref(String content) {
        Matcher matcher = Pattern.compile("<link[^>]*href\\s*=\\s*[\"']([^\"']+)[\"']",
                Pattern.CASE_INSENSITIVE).matcher(content);
        return matcher.find() ? decodeEntities(matcher.group(1).trim()) : "";
    }

    private static String cleanText(String text) {
        String cleaned = text
                .replaceAll("(?s)<!\\[CDATA\\[(.*?)\\]\\]>", "$1")
                .replaceAll("<[^>]*>", " ");
        cleaned = decodeEntities(cleaned);
        return cleaned.replaceAll("\\s+", " ").trim();
    }

    private static String decodeEntities(String text) {
        return text
                .replace("&lt;", "<")
                .replace("&gt;", ">")
                .replace("&quot;", "\"")
                .replace("&apos;", "'")
                .replace("&#39;", "'")
                .replace("&nbsp;", " ")
                .replace("&amp;", "&");
    }
}
