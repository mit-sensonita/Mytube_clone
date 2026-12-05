package com.mytube.video;

public enum Visibility {
    /** Shown in feeds and search. */
    PUBLIC,
    /** Anyone with the link can watch, but hidden from feeds and search. */
    UNLISTED,
    /** Only the owner can watch. */
    PRIVATE
}
