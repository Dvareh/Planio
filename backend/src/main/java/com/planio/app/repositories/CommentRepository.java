package com.planio.app.repositories;

import com.planio.app.entity.Comment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface CommentRepository extends JpaRepository<Comment, Long> {
    List<Comment> findByTaskIdOrderByCreatedAtAsc(Long taskId);

    void deleteByTask_Id(Long taskId);

    void deleteByUser_Id(Long userId);
}
