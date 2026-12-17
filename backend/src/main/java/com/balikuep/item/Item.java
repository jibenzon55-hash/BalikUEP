package com.balikuep.item;

import com.balikuep.category.Category;
import com.balikuep.photo.Photo;
import com.balikuep.user.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.time.LocalDate;

/** A lost or found post. */
@Entity
@Table(name = "items")
public class Item {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "owner_id", updatable = false)
    private User owner;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "category_id")
    private Category category;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, updatable = false)
    private ItemType type;

    @Column(nullable = false)
    private String title;

    @Column(nullable = false)
    private String description;

    @Column(nullable = false)
    private String location;

    @Column(nullable = false)
    private LocalDate itemDate;

    private String photoUrl;

    private String photoId;

    private String verificationQuestion;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false)
    private ItemStatus status = ItemStatus.OPEN;

    @Column(nullable = false)
    private boolean hidden;

    @Column(nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    protected Item() {
        // Needed by JPA
    }

    public Item(User owner, ItemRequest details, Category category, Photo photo) {
        this.owner = owner;
        this.type = details.type();
        edit(details, category);
        setPhoto(photo);
    }

    /** Changes everything except the type, the photo, and the status. */
    public void edit(ItemRequest details, Category category) {
        this.category = category;
        this.title = details.title();
        this.description = details.description();
        this.location = details.location();
        this.itemDate = details.date();
        // Only found posts have a question
        this.verificationQuestion = type == ItemType.FOUND ? details.verificationQuestion() : null;
    }

    /** True if the edit changes something that AI matching looks at. */
    public boolean matchesDifferently(ItemRequest details, Category category) {
        return !this.category.getId().equals(category.getId())
                || !title.equals(details.title())
                || !description.equals(details.description())
                || !location.equals(details.location())
                || !itemDate.equals(details.date());
    }

    /** Null removes the photo. */
    public void setPhoto(Photo photo) {
        this.photoUrl = photo == null ? null : photo.url();
        this.photoId = photo == null ? null : photo.id();
    }

    public void setStatus(ItemStatus status) {
        this.status = status;
    }

    /** A hidden post is visible only to its owner and administrators (FR-6.2). */
    public void setHidden(boolean hidden) {
        this.hidden = hidden;
    }

    public boolean isOwnedBy(Long userId) {
        return owner.getId().equals(userId);
    }

    public User getOwner() {
        return owner;
    }

    public Long getId() {
        return id;
    }

    public Category getCategory() {
        return category;
    }

    public ItemType getType() {
        return type;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public String getLocation() {
        return location;
    }

    public LocalDate getItemDate() {
        return itemDate;
    }

    public String getPhotoUrl() {
        return photoUrl;
    }

    public String getPhotoId() {
        return photoId;
    }

    public String getVerificationQuestion() {
        return verificationQuestion;
    }

    public ItemStatus getStatus() {
        return status;
    }

    public boolean isHidden() {
        return hidden;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
