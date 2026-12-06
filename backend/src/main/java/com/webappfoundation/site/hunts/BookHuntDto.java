package com.webappfoundation.site.hunts;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.List;

/** A hunt with its live order stage. Admin-only fields (userId, customerName, staffNote, importedStatus) are null for customers. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BookHuntDto {
    private Long id;
    private String huntNumber;
    private HuntKind kind;
    private String title;
    private String author;
    private String publisher;
    private String edition;
    private HuntLanguage language;
    private Integer quantity;
    private String listText;
    private String listPreview;
    private String examOrCourse;
    private Integer copies;
    private HuntFulfilment fulfilmentPreference;
    private String pincode;
    private String phone;
    private String note;
    private String listPhotoUrl;
    private List<FoundItem> foundItems;
    private Long orderId;
    private String orderNumber;
    private String stageCode;
    private String stageLabel;
    private boolean cancellable;
    private boolean terminal;
    private String cancelReason;
    private Instant createdAt;
    private Instant updatedAt;
    // admin-only
    private Integer userId;
    private String customerName;
    private String staffNote;
    private String importedStatus;
}
