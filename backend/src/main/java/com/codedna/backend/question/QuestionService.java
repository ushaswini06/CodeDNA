package com.codedna.backend.question;

import com.codedna.backend.auth.Role;
import com.codedna.backend.auth.UserPrincipal;
import com.codedna.backend.common.DuplicateResourceException;
import com.codedna.backend.common.ResourceNotFoundException;
import com.codedna.backend.question.dto.AdminTestCaseResponse;
import com.codedna.backend.question.dto.CreateQuestionRequest;
import com.codedna.backend.question.dto.PageResponse;
import com.codedna.backend.question.dto.QuestionDetailResponse;
import com.codedna.backend.question.dto.QuestionSummaryResponse;
import com.codedna.backend.question.dto.SampleTestCaseResponse;
import com.codedna.backend.question.dto.TestCaseRequest;
import com.codedna.backend.question.dto.TopicResponse;
import com.codedna.backend.question.dto.TopicTagResponse;
import com.codedna.backend.question.dto.UpdateQuestionRequest;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Core service for listing, filtering, searching, retrieving, and administering
 * DSA questions. Uses batch fetching to avoid N+1 queries and strictly isolates
 * hidden test cases from candidate endpoints.
 */
@Service
public class QuestionService {

    static final int MAX_PAGE_SIZE = 50;
    static final int MAX_SEARCH_LENGTH = 100;
    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of("title", "difficulty", "createdAt");

    private final TopicRepository topicRepository;
    private final QuestionRepository questionRepository;
    private final TestCaseRepository testCaseRepository;
    private final BookmarkRepository bookmarkRepository;
    private final UserQuestionProgressRepository progressRepository;

    public QuestionService(
            TopicRepository topicRepository,
            QuestionRepository questionRepository,
            TestCaseRepository testCaseRepository,
            BookmarkRepository bookmarkRepository,
            UserQuestionProgressRepository progressRepository) {
        this.topicRepository = topicRepository;
        this.questionRepository = questionRepository;
        this.testCaseRepository = testCaseRepository;
        this.bookmarkRepository = bookmarkRepository;
        this.progressRepository = progressRepository;
    }

    @Transactional(readOnly = true)
    public List<TopicResponse> listTopics(UserPrincipal principal) {
        boolean isAdmin = isAdmin(principal);
        List<Topic> topics = topicRepository.findAllByOrderByDifficultyOrderAscNameAsc();

        Map<Long, Long> questionCounts = new HashMap<>();
        for (QuestionRepository.TopicCountProjection row :
                questionRepository.countVisibleQuestionsByTopic(principal.id(), isAdmin)) {
            questionCounts.put(row.getTopicId(), row.getTotalCount());
        }

        Map<Long, Long> solvedCounts = new HashMap<>();
        for (QuestionRepository.TopicCountProjection row :
                questionRepository.countSolvedQuestionsByTopic(principal.id(), isAdmin)) {
            solvedCounts.put(row.getTopicId(), row.getTotalCount());
        }

        return topics.stream()
                .map(t -> new TopicResponse(
                        t.getId(),
                        t.getName(),
                        t.getSlug(),
                        t.getDescription(),
                        t.getDifficultyOrder(),
                        questionCounts.getOrDefault(t.getId(), 0L),
                        solvedCounts.getOrDefault(t.getId(), 0L)))
                .toList();
    }

    @Transactional(readOnly = true)
    public PageResponse<QuestionSummaryResponse> listQuestions(
            UserPrincipal principal,
            Difficulty difficulty,
            String topicSlug,
            ProgressStatus status,
            QuestionSource source,
            Boolean bookmarked,
            String search,
            int page,
            int size,
            String sort) {

        Pageable pageable = buildSafePageable(page, size, sort);
        boolean isAdmin = isAdmin(principal);

        List<UUID> searchMatchingIds = null;
        if (search != null && !search.isBlank()) {
            String trimmed = search.trim();
            if (trimmed.length() > MAX_SEARCH_LENGTH) {
                throw new IllegalArgumentException(
                        "Search query must be at most " + MAX_SEARCH_LENGTH + " characters.");
            }
            searchMatchingIds = questionRepository.searchIds(trimmed);
        }

        Specification<Question> spec = QuestionSpecifications.buildFilter(
                principal.id(), isAdmin, difficulty, topicSlug, status, source,
                bookmarked, searchMatchingIds);

        Page<Question> pageResult = questionRepository.findAll(spec, pageable);
        List<QuestionSummaryResponse> summaries = buildSummariesWithoutNPlusOne(
                pageResult.getContent(), principal.id());

        return PageResponse.from(new PageImpl<>(summaries, pageable, pageResult.getTotalElements()));
    }

    @Transactional(readOnly = true)
    public QuestionDetailResponse getQuestionBySlug(UserPrincipal principal, String slug) {
        Question question = questionRepository.findBySlug(slug.trim().toLowerCase(Locale.ROOT))
                .orElseThrow(() -> new ResourceNotFoundException("Question not found."));

        // Enforce visibility: return 404 (not 403) so private drafts don't leak existence.
        if (!canViewQuestion(question, principal)) {
            throw new ResourceNotFoundException("Question not found.");
        }

        List<Question> hydrated = questionRepository.findAllWithTopicsByIdIn(List.of(question.getId()));
        Question full = hydrated.isEmpty() ? question : hydrated.get(0);

        // Candidate-safe repository call: hidden tests NEVER leave PostgreSQL.
        List<SampleTestCaseResponse> sampleTests = testCaseRepository
                .findByQuestionIdAndHiddenFalseOrderByOrderIndexAsc(full.getId())
                .stream()
                .map(SampleTestCaseResponse::from)
                .toList();

        UserQuestionKey key = new UserQuestionKey(principal.id(), full.getId());
        UserQuestionProgress progress = progressRepository.findById(key).orElse(null);
        boolean isBookmarked = bookmarkRepository.existsById(key);

        ProgressStatus progressStatus = progress == null
                ? ProgressStatus.UNSOLVED
                : progress.getStatus();

        return new QuestionDetailResponse(
                full.getId(),
                full.getTitle(),
                full.getSlug(),
                full.getDescription(),
                full.getDifficulty(),
                full.getTimeLimitMs(),
                full.getMemoryLimitKb(),
                full.getConstraintsText(),
                full.getExamples(),
                full.getStarterCodes(),
                full.getSource(),
                sortedTopicTags(full.getTopics()),
                sampleTests,
                progressStatus,
                progress == null ? 0 : progress.getAttemptsCount(),
                progress == null ? null : progress.getLastVerdict(),
                isBookmarked,
                progress == null ? null : progress.getLastAttemptedAt(),
                progress == null ? null : progress.getSolvedAt(),
                full.getCreatedAt(),
                full.getUpdatedAt());
    }

    @Transactional
    public QuestionDetailResponse createQuestion(UserPrincipal admin, CreateQuestionRequest request) {
        String slug = request.slug().trim().toLowerCase(Locale.ROOT);
        if (questionRepository.existsBySlug(slug)) {
            throw new DuplicateResourceException("A question with this slug already exists.");
        }

        Set<Topic> topics = resolveTopics(request.topicSlugs());

        Question q = new Question();
        q.setTitle(request.title().trim());
        q.setSlug(slug);
        q.setDescription(request.description().trim());
        q.setDifficulty(request.difficulty());
        q.setTimeLimitMs(request.timeLimitMs() == null ? 2000 : request.timeLimitMs());
        q.setMemoryLimitKb(request.memoryLimitKb() == null ? 262144 : request.memoryLimitKb());
        q.setConstraintsText(request.constraintsText());
        q.setExamples(request.examples());
        q.setStarterCodes(request.starterCodes());
        q.setSource(QuestionSource.CURATED);
        q.setPublished(request.published() == null || request.published());
        q.setCreatedByUserId(admin.id());
        q.setTopics(topics);

        Question saved = questionRepository.saveAndFlush(q);
        saveTestCases(saved.getId(), request.testCases());

        return getQuestionBySlug(admin, saved.getSlug());
    }

    @Transactional
    public QuestionDetailResponse updateQuestion(
            UserPrincipal admin, UUID questionId, UpdateQuestionRequest request) {
        Question q = questionRepository.findById(questionId)
                .orElseThrow(() -> new ResourceNotFoundException("Question not found."));

        if (request.slug() != null && !request.slug().isBlank()) {
            String newSlug = request.slug().trim().toLowerCase(Locale.ROOT);
            if (questionRepository.existsBySlugAndIdNot(newSlug, questionId)) {
                throw new DuplicateResourceException("A question with this slug already exists.");
            }
            q.setSlug(newSlug);
        }
        if (request.title() != null && !request.title().isBlank()) {
            q.setTitle(request.title().trim());
        }
        if (request.description() != null && !request.description().isBlank()) {
            q.setDescription(request.description().trim());
        }
        if (request.difficulty() != null) {
            q.setDifficulty(request.difficulty());
        }
        if (request.timeLimitMs() != null) {
            q.setTimeLimitMs(request.timeLimitMs());
        }
        if (request.memoryLimitKb() != null) {
            q.setMemoryLimitKb(request.memoryLimitKb());
        }
        if (request.constraintsText() != null) {
            q.setConstraintsText(request.constraintsText());
        }
        if (request.examples() != null) {
            q.setExamples(request.examples());
        }
        if (request.starterCodes() != null) {
            q.setStarterCodes(request.starterCodes());
        }
        if (request.published() != null) {
            q.setPublished(request.published());
        }
        if (request.topicSlugs() != null && !request.topicSlugs().isEmpty()) {
            q.setTopics(resolveTopics(request.topicSlugs()));
        }
        if (request.testCases() != null && !request.testCases().isEmpty()) {
            testCaseRepository.deleteByQuestionId(q.getId());
            testCaseRepository.flush();
            saveTestCases(q.getId(), request.testCases());
        }

        Question updated = questionRepository.saveAndFlush(q);
        return getQuestionBySlug(admin, updated.getSlug());
    }

    @Transactional
    public void deleteQuestion(UUID questionId) {
        if (!questionRepository.existsById(questionId)) {
            throw new ResourceNotFoundException("Question not found.");
        }
        questionRepository.deleteById(questionId);
    }

    @Transactional(readOnly = true)
    public List<AdminTestCaseResponse> getAllTestCasesForAdmin(UUID questionId) {
        if (!questionRepository.existsById(questionId)) {
            throw new ResourceNotFoundException("Question not found.");
        }
        return testCaseRepository.findByQuestionIdOrderByOrderIndexAsc(questionId)
                .stream()
                .map(AdminTestCaseResponse::from)
                .toList();
    }

    public boolean canViewQuestion(Question question, UserPrincipal principal) {
        if (isAdmin(principal)) {
            return true;
        }
        if (question.isPublished()) {
            return true;
        }
        return question.getCreatedByUserId() != null
                && question.getCreatedByUserId().equals(principal.id());
    }

    private List<QuestionSummaryResponse> buildSummariesWithoutNPlusOne(
            List<Question> pageQuestions, UUID userId) {
        if (pageQuestions.isEmpty()) {
            return List.of();
        }

        List<UUID> ids = pageQuestions.stream().map(Question::getId).toList();

        // 1. Batch-fetch topics in a single query.
        Map<UUID, List<TopicTagResponse>> topicsByQuestion = new HashMap<>();
        for (Question q : questionRepository.findAllWithTopicsByIdIn(ids)) {
            topicsByQuestion.put(q.getId(), sortedTopicTags(q.getTopics()));
        }

        // 2. Batch-fetch user progress rows in a single query.
        Map<UUID, UserQuestionProgress> progressByQuestion = progressRepository
                .findByIdUserIdAndIdQuestionIdIn(userId, ids)
                .stream()
                .collect(Collectors.toMap(p -> p.getId().getQuestionId(), p -> p));

        // 3. Batch-fetch user bookmark IDs in a single query.
        Set<UUID> bookmarkedIds = new HashSet<>(
                bookmarkRepository.findBookmarkedQuestionIds(userId, ids));

        return pageQuestions.stream()
                .map(q -> {
                    UserQuestionProgress p = progressByQuestion.get(q.getId());
                    // Missing progress record is always treated as UNSOLVED.
                    ProgressStatus status = p == null ? ProgressStatus.UNSOLVED : p.getStatus();
                    int attempts = p == null ? 0 : p.getAttemptsCount();
                    return new QuestionSummaryResponse(
                            q.getId(),
                            q.getTitle(),
                            q.getSlug(),
                            q.getDifficulty(),
                            q.getSource(),
                            q.isPublished(),
                            topicsByQuestion.getOrDefault(q.getId(), List.of()),
                            status,
                            attempts,
                            bookmarkedIds.contains(q.getId()),
                            q.getCreatedAt());
                })
                .toList();
    }

    private Pageable buildSafePageable(int page, int size, String sortParam) {
        if (page < 0) {
            throw new IllegalArgumentException("Page index must be non-negative.");
        }
        if (size < 1 || size > MAX_PAGE_SIZE) {
            throw new IllegalArgumentException(
                    "Page size must be between 1 and " + MAX_PAGE_SIZE + ".");
        }

        Sort sort = Sort.by(Sort.Direction.ASC, "createdAt");
        if (sortParam != null && !sortParam.isBlank()) {
            String[] parts = sortParam.split(",", 2);
            String field = parts[0].trim();
            if (!ALLOWED_SORT_FIELDS.contains(field)) {
                throw new IllegalArgumentException(
                        "Invalid sort field. Allowed fields: title, difficulty, createdAt.");
            }
            Sort.Direction direction = Sort.Direction.ASC;
            if (parts.length == 2 && !parts[1].isBlank()) {
                direction = Sort.Direction.fromOptionalString(parts[1].trim())
                        .orElseThrow(() -> new IllegalArgumentException(
                                "Invalid sort direction. Allowed values: asc, desc."));
            }
            sort = Sort.by(direction, field);
        }

        return PageRequest.of(page, size, sort);
    }

    private Set<Topic> resolveTopics(Set<String> rawSlugs) {
        Set<String> normalized = rawSlugs.stream()
                .map(s -> s.trim().toLowerCase(Locale.ROOT))
                .collect(Collectors.toCollection(LinkedHashSet::new));
        List<Topic> found = topicRepository.findBySlugIn(normalized);
        if (found.size() != normalized.size()) {
            throw new IllegalArgumentException("One or more topic slugs do not exist.");
        }
        return new LinkedHashSet<>(found);
    }

    private void saveTestCases(UUID questionId, List<TestCaseRequest> requests) {
        for (int i = 0; i < requests.size(); i++) {
            TestCaseRequest req = requests.get(i);
            TestCase tc = new TestCase();
            tc.setQuestionId(questionId);
            tc.setInputData(req.inputData());
            tc.setExpectedOutput(req.expectedOutput());
            // Fail-safe default: hidden unless explicitly set to false.
            tc.setHidden(req.hidden() == null || req.hidden());
            tc.setOrderIndex(req.orderIndex() == null ? i + 1 : req.orderIndex());
            testCaseRepository.save(tc);
        }
    }

    private List<TopicTagResponse> sortedTopicTags(Set<Topic> topics) {
        return topics.stream()
                .sorted(Comparator.comparingInt(Topic::getDifficultyOrder)
                        .thenComparing(Topic::getName))
                .map(TopicTagResponse::from)
                .toList();
    }

    private boolean isAdmin(UserPrincipal principal) {
        return principal != null && principal.role() == Role.ADMIN;
    }
}

