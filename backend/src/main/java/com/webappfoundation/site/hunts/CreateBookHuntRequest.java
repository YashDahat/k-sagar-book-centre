package com.webappfoundation.site.hunts;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Customer "find a book" form. Enum fields are strings so bad values get a clear 400 message. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateBookHuntRequest {
    private String kind;                 // SINGLE | LIST
    private String title;                // SINGLE: required, 2–200
    private String author;
    private String publisher;
    private String edition;
    private String language;             // ENGLISH | MARATHI | HINDI | ANY (default ANY)
    private Integer quantity;            // SINGLE: 1–20 (default 1)
    private String listText;             // LIST: required, 1–4000, one title per line
    private String examOrCourse;
    private Integer copies;              // LIST: 1–200 (default 1)
    private String fulfilmentPreference; // PICKUP | DELIVERY
    private String pincode;              // 6 digits, required for DELIVERY
    private String phone;                // 10-digit Indian mobile
    private String note;                 // ≤ 500
    private String listPhotoUrl;         // optional /api/v1/media/... url (upload via POST /api/v1/support/attachments)
}
