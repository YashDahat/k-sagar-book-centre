package com.webappfoundation.site.books;

/** Exam / reader shelves a book belongs to; each maps to a seeded shelf slug. */
public enum ExamTag {
    MPSC("mpsc"),
    UPSC("upsc"),
    BANKING_SSC("banking-ssc"),
    NET_SET("net-set"),
    MEDICAL("medical"),
    LITERATURE("literature"),
    RARE("rare");

    private final String shelfSlug;

    ExamTag(String shelfSlug) {
        this.shelfSlug = shelfSlug;
    }

    public String getShelfSlug() {
        return shelfSlug;
    }

    public static ExamTag fromShelfSlug(String slug) {
        if (slug == null) {
            return null;
        }
        for (ExamTag t : values()) {
            if (t.shelfSlug.equalsIgnoreCase(slug.trim())) {
                return t;
            }
        }
        return null;
    }

    /** Accepts the enum name (MPSC, BANKING_SSC) or the shelf slug (banking-ssc). */
    public static ExamTag parse(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String t = raw.trim();
        for (ExamTag e : values()) {
            if (e.name().equalsIgnoreCase(t) || e.shelfSlug.equalsIgnoreCase(t)
                    || e.name().replace('_', '-').equalsIgnoreCase(t)) {
                return e;
            }
        }
        return null;
    }
}
