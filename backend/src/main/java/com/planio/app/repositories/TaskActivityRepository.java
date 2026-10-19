package com.planio.app.repositories;

import com.planio.app.entity.TaskActivity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface TaskActivityRepository extends JpaRepository<TaskActivity, Long> {
    List<TaskActivity> findByTask_IdOrderByCreatedAtDesc(Long taskId);

    void deleteByTask_Id(Long taskId);

    @Modifying(flushAutomatically = true)
    @Query("""
    UPDATE TaskActivity a
    SET a.user = NULL
    WHERE a.user.id = :userId
    """)
    int detachUser(@Param("userId") Long userId);
}
