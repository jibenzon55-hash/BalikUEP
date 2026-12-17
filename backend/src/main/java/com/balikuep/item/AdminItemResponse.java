package com.balikuep.item;

/** A post in the administrator's list, with the person who posted it. */
public record AdminItemResponse(ItemResponse item, String ownerName, String ownerEmail) {

    static AdminItemResponse from(Item item, Long adminId) {
        return new AdminItemResponse(ItemResponse.forAdmin(item, adminId),
                item.getOwner().getFullName(), item.getOwner().getEmail());
    }
}
