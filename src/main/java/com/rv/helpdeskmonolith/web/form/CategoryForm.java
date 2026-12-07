package com.rv.helpdeskmonolith.web.form;

import com.rv.helpdeskmonolith.domain.Category;
import jakarta.validation.constraints.NotNull;

/** Data submitted when an agent changes a ticket's category (UC-6). */
public record CategoryForm(@NotNull(message = "Category is required.") Category category) {
}
