package com.webappfoundation.site.books;

/** Language a catalogue book is printed in. */
public enum BookLanguage {
    ENGLISH, MARATHI, HINDI, BILINGUAL;

    public static BookLanguage parse(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String t = raw.trim();
        for (BookLanguage l : values()) {
            if (l.name().equalsIgnoreCase(t)) {
                return l;
            }
        }
        return null;
    }
}
