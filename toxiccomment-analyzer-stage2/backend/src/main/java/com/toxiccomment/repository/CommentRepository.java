package com.toxiccomment.repository;

import com.toxiccomment.entity.Comment;
import com.toxiccomment.entity.CommentSource;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CommentRepository extends JpaRepository<Comment, Long> {
    List<Comment> findBySourceAndExternalIdIn(CommentSource source, Collection<String> externalIds);
}
