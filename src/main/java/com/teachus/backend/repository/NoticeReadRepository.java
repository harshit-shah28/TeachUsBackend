package com.teachus.backend.repository;

import com.teachus.backend.entity.NoticeRead;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface NoticeReadRepository extends JpaRepository<NoticeRead, Long> {
    List<NoticeRead> findByUserId(Long userId);

    Optional<NoticeRead> findByNoticeIdAndUserId(Long noticeId, Long userId);

    boolean existsByNoticeIdAndUserId(Long noticeId, Long userId);
}
