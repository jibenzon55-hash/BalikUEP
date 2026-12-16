package com.balikuep.photo;

/** Where a photo is stored. The database keeps only these two values. */
public record Photo(String url, String id) {
}
