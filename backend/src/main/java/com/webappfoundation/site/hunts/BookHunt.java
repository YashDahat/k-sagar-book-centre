package com.webappfoundation.site.hunts;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

/**
 * A "find it for me" request. Each hunt is its own ₹0 sellable (itemType BOOK_HUNT) and runs through the
 * order spine on the {@code book-hunt} workflow; {@code orderId} links it to that order. The stage lives on
 * the order. Imported historic requests have no order ({@code importedStatus} carries their old status).
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "site_book_hunt")
public class BookHunt {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "hunt_number", unique = true, length = 20)
    private String huntNumber;

    @Column(name = "user_id")
    private Integer userId;

    @Column(name = "order_id")
    private Long orderId;

    @Enumerated(EnumType.STRING)
    @Column(name = "hunt_kind", nullable = false, length = 10)
    private HuntKind kind;

    @Column(length = 200)
    private String title;

    @Column(length = 200)
    private String author;

    @Column(length = 200)
    private String publisher;

    @Column(length = 100)
    private String edition;

    @Enumerated(EnumType.STRING)
    @Column(name = "hunt_language", length = 10)
    private HuntLanguage language;

    private Integer quantity;

    @Column(name = "list_text", columnDefinition = "text")
    private String listText;

    @Column(name = "exam_or_course", length = 200)
    private String examOrCourse;

    private Integer copies;

    @Enumerated(EnumType.STRING)
    @Column(name = "fulfilment_preference", length = 10)
    private HuntFulfilment fulfilmentPreference;

    @Column(length = 6)
    private String pincode;

    @Column(length = 15)
    private String phone;

    @Column(length = 500)
    private String note;

    @Column(name = "list_photo_url", length = 500)
    private String listPhotoUrl;

    @Column(name = "staff_note", columnDefinition = "text")
    private String staffNote;

    @Column(name = "found_items_json", columnDefinition = "text")
    private String foundItemsJson;

    @Column(name = "imported_status", length = 40)
    private String importedStatus;

    @Column(nullable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private Instant updatedAt;
}
