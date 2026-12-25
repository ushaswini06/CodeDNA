-- ==========================================================
-- V3__seed_topics_and_questions.sql
-- Seeds 6 canonical DSA topics and 12 curated questions
-- (2 per topic) with sample (is_hidden=false) and hidden
-- (is_hidden=true) test cases.
-- Idempotent via fixed UUIDs and ON CONFLICT DO NOTHING.
-- ==========================================================

-- 1. Seed 6 canonical topics
INSERT INTO topics (name, slug, description, difficulty_order) VALUES
    ('Arrays & Hashing', 'arrays-hashing', 'Index manipulation, frequency maps, prefix sums, and lookup optimization.', 1),
    ('Two Pointers',     'two-pointers',   'Synchronized index traversal for sorted arrays, partitions, and palindromes.', 2),
    ('Strings',          'strings',        'Character scanning, normalization, anagrams, and parsing fundamentals.', 3),
    ('Sliding Window',   'sliding-window', 'Dynamic and fixed-size contiguous subarray/substring tracking.', 4),
    ('Binary Search',    'binary-search',  'Logarithmic search across sorted ranges and monotonic answer spaces.', 5),
    ('Recursion & DP',   'recursion-dp',   'Base cases, recurrence relations, memoization, and dynamic programming.', 6)
ON CONFLICT (slug) DO NOTHING;

-- 2. Seed 12 curated DSA questions
INSERT INTO questions (
    id, title, slug, description, difficulty, time_limit_ms, memory_limit_kb,
    constraints_text, examples_json, starter_codes_json, source, is_published
) VALUES
-- Q1: Two Sum (Arrays & Hashing, EASY)
(
    '10000000-0000-0000-0000-000000000001',
    'Two Sum',
    'two-sum',
    'Given an array of integers `nums` and an integer `target`, print the 0-based indices of the two distinct elements that add up to `target` separated by a single space (smaller index first). Input format: line 1 is `n target`, line 2 contains `n` space-separated integers.',
    'EASY', 2000, 262144,
    '2 <= n <= 10^5; -10^9 <= nums[i], target <= 10^9; exactly one valid pair exists.',
    '[{"input":"4 9\n2 7 11 15","output":"0 1","explanation":"nums[0] + nums[1] = 2 + 7 = 9."},{"input":"3 6\n3 2 4","output":"1 2","explanation":"nums[1] + nums[2] = 2 + 4 = 6."}]'::jsonb,
    '{"java":"import java.util.*;\n\npublic class Main {\n    public static void main(String[] args) {\n        Scanner sc = new Scanner(System.in);\n        int n = sc.nextInt();\n        int target = sc.nextInt();\n        int[] nums = new int[n];\n        for (int i = 0; i < n; i++) nums[i] = sc.nextInt();\n        // TODO: print the two indices separated by a space\n    }\n}","python":"import sys\n\ndef solve():\n    data = list(map(int, sys.stdin.read().split()))\n    n, target = data[0], data[1]\n    nums = data[2:2 + n]\n    # TODO: print the two indices separated by a space\n\nif __name__ == \"__main__\":\n    solve()","javascript":"const fs = require(\"fs\");\nconst data = fs.readFileSync(0, \"utf8\").trim().split(/\\s+/).map(Number);\nconst [n, target] = data;\nconst nums = data.slice(2, 2 + n);\n// TODO: print the two indices separated by a space"}'::jsonb,
    'CURATED', true
),
-- Q2: Product of Array Except Self (Arrays & Hashing, MEDIUM)
(
    '10000000-0000-0000-0000-000000000002',
    'Product of Array Except Self',
    'product-of-array-except-self',
    'Given an integer array `nums` of length `n`, print an array `answer` such that `answer[i]` equals the product of all elements except `nums[i]` without using division. Input format: line 1 is `n`, line 2 contains `n` space-separated integers.',
    'MEDIUM', 2000, 262144,
    '2 <= n <= 10^5; -30 <= nums[i] <= 30; answers fit in a 32-bit signed integer.',
    '[{"input":"4\n1 2 3 4","output":"24 12 8 6","explanation":"Exclude each index and multiply the remaining elements."},{"input":"5\n-1 1 0 -3 3","output":"0 0 9 0 0","explanation":"Zero affects every position except its own."}]'::jsonb,
    '{"java":"import java.util.*;\n\npublic class Main {\n    public static void main(String[] args) {\n        Scanner sc = new Scanner(System.in);\n        int n = sc.nextInt();\n        int[] nums = new int[n];\n        for (int i = 0; i < n; i++) nums[i] = sc.nextInt();\n        // TODO: print prefix/suffix products separated by spaces\n    }\n}","python":"import sys\n\ndef solve():\n    data = list(map(int, sys.stdin.read().split()))\n    n = data[0]\n    nums = data[1:1 + n]\n    # TODO: print prefix/suffix products separated by spaces\n\nif __name__ == \"__main__\":\n    solve()","javascript":"const fs = require(\"fs\");\nconst data = fs.readFileSync(0, \"utf8\").trim().split(/\\s+/).map(Number);\nconst n = data[0];\nconst nums = data.slice(1, 1 + n);\n// TODO: print prefix/suffix products separated by spaces"}'::jsonb,
    'CURATED', true
),
-- Q3: Valid Palindrome (Two Pointers, EASY)
(
    '10000000-0000-0000-0000-000000000003',
    'Valid Palindrome',
    'valid-palindrome',
    'Given a string `s`, print `true` if it is a palindrome after converting uppercase letters to lowercase and removing all non-alphanumeric characters; otherwise print `false`. Input format: a single line string `s`.',
    'EASY', 2000, 262144,
    '0 <= s.length <= 2 * 10^5; printable ASCII characters.',
    '[{"input":"A man, a plan, a canal: Panama","output":"true","explanation":"Normalized string amanaplanacanalpanama reads the same forwards and backwards."},{"input":"race a car","output":"false","explanation":"Normalized string raceacar is not a palindrome."}]'::jsonb,
    '{"java":"import java.util.*;\n\npublic class Main {\n    public static void main(String[] args) {\n        Scanner sc = new Scanner(System.in);\n        String s = sc.hasNextLine() ? sc.nextLine() : \"\";\n        // TODO: use two pointers and print true or false\n    }\n}","python":"import sys\n\ndef solve():\n    s = sys.stdin.read().rstrip(\"\\r\\n\")\n    # TODO: use two pointers and print true or false\n\nif __name__ == \"__main__\":\n    solve()","javascript":"const fs = require(\"fs\");\nconst s = fs.readFileSync(0, \"utf8\").replace(/\\r?\\n$/, \"\");\n// TODO: use two pointers and print true or false"}'::jsonb,
    'CURATED', true
),
-- Q4: Two Sum II - Input Array Is Sorted (Two Pointers, MEDIUM)
(
    '10000000-0000-0000-0000-000000000004',
    'Two Sum II - Input Array Is Sorted',
    'two-sum-ii-sorted',
    'Given a 1-indexed array of integers `numbers` sorted in non-decreasing order and a `target`, find two numbers that add up to `target` using O(1) extra space and print their 1-based indices separated by a space. Input format: line 1 is `n target`, line 2 contains `n` sorted integers.',
    'MEDIUM', 2000, 262144,
    '2 <= n <= 3 * 10^4; -1000 <= numbers[i], target <= 1000; exactly one solution exists.',
    '[{"input":"4 9\n2 7 11 15","output":"1 2","explanation":"2 + 7 = 9 at 1-based indices 1 and 2."},{"input":"3 6\n2 3 4","output":"1 3","explanation":"2 + 4 = 6 at 1-based indices 1 and 3."}]'::jsonb,
    '{"java":"import java.util.*;\n\npublic class Main {\n    public static void main(String[] args) {\n        Scanner sc = new Scanner(System.in);\n        int n = sc.nextInt();\n        int target = sc.nextInt();\n        int[] numbers = new int[n];\n        for (int i = 0; i < n; i++) numbers[i] = sc.nextInt();\n        // TODO: use left/right pointers and print 1-based indices\n    }\n}","python":"import sys\n\ndef solve():\n    data = list(map(int, sys.stdin.read().split()))\n    n, target = data[0], data[1]\n    numbers = data[2:2 + n]\n    # TODO: use left/right pointers and print 1-based indices\n\nif __name__ == \"__main__\":\n    solve()","javascript":"const fs = require(\"fs\");\nconst data = fs.readFileSync(0, \"utf8\").trim().split(/\\s+/).map(Number);\nconst [n, target] = data;\nconst numbers = data.slice(2, 2 + n);\n// TODO: use left/right pointers and print 1-based indices"}'::jsonb,
    'CURATED', true
),
-- Q5: Valid Anagram (Strings, EASY)
(
    '10000000-0000-0000-0000-000000000005',
    'Valid Anagram',
    'valid-anagram',
    'Given two lowercase strings `s` and `t` on separate lines, print `true` if `t` is an anagram of `s`, and `false` otherwise.',
    'EASY', 2000, 262144,
    '1 <= s.length, t.length <= 5 * 10^4; lowercase English letters only.',
    '[{"input":"anagram\nnagaram","output":"true","explanation":"Both strings have identical character frequencies."},{"input":"rat\ncar","output":"false","explanation":"Character counts differ."}]'::jsonb,
    '{"java":"import java.util.*;\n\npublic class Main {\n    public static void main(String[] args) {\n        Scanner sc = new Scanner(System.in);\n        String s = sc.next();\n        String t = sc.next();\n        // TODO: compare character frequencies and print true or false\n    }\n}","python":"import sys\n\ndef solve():\n    parts = sys.stdin.read().split()\n    s, t = parts[0], parts[1]\n    # TODO: compare character frequencies and print true or false\n\nif __name__ == \"__main__\":\n    solve()","javascript":"const fs = require(\"fs\");\nconst [s, t] = fs.readFileSync(0, \"utf8\").trim().split(/\\s+/);\n// TODO: compare character frequencies and print true or false"}'::jsonb,
    'CURATED', true
),
-- Q6: Longest Common Prefix (Strings, MEDIUM)
(
    '10000000-0000-0000-0000-000000000006',
    'Longest Common Prefix',
    'longest-common-prefix',
    'Given `n` strings, print the longest common prefix shared among all of them. If there is no common prefix, print `NONE`. Input format: line 1 is `n`, followed by `n` strings separated by whitespace.',
    'MEDIUM', 2000, 262144,
    '1 <= n <= 200; 1 <= word.length <= 200; lowercase English letters.',
    '[{"input":"3\nflower flow flight","output":"fl","explanation":"All three words begin with fl."},{"input":"3\ndog racecar car","output":"NONE","explanation":"No shared starting prefix."}]'::jsonb,
    '{"java":"import java.util.*;\n\npublic class Main {\n    public static void main(String[] args) {\n        Scanner sc = new Scanner(System.in);\n        int n = sc.nextInt();\n        String[] words = new String[n];\n        for (int i = 0; i < n; i++) words[i] = sc.next();\n        // TODO: print longest common prefix or NONE\n    }\n}","python":"import sys\n\ndef solve():\n    parts = sys.stdin.read().split()\n    n = int(parts[0])\n    words = parts[1:1 + n]\n    # TODO: print longest common prefix or NONE\n\nif __name__ == \"__main__\":\n    solve()","javascript":"const fs = require(\"fs\");\nconst parts = fs.readFileSync(0, \"utf8\").trim().split(/\\s+/);\nconst n = Number(parts[0]);\nconst words = parts.slice(1, 1 + n);\n// TODO: print longest common prefix or NONE"}'::jsonb,
    'CURATED', true
),
-- Q7: Best Time to Buy and Sell Stock (Sliding Window, EASY)
(
    '10000000-0000-0000-0000-000000000007',
    'Best Time to Buy and Sell Stock',
    'best-time-to-buy-and-sell-stock',
    'Given daily stock prices for `n` days, print the maximum profit achievable by buying on one day and selling on a later day. Print `0` if no profit is possible. Input format: line 1 is `n`, line 2 contains `n` non-negative integers.',
    'EASY', 2000, 262144,
    '1 <= n <= 10^5; 0 <= prices[i] <= 10^4.',
    '[{"input":"6\n7 1 5 3 6 4","output":"5","explanation":"Buy at 1 and sell at 6 for profit 5."},{"input":"5\n7 6 4 3 1","output":"0","explanation":"Prices only decrease, so max profit is 0."}]'::jsonb,
    '{"java":"import java.util.*;\n\npublic class Main {\n    public static void main(String[] args) {\n        Scanner sc = new Scanner(System.in);\n        int n = sc.nextInt();\n        int[] prices = new int[n];\n        for (int i = 0; i < n; i++) prices[i] = sc.nextInt();\n        // TODO: track running min price and print max profit\n    }\n}","python":"import sys\n\ndef solve():\n    data = list(map(int, sys.stdin.read().split()))\n    n = data[0]\n    prices = data[1:1 + n]\n    # TODO: track running min price and print max profit\n\nif __name__ == \"__main__\":\n    solve()","javascript":"const fs = require(\"fs\");\nconst data = fs.readFileSync(0, \"utf8\").trim().split(/\\s+/).map(Number);\nconst n = data[0];\nconst prices = data.slice(1, 1 + n);\n// TODO: track running min price and print max profit"}'::jsonb,
    'CURATED', true
),
-- Q8: Longest Substring Without Repeating Characters (Sliding Window, MEDIUM)
(
    '10000000-0000-0000-0000-000000000008',
    'Longest Substring Without Repeating Characters',
    'longest-substring-without-repeating-characters',
    'Given a string `s`, print the length of the longest contiguous substring that contains no duplicate characters. Input format: a single line string `s`.',
    'MEDIUM', 2000, 262144,
    '0 <= s.length <= 5 * 10^4; ASCII characters.',
    '[{"input":"abcabcbb","output":"3","explanation":"abc has length 3."},{"input":"bbbbb","output":"1","explanation":"b has length 1."}]'::jsonb,
    '{"java":"import java.util.*;\n\npublic class Main {\n    public static void main(String[] args) {\n        Scanner sc = new Scanner(System.in);\n        String s = sc.hasNextLine() ? sc.nextLine() : \"\";\n        // TODO: maintain sliding window and print max length\n    }\n}","python":"import sys\n\ndef solve():\n    s = sys.stdin.read().rstrip(\"\\r\\n\")\n    # TODO: maintain sliding window and print max length\n\nif __name__ == \"__main__\":\n    solve()","javascript":"const fs = require(\"fs\");\nconst s = fs.readFileSync(0, \"utf8\").replace(/\\r?\\n$/, \"\");\n// TODO: maintain sliding window and print max length"}'::jsonb,
    'CURATED', true
),
-- Q9: Binary Search (Binary Search, EASY)
(
    '10000000-0000-0000-0000-000000000009',
    'Binary Search',
    'binary-search',
    'Given a strictly ascending array `nums` of length `n` and an integer `target`, print the 0-based index of `target`, or `-1` if it is not present, in O(log n) time. Input format: line 1 is `n target`, line 2 contains `n` sorted integers.',
    'EASY', 2000, 262144,
    '1 <= n <= 10^5; -10^9 <= nums[i], target <= 10^9.',
    '[{"input":"6 9\n-1 0 3 5 9 12","output":"4","explanation":"9 is located at index 4."},{"input":"6 2\n-1 0 3 5 9 12","output":"-1","explanation":"2 does not exist in nums."}]'::jsonb,
    '{"java":"import java.util.*;\n\npublic class Main {\n    public static void main(String[] args) {\n        Scanner sc = new Scanner(System.in);\n        int n = sc.nextInt();\n        int target = sc.nextInt();\n        int[] nums = new int[n];\n        for (int i = 0; i < n; i++) nums[i] = sc.nextInt();\n        // TODO: implement binary search and print index or -1\n    }\n}","python":"import sys\n\ndef solve():\n    data = list(map(int, sys.stdin.read().split()))\n    n, target = data[0], data[1]\n    nums = data[2:2 + n]\n    # TODO: implement binary search and print index or -1\n\nif __name__ == \"__main__\":\n    solve()","javascript":"const fs = require(\"fs\");\nconst data = fs.readFileSync(0, \"utf8\").trim().split(/\\s+/).map(Number);\nconst [n, target] = data;\nconst nums = data.slice(2, 2 + n);\n// TODO: implement binary search and print index or -1"}'::jsonb,
    'CURATED', true
),
-- Q10: Find Minimum in Rotated Sorted Array (Binary Search, MEDIUM)
(
    '10000000-0000-0000-0000-000000000010',
    'Find Minimum in Rotated Sorted Array',
    'find-minimum-in-rotated-sorted-array',
    'Given a sorted array of unique integers rotated between `1` and `n` times, print the minimum element in O(log n) time. Input format: line 1 is `n`, line 2 contains `n` distinct integers.',
    'MEDIUM', 2000, 262144,
    '1 <= n <= 5000; -5000 <= nums[i] <= 5000; all values unique.',
    '[{"input":"5\n3 4 5 1 2","output":"1","explanation":"Minimum element is 1."},{"input":"4\n11 13 15 17","output":"11","explanation":"Array is rotated back to sorted order."}]'::jsonb,
    '{"java":"import java.util.*;\n\npublic class Main {\n    public static void main(String[] args) {\n        Scanner sc = new Scanner(System.in);\n        int n = sc.nextInt();\n        int[] nums = new int[n];\n        for (int i = 0; i < n; i++) nums[i] = sc.nextInt();\n        // TODO: use binary search to print minimum element\n    }\n}","python":"import sys\n\ndef solve():\n    data = list(map(int, sys.stdin.read().split()))\n    n = data[0]\n    nums = data[1:1 + n]\n    # TODO: use binary search to print minimum element\n\nif __name__ == \"__main__\":\n    solve()","javascript":"const fs = require(\"fs\");\nconst data = fs.readFileSync(0, \"utf8\").trim().split(/\\s+/).map(Number);\nconst n = data[0];\nconst nums = data.slice(1, 1 + n);\n// TODO: use binary search to print minimum element"}'::jsonb,
    'CURATED', true
),
-- Q11: Climbing Stairs (Recursion & DP, EASY)
(
    '10000000-0000-0000-0000-000000000011',
    'Climbing Stairs',
    'climbing-stairs',
    'You are climbing a staircase of `n` steps and can climb either `1` or `2` steps at a time. Print the total number of distinct ways to reach the top. Input format: a single integer `n`.',
    'EASY', 2000, 262144,
    '1 <= n <= 45.',
    '[{"input":"2","output":"2","explanation":"(1+1) or (2)."},{"input":"3","output":"3","explanation":"(1+1+1), (1+2), or (2+1)."}]'::jsonb,
    '{"java":"import java.util.*;\n\npublic class Main {\n    public static void main(String[] args) {\n        Scanner sc = new Scanner(System.in);\n        int n = sc.nextInt();\n        // TODO: handle base cases and print number of ways\n    }\n}","python":"import sys\n\ndef solve():\n    n = int(sys.stdin.read().strip())\n    # TODO: handle base cases and print number of ways\n\nif __name__ == \"__main__\":\n    solve()","javascript":"const fs = require(\"fs\");\nconst n = Number(fs.readFileSync(0, \"utf8\").trim());\n// TODO: handle base cases and print number of ways"}'::jsonb,
    'CURATED', true
),
-- Q12: House Robber (Recursion & DP, MEDIUM)
(
    '10000000-0000-0000-0000-000000000012',
    'House Robber',
    'house-robber',
    'Given an array representing the amount of money in each house along a street, print the maximum amount you can collect without picking two adjacent houses. Input format: line 1 is `n`, line 2 contains `n` non-negative integers.',
    'MEDIUM', 2000, 262144,
    '1 <= n <= 100; 0 <= nums[i] <= 400.',
    '[{"input":"4\n1 2 3 1","output":"4","explanation":"Pick index 0 (1) and index 2 (3)."},{"input":"5\n2 7 9 3 1","output":"12","explanation":"Pick 2 + 9 + 1 = 12."}]'::jsonb,
    '{"java":"import java.util.*;\n\npublic class Main {\n    public static void main(String[] args) {\n        Scanner sc = new Scanner(System.in);\n        int n = sc.nextInt();\n        int[] nums = new int[n];\n        for (int i = 0; i < n; i++) nums[i] = sc.nextInt();\n        // TODO: apply DP and print max non-adjacent sum\n    }\n}","python":"import sys\n\ndef solve():\n    data = list(map(int, sys.stdin.read().split()))\n    n = data[0]\n    nums = data[1:1 + n]\n    # TODO: apply DP and print max non-adjacent sum\n\nif __name__ == \"__main__\":\n    solve()","javascript":"const fs = require(\"fs\");\nconst data = fs.readFileSync(0, \"utf8\").trim().split(/\\s+/).map(Number);\nconst n = data[0];\nconst nums = data.slice(1, 1 + n);\n// TODO: apply DP and print max non-adjacent sum"}'::jsonb,
    'CURATED', true
)
ON CONFLICT (slug) DO NOTHING;

-- 3. Map questions to topics (2 primary per topic + relevant cross-tags)
INSERT INTO question_topics (question_id, topic_id)
SELECT '10000000-0000-0000-0000-000000000001'::uuid, id FROM topics WHERE slug = 'arrays-hashing'
UNION ALL
SELECT '10000000-0000-0000-0000-000000000002'::uuid, id FROM topics WHERE slug = 'arrays-hashing'
UNION ALL
SELECT '10000000-0000-0000-0000-000000000003'::uuid, id FROM topics WHERE slug IN ('two-pointers', 'strings')
UNION ALL
SELECT '10000000-0000-0000-0000-000000000004'::uuid, id FROM topics WHERE slug = 'two-pointers'
UNION ALL
SELECT '10000000-0000-0000-0000-000000000005'::uuid, id FROM topics WHERE slug IN ('strings', 'arrays-hashing')
UNION ALL
SELECT '10000000-0000-0000-0000-000000000006'::uuid, id FROM topics WHERE slug = 'strings'
UNION ALL
SELECT '10000000-0000-0000-0000-000000000007'::uuid, id FROM topics WHERE slug IN ('sliding-window', 'arrays-hashing')
UNION ALL
SELECT '10000000-0000-0000-0000-000000000008'::uuid, id FROM topics WHERE slug IN ('sliding-window', 'strings')
UNION ALL
SELECT '10000000-0000-0000-0000-000000000009'::uuid, id FROM topics WHERE slug = 'binary-search'
UNION ALL
SELECT '10000000-0000-0000-0000-000000000010'::uuid, id FROM topics WHERE slug = 'binary-search'
UNION ALL
SELECT '10000000-0000-0000-0000-000000000011'::uuid, id FROM topics WHERE slug = 'recursion-dp'
UNION ALL
SELECT '10000000-0000-0000-0000-000000000012'::uuid, id FROM topics WHERE slug = 'recursion-dp'
ON CONFLICT DO NOTHING;

-- 4. Seed sample (is_hidden=false) and hidden (is_hidden=true) test cases (5 per question = 60 total)
INSERT INTO test_cases (id, question_id, input_data, expected_output, is_hidden, order_index) VALUES
-- Q1: Two Sum
('20000000-0000-0000-0000-000000000101', '10000000-0000-0000-0000-000000000001', E'4 9\n2 7 11 15',      '0 1', false, 1),
('20000000-0000-0000-0000-000000000102', '10000000-0000-0000-0000-000000000001', E'3 6\n3 2 4',         '1 2', false, 2),
('20000000-0000-0000-0000-000000000103', '10000000-0000-0000-0000-000000000001', E'2 6\n3 3',           '0 1', true,  3),
('20000000-0000-0000-0000-000000000104', '10000000-0000-0000-0000-000000000001', E'5 -8\n-1 -2 -3 -4 -5','2 4', true,  4),
('20000000-0000-0000-0000-000000000105', '10000000-0000-0000-0000-000000000001', E'4 0\n0 4 3 0',       '0 3', true,  5),
-- Q2: Product of Array Except Self
('20000000-0000-0000-0000-000000000201', '10000000-0000-0000-0000-000000000002', E'4\n1 2 3 4',         '24 12 8 6', false, 1),
('20000000-0000-0000-0000-000000000202', '10000000-0000-0000-0000-000000000002', E'5\n-1 1 0 -3 3',     '0 0 9 0 0', false, 2),
('20000000-0000-0000-0000-000000000203', '10000000-0000-0000-0000-000000000002', E'2\n5 7',             '7 5',       true,  3),
('20000000-0000-0000-0000-000000000204', '10000000-0000-0000-0000-000000000002', E'3\n0 0 5',           '0 0 0',     true,  4),
('20000000-0000-0000-0000-000000000205', '10000000-0000-0000-0000-000000000002', E'4\n-2 -3 -4 -5',     '-60 -40 -30 -24', true, 5),
-- Q3: Valid Palindrome
('20000000-0000-0000-0000-000000000301', '10000000-0000-0000-0000-000000000003', 'A man, a plan, a canal: Panama', 'true',  false, 1),
('20000000-0000-0000-0000-000000000302', '10000000-0000-0000-0000-000000000003', 'race a car',                     'false', false, 2),
('20000000-0000-0000-0000-000000000303', '10000000-0000-0000-0000-000000000003', ' ',                              'true',  true,  3),
('20000000-0000-0000-0000-000000000304', '10000000-0000-0000-0000-000000000003', '0P',                             'false', true,  4),
('20000000-0000-0000-0000-000000000305', '10000000-0000-0000-0000-000000000003', '12321!',                         'true',  true,  5),
-- Q4: Two Sum II - Sorted
('20000000-0000-0000-0000-000000000401', '10000000-0000-0000-0000-000000000004', E'4 9\n2 7 11 15',     '1 2', false, 1),
('20000000-0000-0000-0000-000000000402', '10000000-0000-0000-0000-000000000004', E'3 6\n2 3 4',         '1 3', false, 2),
('20000000-0000-0000-0000-000000000403', '10000000-0000-0000-0000-000000000004', E'2 -1\n-1 0',         '1 2', true,  3),
('20000000-0000-0000-0000-000000000404', '10000000-0000-0000-0000-000000000004', E'5 10\n1 2 4 6 9',    '3 4', true,  4),
('20000000-0000-0000-0000-000000000405', '10000000-0000-0000-0000-000000000004', E'4 0\n-5 -2 2 8',     '2 3', true,  5),
-- Q5: Valid Anagram
('20000000-0000-0000-0000-000000000501', '10000000-0000-0000-0000-000000000005', E'anagram\nnagaram',   'true',  false, 1),
('20000000-0000-0000-0000-000000000502', '10000000-0000-0000-0000-000000000005', E'rat\ncar',           'false', false, 2),
('20000000-0000-0000-0000-000000000503', '10000000-0000-0000-0000-000000000005', E'a\na',               'true',  true,  3),
('20000000-0000-0000-0000-000000000504', '10000000-0000-0000-0000-000000000005', E'ab\na',              'false', true,  4),
('20000000-0000-0000-0000-000000000505', '10000000-0000-0000-0000-000000000005', E'aacc\nccac',         'false', true,  5),
-- Q6: Longest Common Prefix
('20000000-0000-0000-0000-000000000601', '10000000-0000-0000-0000-000000000006', E'3\nflower flow flight', 'fl',   false, 1),
('20000000-0000-0000-0000-000000000602', '10000000-0000-0000-0000-000000000006', E'3\ndog racecar car',    'NONE', false, 2),
('20000000-0000-0000-0000-000000000603', '10000000-0000-0000-0000-000000000006', E'1\nalone',              'alone',true,  3),
('20000000-0000-0000-0000-000000000604', '10000000-0000-0000-0000-000000000006', E'2\nab a',               'a',    true,  4),
('20000000-0000-0000-0000-000000000605', '10000000-0000-0000-0000-000000000006', E'3\ninter intersection interval', 'inter', true, 5),
-- Q7: Best Time to Buy and Sell Stock
('20000000-0000-0000-0000-000000000701', '10000000-0000-0000-0000-000000000007', E'6\n7 1 5 3 6 4',     '5', false, 1),
('20000000-0000-0000-0000-000000000702', '10000000-0000-0000-0000-000000000007', E'5\n7 6 4 3 1',       '0', false, 2),
('20000000-0000-0000-0000-000000000703', '10000000-0000-0000-0000-000000000007', E'1\n5',               '0', true,  3),
('20000000-0000-0000-0000-000000000704', '10000000-0000-0000-0000-000000000007', E'2\n2 9',             '7', true,  4),
('20000000-0000-0000-0000-000000000705', '10000000-0000-0000-0000-000000000007', E'4\n3 3 5 0',         '2', true,  5),
-- Q8: Longest Substring Without Repeating Characters
('20000000-0000-0000-0000-000000000801', '10000000-0000-0000-0000-000000000008', 'abcabcbb', '3', false, 1),
('20000000-0000-0000-0000-000000000802', '10000000-0000-0000-0000-000000000008', 'bbbbb',    '1', false, 2),
('20000000-0000-0000-0000-000000000803', '10000000-0000-0000-0000-000000000008', 'pwwkew',   '3', true,  3),
('20000000-0000-0000-0000-000000000804', '10000000-0000-0000-0000-000000000008', '',         '0', true,  4),
('20000000-0000-0000-0000-000000000805', '10000000-0000-0000-0000-000000000008', 'dvdf',     '3', true,  5),
-- Q9: Binary Search
('20000000-0000-0000-0000-000000000901', '10000000-0000-0000-0000-000000000009', E'6 9\n-1 0 3 5 9 12', '4',  false, 1),
('20000000-0000-0000-0000-000000000902', '10000000-0000-0000-0000-000000000009', E'6 2\n-1 0 3 5 9 12', '-1', false, 2),
('20000000-0000-0000-0000-000000000903', '10000000-0000-0000-0000-000000000009', E'1 5\n5',             '0',  true,  3),
('20000000-0000-0000-0000-000000000904', '10000000-0000-0000-0000-000000000009', E'1 2\n5',             '-1', true,  4),
('20000000-0000-0000-0000-000000000905', '10000000-0000-0000-0000-000000000009', E'4 10\n1 4 7 10',     '3',  true,  5),
-- Q10: Find Minimum in Rotated Sorted Array
('20000000-0000-0000-0000-000000001001', '10000000-0000-0000-0000-000000000010', E'5\n3 4 5 1 2',       '1',  false, 1),
('20000000-0000-0000-0000-000000001002', '10000000-0000-0000-0000-000000000010', E'4\n11 13 15 17',     '11', false, 2),
('20000000-0000-0000-0000-000000001003', '10000000-0000-0000-0000-000000000010', E'1\n0',                '0',  true,  3),
('20000000-0000-0000-0000-000000001004', '10000000-0000-0000-0000-000000000010', E'2\n2 1',             '1',  true,  4),
('20000000-0000-0000-0000-000000001005', '10000000-0000-0000-0000-000000000010', E'7\n4 5 6 7 0 1 2',   '0',  true,  5),
-- Q11: Climbing Stairs
('20000000-0000-0000-0000-000000001101', '10000000-0000-0000-0000-000000000011', '2',  '2',         false, 1),
('20000000-0000-0000-0000-000000001102', '10000000-0000-0000-0000-000000000011', '3',  '3',         false, 2),
('20000000-0000-0000-0000-000000001103', '10000000-0000-0000-0000-000000000011', '1',  '1',         true,  3),
('20000000-0000-0000-0000-000000001104', '10000000-0000-0000-0000-000000000011', '5',  '8',         true,  4),
('20000000-0000-0000-0000-000000001105', '10000000-0000-0000-0000-000000000011', '45', '1836311903',true,  5),
-- Q12: House Robber
('20000000-0000-0000-0000-000000001201', '10000000-0000-0000-0000-000000000012', E'4\n1 2 3 1',         '4',  false, 1),
('20000000-0000-0000-0000-000000001202', '10000000-0000-0000-0000-000000000012', E'5\n2 7 9 3 1',       '12', false, 2),
('20000000-0000-0000-0000-000000001203', '10000000-0000-0000-0000-000000000012', E'1\n7',               '7',  true,  3),
('20000000-0000-0000-0000-000000001204', '10000000-0000-0000-0000-000000000012', E'2\n5 10',            '10', true,  4),
('20000000-0000-0000-0000-000000001205', '10000000-0000-0000-0000-000000000012', E'4\n2 1 1 2',         '4',  true,  5)
ON CONFLICT (id) DO NOTHING;
