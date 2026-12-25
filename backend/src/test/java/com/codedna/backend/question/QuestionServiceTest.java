package com.codedna.backend.question;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.codedna.backend.auth.Role;
import com.codedna.backend.auth.UserPrincipal;
import com.codedna.backend.common.DuplicateResourceException;
import com.codedna.backend.common.ResourceNotFoundException;
import com.codedna.backend.question.dto.CreateQuestionRequest;
import com.codedna.backend.question.dto.PageResponse;
import com.codedna.backend.question.dto.QuestionDetailResponse;
import com.codedna.backend.question.dto.QuestionSummaryResponse;
import com.codedna.backend.question.dto.TestCaseRequest;
import com.codedna.backend.question.dto.TopicResponse;
import com.codedna.backend.question.dto.UpdateQuestionRequest;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;

class QuestionServiceTest {

    private TopicRepository topicRepository;
    private QuestionRepository questionRepository;
    private TestCaseRepository testCaseRepository;
    private BookmarkRepository bookmarkRepository;
    private UserQuestionProgressRepository progressRepository;
    private QuestionService questionService;

    private UserPrincipal candidate;
    private UserPrincipal admin;

    @BeforeEach
    void setUp() {
        topicRepository = mock(TopicRepository.class);
        questionRepository = mock(QuestionRepository.class);
        testCaseRepository = mock(TestCaseRepository.class);
        bookmarkRepository = mock(BookmarkRepository.class);
        progressRepository = mock(UserQuestionProgressRepository.class);
        questionService = new QuestionService(
                topicRepository, questionRepository, testCaseRepository,
                bookmarkRepository, progressRepository);

        candidate = new UserPrincipal(UUID.randomUUID(), "student1", Role.USER);
        admin = new UserPrincipal(UUID.randomUUID(), "admin1", Role.ADMIN);
    }

    private Topic topic(long id, String name, String slug, int order) {
        Topic t = new Topic();
        t.setId(id);
        t.setName(name);
        t.setSlug(slug);
        t.setDescription(name + " desc");
        t.setDifficultyOrder(order);
        return t;
    }

    private Question sampleQuestion(UUID id, String slug, boolean published, Topic topic) {
        Question q = new Question();
        q.setId(id);
        q.setTitle("Two Sum");
        q.setSlug(slug);
        q.setDescription("Find two indices.");
        q.setDifficulty(Difficulty.EASY);
        q.setSource(QuestionSource.CURATED);
        q.setPublished(published);
        q.setTopics(Set.of(topic));
        q.setExamples(List.of(Map.of("input", "1 2", "output", "3")));
        q.setStarterCodes(Map.of("java", "class Main {}"));
        q.setCreatedAt(Instant.now());
        q.setUpdatedAt(Instant.now());
        return q;
    }

    @Test
    void listTopicsAggregatesVisibleAndSolvedCounts() {
        Topic arrays = topic(1L, "Arrays", "arrays-hashing", 1);
        when(topicRepository.findAllByOrderByDifficultyOrderAscNameAsc()).thenReturn(List.of(arrays));
        when(questionRepository.countVisibleQuestionsByTopic(candidate.id(), false))
                .thenReturn(List.of(projection(1L, 4L)));
        when(questionRepository.countSolvedQuestionsByTopic(candidate.id(), false))
                .thenReturn(List.of(projection(1L, 2L)));

        List<TopicResponse> result = questionService.listTopics(candidate);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).questionCount()).isEqualTo(4L);
        assertThat(result.get(0).solvedCount()).isEqualTo(2L);
    }

    @SuppressWarnings("unchecked")
    @Test
    void listQuestionsUsesBatchQueriesAndTreatsMissingProgressAsUnsolved() {
        Topic t = topic(1L, "Arrays", "arrays-hashing", 1);
        UUID qId = UUID.randomUUID();
        Question q = sampleQuestion(qId, "two-sum", true, t);

        when(questionRepository.searchIds("two")).thenReturn(List.of(qId));
        when(questionRepository.findAll(any(Specification.class), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(q)));
        when(questionRepository.findAllWithTopicsByIdIn(List.of(qId))).thenReturn(List.of(q));
        when(progressRepository.findByIdUserIdAndIdQuestionIdIn(eq(candidate.id()), anyCollection()))
                .thenReturn(List.of());
        when(bookmarkRepository.findBookmarkedQuestionIds(eq(candidate.id()), anyCollection()))
                .thenReturn(List.of(qId));

        PageResponse<QuestionSummaryResponse> page = questionService.listQuestions(
                candidate, Difficulty.EASY, "arrays-hashing", null, null, null,
                "two", 0, 20, "title,asc");

        assertThat(page.content()).hasSize(1);
        assertThat(page.content().get(0).status()).isEqualTo(ProgressStatus.UNSOLVED);
        assertThat(page.content().get(0).attemptsCount()).isZero();
        assertThat(page.content().get(0).bookmarked()).isTrue();
    }

    @Test
    void listQuestionsRejectsInvalidPaginationAndSortFields() {
        assertThatThrownBy(() -> questionService.listQuestions(
                candidate, null, null, null, null, null, null, -1, 20, null))
                .isInstanceOf(IllegalArgumentException.class);

        assertThatThrownBy(() -> questionService.listQuestions(
                candidate, null, null, null, null, null, null, 0, 51, null))
                .isInstanceOf(IllegalArgumentException.class);

        assertThatThrownBy(() -> questionService.listQuestions(
                candidate, null, null, null, null, null, null, 0, 20, "secretField,asc"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void getQuestionBySlugReturnsOnlySampleTestCasesAndHidesUnpublishedFromNonOwner() {
        Topic t = topic(1L, "Arrays", "arrays-hashing", 1);
        UUID qId = UUID.randomUUID();
        Question q = sampleQuestion(qId, "two-sum", true, t);

        TestCase sample = new TestCase();
        sample.setId(UUID.randomUUID());
        sample.setQuestionId(qId);
        sample.setInputData("4 9\n2 7 11 15");
        sample.setExpectedOutput("0 1");
        sample.setHidden(false);
        sample.setOrderIndex(1);

        when(questionRepository.findBySlug("two-sum")).thenReturn(Optional.of(q));
        when(questionRepository.findAllWithTopicsByIdIn(List.of(qId))).thenReturn(List.of(q));
        when(testCaseRepository.findByQuestionIdAndHiddenFalseOrderByOrderIndexAsc(qId))
                .thenReturn(List.of(sample));
        when(progressRepository.findById(any())).thenReturn(Optional.empty());
        when(bookmarkRepository.existsById(any())).thenReturn(false);

        QuestionDetailResponse detail = questionService.getQuestionBySlug(candidate, "two-sum");

        assertThat(detail.sampleTestCases()).hasSize(1);
        assertThat(detail.sampleTestCases().get(0).expectedOutput()).isEqualTo("0 1");
        assertThat(detail.status()).isEqualTo(ProgressStatus.UNSOLVED);
        verify(testCaseRepository, never()).findByQuestionIdOrderByOrderIndexAsc(qId);

        Question privateDraft = sampleQuestion(UUID.randomUUID(), "secret-draft", false, t);
        privateDraft.setCreatedByUserId(admin.id());
        when(questionRepository.findBySlug("secret-draft")).thenReturn(Optional.of(privateDraft));

        assertThatThrownBy(() -> questionService.getQuestionBySlug(candidate, "secret-draft"))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void adminCreateUpdateAndDeleteQuestionWorkAndPreventDuplicateSlug() {
        Topic t = topic(1L, "Arrays", "arrays-hashing", 1);
        CreateQuestionRequest createReq = new CreateQuestionRequest(
                "New Problem", "new-problem", "Statement", Difficulty.MEDIUM,
                2000, 262144, "1 <= n <= 100", List.of(), Map.of("java", "class Main {}"),
                true, Set.of("arrays-hashing"),
                List.of(new TestCaseRequest("1", "1", false, 1),
                        new TestCaseRequest("2", "2", null, 2)));

        when(questionRepository.existsBySlug("new-problem")).thenReturn(true);
        assertThatThrownBy(() -> questionService.createQuestion(admin, createReq))
                .isInstanceOf(DuplicateResourceException.class);

        UUID qId = UUID.randomUUID();
        Question saved = sampleQuestion(qId, "new-problem", true, t);
        when(questionRepository.existsBySlug("new-problem")).thenReturn(false);
        when(topicRepository.findBySlugIn(Set.of("arrays-hashing"))).thenReturn(List.of(t));
        when(questionRepository.saveAndFlush(any(Question.class))).thenReturn(saved);
        when(questionRepository.findBySlug("new-problem")).thenReturn(Optional.of(saved));
        when(questionRepository.findAllWithTopicsByIdIn(List.of(qId))).thenReturn(List.of(saved));
        when(testCaseRepository.findByQuestionIdAndHiddenFalseOrderByOrderIndexAsc(qId)).thenReturn(List.of());
        when(progressRepository.findById(any())).thenReturn(Optional.empty());
        when(bookmarkRepository.existsById(any())).thenReturn(false);

        QuestionDetailResponse created = questionService.createQuestion(admin, createReq);
        assertThat(created.slug()).isEqualTo("new-problem");

        ArgumentCaptor<TestCase> tcCaptor = ArgumentCaptor.forClass(TestCase.class);
        verify(testCaseRepository, org.mockito.Mockito.times(2)).save(tcCaptor.capture());
        // Fail-safe default: null hidden flag defaults to hidden=true!
        assertThat(tcCaptor.getAllValues().get(0).isHidden()).isFalse();
        assertThat(tcCaptor.getAllValues().get(1).isHidden()).isTrue();

        when(questionRepository.findById(qId)).thenReturn(Optional.of(saved));
        when(questionRepository.existsBySlugAndIdNot("new-problem-v2", qId)).thenReturn(false);
        when(questionRepository.findBySlug("new-problem-v2")).thenReturn(Optional.of(saved));
        QuestionDetailResponse updated = questionService.updateQuestion(
                admin, qId, new UpdateQuestionRequest(
                        "Updated", "new-problem-v2", null, Difficulty.HARD,
                        null, null, null, null, null, true, null, null));
        assertThat(updated.slug()).isEqualTo("new-problem-v2");

        when(questionRepository.existsById(qId)).thenReturn(true);
        questionService.deleteQuestion(qId);
        verify(questionRepository).deleteById(qId);
    }

    private QuestionRepository.TopicCountProjection projection(Long topicId, long count) {
        return new QuestionRepository.TopicCountProjection() {
            @Override
            public Long getTopicId() {
                return topicId;
            }

            @Override
            public long getTotalCount() {
                return count;
            }
        };
    }
}

