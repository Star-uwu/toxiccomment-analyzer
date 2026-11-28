package com.toxiccomment.repository;

import com.toxiccomment.entity.AnalysisResult;
import com.toxiccomment.entity.CommentSource;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AnalysisResultRepository extends JpaRepository<AnalysisResult, Long>, JpaSpecificationExecutor<AnalysisResult> {

    // ----- проекции -----
    interface TimePoint { Instant getAnalyzedAt(); Boolean getToxic(); }
    interface VideoStatsRow { Long getVideoId(); Long getTotal(); Long getToxic(); }
    interface SourceStatsRow { CommentSource getSource(); Long getTotal(); Long getToxic(); }
    interface CategoryCountRow { String getCode(); String getName(); Long getCnt(); }

    // ----- поиск / фильтрация -----
    @Override
    @EntityGraph(attributePaths = {"comment", "comment.video"})
    Page<AnalysisResult> findAll(Specification<AnalysisResult> spec, Pageable pageable);

    @Override
    @EntityGraph(attributePaths = {"comment", "comment.video"})
    List<AnalysisResult> findAll(Specification<AnalysisResult> spec, Sort sort);

    @EntityGraph(attributePaths = {"comment", "comment.video"})
    Optional<AnalysisResult> findByCommentId(Long commentId);

    // ----- статистика (диапазон [rangeFrom, rangeTo)) -----
    @Query("select count(r) from AnalysisResult r where r.analyzedAt >= :rangeFrom and r.analyzedAt < :rangeTo")
    long countBetween(@Param("rangeFrom") Instant rangeFrom, @Param("rangeTo") Instant rangeTo);

    @Query("select count(r) from AnalysisResult r where r.toxic = true and r.analyzedAt >= :rangeFrom and r.analyzedAt < :rangeTo")
    long countToxicBetween(@Param("rangeFrom") Instant rangeFrom, @Param("rangeTo") Instant rangeTo);

    @Query("select r.analyzedAt as analyzedAt, r.toxic as toxic from AnalysisResult r "
            + "where r.analyzedAt >= :rangeFrom and r.analyzedAt < :rangeTo order by r.analyzedAt")
    List<TimePoint> findTimePoints(@Param("rangeFrom") Instant rangeFrom, @Param("rangeTo") Instant rangeTo);

    @Query("select r from AnalysisResult r join fetch r.comment c left join fetch c.video "
            + "where r.toxic = true and r.analyzedAt >= :rangeFrom and r.analyzedAt < :rangeTo order by r.analyzedAt desc, r.id desc")
    List<AnalysisResult> findRecentToxic(@Param("rangeFrom") Instant rangeFrom, @Param("rangeTo") Instant rangeTo, Pageable pageable);

    @Query("select c.source as source, count(r) as total, sum(case when r.toxic = true then 1 else 0 end) as toxic "
            + "from AnalysisResult r join r.comment c where r.analyzedAt >= :rangeFrom and r.analyzedAt < :rangeTo group by c.source")
    List<SourceStatsRow> sourceStats(@Param("rangeFrom") Instant rangeFrom, @Param("rangeTo") Instant rangeTo);

    @Query("select cat.code as code, cat.name as name, count(s) as cnt from AnalysisCategoryScore s "
            + "join s.category cat join s.result r where r.analyzedAt >= :rangeFrom and r.analyzedAt < :rangeTo "
            + "group by cat.code, cat.name order by count(s) desc")
    List<CategoryCountRow> categoryCounts(@Param("rangeFrom") Instant rangeFrom, @Param("rangeTo") Instant rangeTo);

    @Query("select v.id as videoId, count(r) as total, sum(case when r.toxic = true then 1 else 0 end) as toxic "
            + "from AnalysisResult r join r.comment c join c.video v where v.id in :ids group by v.id")
    List<VideoStatsRow> videoStats(@Param("ids") Collection<Long> ids);
}
