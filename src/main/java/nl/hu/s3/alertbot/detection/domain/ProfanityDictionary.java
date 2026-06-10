package nl.hu.s3.alertbot.detection.domain;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

public class ProfanityDictionary {

    private static final Map<Character, String> LEETSPEAK = buildLeetspeakMap();
    private static final Map<String, Double> WORD_SEVERITY = buildWordSeverity();
    private static final int MIN_WORD_LENGTH = 3;

    private final Map<String, Double> severityMap;

    public ProfanityDictionary() {
        this.severityMap = WORD_SEVERITY;
    }

    public ProfanityDictionary(Map<String, Double> severityMap) {
        this.severityMap = severityMap;
    }

    public String normalize(String input) {
        if (input == null) return "";
        var lower = input.toLowerCase().strip();
        var sb = new StringBuilder();
        for (char c : lower.toCharArray()) {
            if (LEETSPEAK.containsKey(c)) {
                sb.append(LEETSPEAK.get(c));
            } else if (Character.isLetter(c) || Character.isWhitespace(c)) {
                sb.append(c);
            }
        }
        return sb.toString();
    }

    public List<String> findMatches(String normalized) {
        if (normalized == null || normalized.isBlank()) return List.of();

        return severityMap.keySet().stream()
            .filter(word -> word.length() >= MIN_WORD_LENGTH)
            .filter(word -> containsWord(normalized, word))
            .collect(Collectors.toList());
    }

    public double severityOf(String word) {
        return severityMap.getOrDefault(word, 0.0);
    }

    public Set<String> knownWords() {
        return severityMap.keySet();
    }

    private boolean containsWord(String text, String word) {
        int idx = text.indexOf(word);
        if (idx == -1) return false;
        if (idx > 0 && Character.isLetter(text.charAt(idx - 1))) return false;
        int end = idx + word.length();
        return end >= text.length() || !Character.isLetter(text.charAt(end));
    }

    private static Map<Character, String> buildLeetspeakMap() {
        var map = new HashMap<Character, String>();
        map.put('0', "o");
        map.put('1', "i");
        map.put('2', "z");
        map.put('3', "e");
        map.put('4', "a");
        map.put('5', "s");
        map.put('6', "g");
        map.put('7', "t");
        map.put('8', "b");
        map.put('9', "g");
        return Map.copyOf(map);
    }

    private static Map<String, Double> buildWordSeverity() {
        var map = new HashMap<String, Double>();

        map.put("fuck", 0.95);
        map.put("fucking", 0.92);
        map.put("fucker", 0.95);
        map.put("fucked", 0.90);
        map.put("motherfucker", 0.98);
        map.put("shit", 0.85);
        map.put("shitting", 0.80);
        map.put("shitter", 0.85);
        map.put("bitch", 0.88);
        map.put("bitching", 0.82);
        map.put("asshole", 0.85);
        map.put("bastard", 0.80);
        map.put("damn", 0.55);
        map.put("dammit", 0.60);
        map.put("crap", 0.45);
        map.put("hell", 0.50);
        map.put("kys", 0.95);
        map.put("nigger", 0.99);
        map.put("nigga", 0.95);
        map.put("retard", 0.90);
        map.put("retarded", 0.85);
        map.put("slut", 0.88);
        map.put("whore", 0.90);
        map.put("piss", 0.60);
        map.put("dick", 0.75);
        map.put("cock", 0.80);
        map.put("cunt", 0.95);
        map.put("twat", 0.80);
        map.put("fag", 0.92);
        map.put("faggot", 0.95);
        map.put("pedo", 0.98);
        map.put("rapist", 0.95);
        map.put("murder", 0.85);
        map.put("terrorist", 0.88);

        return Map.copyOf(map);
    }
}
