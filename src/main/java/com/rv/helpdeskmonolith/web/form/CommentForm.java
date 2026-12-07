package com.rv.helpdeskmonolith.web.form;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Data submitted by the comment form (UC-4). */
public record CommentForm(
        @NotBlank(message = "Comment cannot be empty.") @Size(max = 2000) String text) {
}
