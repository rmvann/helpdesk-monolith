package com.rv.helpdeskmonolith.web.form;

import com.rv.helpdeskmonolith.domain.Category;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Data submitted by the "New ticket" form (UC-2). */
public record NewTicketForm(
        @NotBlank(message = "Title is required.") @Size(max = 200) String title,
        @NotNull(message = "Category is required.") Category category,
        @NotBlank(message = "Description is required.") @Size(max = 2000) String description) {

    public static NewTicketForm empty() {
        return new NewTicketForm("", null, "");
    }
}
