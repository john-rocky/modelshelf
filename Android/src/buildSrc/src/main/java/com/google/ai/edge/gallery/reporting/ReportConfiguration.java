package com.google.ai.edge.gallery.reporting;

import java.util.Arrays;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Shared by the Android sender and the Gradle release check. */
public final class ReportConfiguration {
  private static final Pattern URL = Pattern.compile(
      "https://docs\\.google\\.com/forms/(?:u/[0-9]+/)?d/(?:e/)?[A-Za-z0-9_-]+/formResponse");
  private static final Pattern CONSTANT = Pattern.compile(
      "(?m)^\\s*const val (\\w+) = \"([^\"\\r\\n]*)\"\\s*$");
  private static final String[] FIELDS = {"REASON", "COMMENT", "ANSWER", "MODEL", "FILE", "VERSION", "PROMPT"};

  private ReportConfiguration() {}

  public static boolean configured(String url, Collection<String> ids) {
    return url != null && URL.matcher(url).matches() && ids.size() == FIELDS.length
        && new HashSet<>(ids).size() == ids.size()
        && ids.stream().allMatch(id -> id != null && id.matches("[0-9]+"));
  }

  public static void checkRelease(String source, boolean allowPlaceholder) {
    if (allowPlaceholder) return;
    Map<String, String> constants = new HashMap<>();
    Matcher matcher = CONSTANT.matcher(source);
    while (matcher.find()) constants.put(matcher.group(1), matcher.group(2));
    if (!configured(constants.get("URL"), Arrays.stream(FIELDS)
        .map(constants::get).collect(Collectors.toList()))) {
      throw new IllegalStateException("Configure the answer reporting form before building a release.");
    }
  }
}
