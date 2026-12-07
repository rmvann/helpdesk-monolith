package com.rv.helpdeskmonolith.service.notification;

import com.rv.helpdeskmonolith.domain.Comment;

// PATTERN: Observer — notifications react to new comments without the comment code knowing about them.
// Any Spring bean implementing this interface is told about every new comment.
public interface CommentObserver {

    void onCommentAdded(Comment comment);
}
