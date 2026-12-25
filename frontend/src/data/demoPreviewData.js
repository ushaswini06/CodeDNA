// ==========================================================
// SAMPLE / DEMO PREVIEW DATA ONLY
// Used strictly for UI layout preview in Phase 1.
// Does NOT represent real user performance or live AI output.
// ==========================================================

export const DEMO_BLIND_SPOTS = [
  {
    id: 'off-by-one-two-pointers',
    code: 'OFF_BY_ONE',
    name: 'Loop Boundary Off-by-One',
    category: 'Implementation',
    topic: 'Two Pointers',
    occurrences: 4,
    distinctQuestions: 3,
    status: 'CONFIRMED_PATTERN',
    confidence: 'HIGH',
    summary:
      'Loop condition uses <= instead of < on index bounds, causing out-of-bounds access or an extra skipped step.',
    evidence: [
      {
        question: 'Valid Palindrome II',
        detail: 'Used while (left <= right) before shrinking inner window.',
        verdict: 'WRONG_ANSWER',
      },
      {
        question: 'Container With Most Water',
        detail: 'Pointer moved past right boundary on length-2 input.',
        verdict: 'RUNTIME_ERROR',
      },
      {
        question: '3Sum',
        detail: 'Inner duplicate-skip loop missed left < right guard.',
        verdict: 'WRONG_ANSWER',
      },
    ],
    recommendation: {
      title: 'Boundary Check Counterexample + Two Pointers Drill',
      questionSlug: 'two-sum-ii-sorted',
      reason: 'Practice tracing 2-element and 3-element arrays before submitting.',
    },
  },
  {
    id: 'edge-case-empty',
    code: 'EDGE_CASE_EMPTY',
    name: 'Empty / Single-Element Edge Cases',
    category: 'Edge Case',
    topic: 'Arrays & Strings',
    occurrences: 2,
    distinctQuestions: 2,
    status: 'EMERGING',
    confidence: 'MEDIUM',
    summary:
      'Solution assumes input contains at least two elements without checking length 0 or 1 upfront.',
    evidence: [
      {
        question: 'Longest Common Prefix',
        detail: 'Accessed strs[0] before checking empty array input.',
        verdict: 'RUNTIME_ERROR',
      },
      {
        question: 'Best Time to Buy & Sell Stock',
        detail: 'Initialized max profit incorrectly for single-day input.',
        verdict: 'WRONG_ANSWER',
      },
    ],
    recommendation: {
      title: 'Edge-Case Checklist Practice',
      questionSlug: 'valid-anagram',
      reason: 'Appeared twice recently — worth a quick boundary refresher.',
    },
  },
  {
    id: 'missing-base-case',
    code: 'MISSING_BASE_CASE',
    name: 'Missing Recursive Base Case',
    category: 'Conceptual',
    topic: 'Recursion',
    occurrences: 1,
    distinctQuestions: 1,
    status: 'OBSERVED',
    confidence: 'LOW',
    summary:
      'Noticed once so far — could be a quick slip. CodeDNA is monitoring only and will not treat this as a weakness yet.',
    evidence: [
      {
        question: 'Climbing Stairs',
        detail: 'n = 0 fell through recursive branch on first attempt.',
        verdict: 'TIME_LIMIT_EXCEEDED',
      },
    ],
    recommendation: {
      title: 'No action required yet',
      questionSlug: 'climbing-stairs',
      reason: 'Needs repeated evidence across more attempts before recommending drills.',
    },
  },
]

export const DEMO_TIMELINE = [
  {
    id: 'step-1',
    stage: 'OBSERVED',
    confidence: 'LOW',
    label: 'Attempt 1 · Valid Palindrome II',
    note: 'First OFF_BY_ONE slip noticed — marked OBSERVED, not labeled as a weakness.',
    time: 'Day 1',
    tone: 'neutral',
  },
  {
    id: 'step-2',
    stage: 'EMERGING',
    confidence: 'MEDIUM',
    label: 'Attempt 2 · Container With Most Water',
    note: 'Same boundary bug appeared on a second question — promoted to EMERGING.',
    time: 'Day 3',
    tone: 'warning',
  },
  {
    id: 'step-3',
    stage: 'CONFIRMED_PATTERN',
    confidence: 'HIGH',
    label: 'Attempt 3 · 3Sum',
    note: '3rd occurrence across 3 distinct questions — confirmed pattern triggers targeted help.',
    time: 'Day 5',
    tone: 'purple',
  },
  {
    id: 'step-4',
    stage: 'IMPROVING',
    confidence: 'MEDIUM',
    label: 'Counterexample Challenge Solved',
    note: 'Predicted exact failing output on a 2-element input and fixed the loop guard.',
    time: 'Day 6',
    tone: 'blue',
  },
  {
    id: 'step-5',
    stage: 'MASTERED',
    confidence: 'HIGH',
    label: '3 Relevant Distinct Solves Passed',
    note: 'Unrelated Hash Map solves were excluded. Clean Two Pointers solves confirmed mastery.',
    time: 'Day 11',
    tone: 'success',
  },
]

export const DEMO_DNA_TOPICS = [
  {
    topic: 'Arrays & Hashing',
    score: 82,
    solved: 7,
    attempts: 9,
    confidence: 'HIGH',
    status: 'Strong',
    color: 'blue',
  },
  {
    topic: 'Two Pointers',
    score: 58,
    solved: 4,
    attempts: 11,
    confidence: 'HIGH',
    status: 'Developing',
    color: 'purple',
  },
  {
    topic: 'Strings',
    score: 74,
    solved: 5,
    attempts: 7,
    confidence: 'MEDIUM',
    status: 'Developing',
    color: 'blue',
  },
  {
    topic: 'Binary Search',
    score: 46,
    solved: 2,
    attempts: 6,
    confidence: 'MEDIUM',
    status: 'Needs Work',
    color: 'warning',
  },
  {
    topic: 'Recursion & DP',
    score: 28,
    solved: 1,
    attempts: 2,
    confidence: 'LOW',
    status: 'Not enough data',
    color: 'neutral',
  },
]

export const DEMO_METRICS = [
  {
    label: 'Sample Attempts Tracked',
    value: '35',
    helper: 'Across 19 distinct demo questions',
    trend: 'Demo preview',
    accent: 'blue',
  },
  {
    label: 'Confirmed Patterns',
    value: '1',
    helper: '1 emerging · 1 observed slip',
    trend: 'Evidence-gated',
    accent: 'purple',
  },
  {
    label: 'Counterexamples Solved',
    value: '3',
    helper: 'Edge-case debugging drills',
    trend: 'Illustration',
    accent: 'blue',
  },
  {
    label: 'DNA Confidence Gate',
    value: '4 / 5',
    helper: 'Topics with 3+ attempts logged',
    trend: '1 topic low data',
    accent: 'success',
  },
]

export const PLATFORM_COMPARISON = [
  {
    aspect: 'After a Wrong Answer',
    conventional: 'Shows "Wrong Answer" and leaves you guessing why.',
    codedna: 'Classifies the exact mistake pattern and offers progressive hints.',
  },
  {
    aspect: 'Weakness Detection',
    conventional: 'Counts total solved problems with no habit tracking.',
    codedna: 'Tracks repeated bugs across multiple distinct questions before confirming.',
  },
  {
    aspect: 'Debugging Practice',
    conventional: 'Hidden test cases fail silently without teaching edge cases.',
    codedna: 'Generates minimal counterexample inputs verified against execution.',
  },
  {
    aspect: 'Mastery Validation',
    conventional: 'Re-solving easy problems inflates green checkmarks.',
    codedna: 'Requires distinct, relevant clean solves with no recurring bug.',
  },
  {
    aspect: 'Interview Readiness',
    conventional: 'Solo silent coding with no communication practice.',
    codedna: 'Reverse AI Interviewer probes trade-offs, complexity, and edge cases.',
  },
]

