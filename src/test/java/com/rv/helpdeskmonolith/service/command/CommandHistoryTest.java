package com.rv.helpdeskmonolith.service.command;

import com.rv.helpdeskmonolith.TestData;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class CommandHistoryTest {

    private final CommandHistory history = new CommandHistory();

    @Test
    void newestCommandIsOnTop() {
        CommentCommand first = new AddCommentCommand(TestData.tier1("Dan"), "one", TestData.NOW);
        CommentCommand second = new AddCommentCommand(TestData.tier1("Dan"), "two", TestData.NOW);

        history.push(1L, first);
        history.push(1L, second);

        assertThat(history.peek(1L)).containsSame(second);
        history.pop(1L);
        assertThat(history.peek(1L)).containsSame(first);
    }

    @Test
    void unknownTicketHasNoHistory() {
        assertThat(history.peek(99L)).isEmpty();
        history.pop(99L); // no error
        history.clear();
        assertThat(history.peek(99L)).isEmpty();
    }
}
