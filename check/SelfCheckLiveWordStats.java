package check;

import stats.LiveWordStats;
import stats.WordCount;
import stats.WordStats;

import java.lang.reflect.Field;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.ConcurrentModificationException;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Random;
import java.util.Set;
import java.util.function.IntConsumer;

/**
 * Self-check for the assignment. Run it (Run > "Self Check") and read the
 * report.
 * [PASS] the test passed
 * [FAIL] the test failed; the reason is printed
 * Part F is optional: its failures are reported as [ -- ] and do not count.
 *
 * The tests of part D use 200 000 different words (one of them 400 000). A test
 * that needs
 * much more time than its limit is stopped early, so the whole check always
 * ends.
 */
public class SelfCheckLiveWordStats {

    private interface Test {
        void run() throws Exception;
    }

    private static final String[] TITLES = {
            "Part A  counting", "Part B  removing", "Part C  the list in order",
            "Part D  speed", "Part F  optional (extra)" };
    private static final int[] passed = new int[TITLES.length];
    private static final int[] total = new int[TITLES.length];
    private static final int OPTIONAL = 4;
    private static int part;

    public static void main(String[] args) {
        partCounting();
        partRemoving();
        partOrder();
        partSpeed();
        partOptional();
        System.out.println();
        System.out.println("================ summary ================");
        for (int k = 0; k < TITLES.length; k++) {
            System.out.printf("%-32s %2d / %2d%n", TITLES[k], passed[k], total[k]);
        }
    }

    // ================================================================ small tools

    private static WordStats of(String text) {
        WordStats s = new LiveWordStats();
        for (String w : text.trim().split(" +"))
            if (!w.isEmpty())
                s.add(w);
        return s;
    }

    /** The whole list as text: "the:3 a:2 cat:1". */
    private static String list(WordStats s) {
        StringBuilder sb = new StringBuilder();
        for (WordCount wc : s)
            sb.append(sb.length() == 0 ? "" : " ").append(wc.word()).append(':').append(wc.count());
        return sb.toString();
    }

    /**
     * A simple model (a hash map, sorted when the list is needed) to compare with.
     */
    private static class Model {
        final Map<String, Integer> counts = new HashMap<>();
        int total;

        void add(String w) {
            counts.merge(w, 1, Integer::sum);
            total++;
        }

        void remove(String w) {
            if (counts.merge(w, -1, Integer::sum) == 0)
                counts.remove(w);
            total--;
        }

        String list() {
            List<Map.Entry<String, Integer>> rows = new ArrayList<>(counts.entrySet());
            rows.sort((a, b) -> a.getValue().equals(b.getValue()) ? a.getKey().compareTo(b.getKey())
                    : b.getValue() - a.getValue());
            StringBuilder sb = new StringBuilder();
            for (Map.Entry<String, Integer> e : rows)
                sb.append(sb.length() == 0 ? "" : " ").append(e.getKey()).append(':').append(e.getValue());
            return sb.toString();
        }
    }

    // ================================================================ Part A:
    // counting

    private static void partCounting() {
        header(0);
        test("a new structure is empty", () -> {
            WordStats s = new LiveWordStats();
            eq(0, s.size(), "size()");
            eq(0, s.total(), "total()");
            eq(0, s.count("word"), "count(\"word\")");
            check(!s.iterator().hasNext(), "the list of an empty structure must be empty");
        });
        test("add() and count()", () -> {
            WordStats s = of("the cat saw the dog and the dog saw the cat");
            eq(4, s.count("the"), "count(\"the\")");
            eq(2, s.count("cat"), "count(\"cat\")");
            eq(2, s.count("dog"), "count(\"dog\")");
            eq(2, s.count("saw"), "count(\"saw\")");
            eq(1, s.count("and"), "count(\"and\")");
            eq(0, s.count("bird"), "count(\"bird\")");
            eq(5, s.size(), "size() (different words)");
            eq(11, s.total(), "total() (all words)");
        });
        test("a word that is the beginning of another word", () -> {
            WordStats s = of("and and ant another");
            eq(2, s.count("and"), "count(\"and\")");
            eq(1, s.count("ant"), "count(\"ant\")");
            eq(0, s.count("an"), "count(\"an\"): \"an\" was never added");
            eq(0, s.count("a"), "count(\"a\")");
            eq(0, s.count("anothers"), "count(\"anothers\")");
            eq(0, s.count("ands"), "count(\"ands\")");
            s.add("an");
            s.add("a");
            eq(1, s.count("an"), "count(\"an\") after add(\"an\")");
            eq(1, s.count("a"), "count(\"a\") after add(\"a\")");
            eq(2, s.count("and"), "count(\"and\") must not change");
            eq(5, s.size(), "size()");
        });
        test("digits are characters of a word too", () -> {
            WordStats s = of("mp3 2026 mp3 a1 1a 0 z9z");
            eq(2, s.count("mp3"), "count(\"mp3\")");
            eq(1, s.count("2026"), "count(\"2026\")");
            eq(1, s.count("a1"), "count(\"a1\")");
            eq(1, s.count("1a"), "count(\"1a\")");
            eq(1, s.count("0"), "count(\"0\")");
            eq(0, s.count("mp"), "count(\"mp\")");
            eq(6, s.size(), "size()");
        });
        test("a word that is not clean is refused, and nothing changes", () -> {
            WordStats s = of("one two");
            for (String bad : new String[] { null, "", "Two", "two words", "don't", "x-y", "café", "a.b" }) {
                String shown = bad == null ? "null" : "\"" + bad + "\"";
                throwsEx(IllegalArgumentException.class, () -> s.add(bad), "add(" + shown + ")");
                throwsEx(IllegalArgumentException.class, () -> s.remove(bad), "remove(" + shown + ")");
                throwsEx(IllegalArgumentException.class, () -> s.count(bad), "count(" + shown + ")");
            }
            eq(2, s.size(), "size() after the refused calls");
            eq(2, s.total(), "total() after the refused calls");
            eq("one:1 two:1", list(s), "the list after the refused calls");
        });
        test("LiveWordStats keeps its data without java.util collections", () -> {
            new LiveWordStats().add("x");
            Set<Class<?>> seen = new HashSet<>();
            ArrayDeque<Class<?>> todo = new ArrayDeque<>();
            todo.add(LiveWordStats.class);
            while (!todo.isEmpty()) {
                Class<?> c = todo.poll();
                if (!seen.add(c))
                    continue;
                for (Class<?> inner : c.getDeclaredClasses())
                    todo.add(inner);
                for (Field f : c.getDeclaredFields()) {
                    Class<?> t = f.getType();
                    while (t.isArray())
                        t = t.getComponentType();
                    check(!t.getName().startsWith("java.util."),
                            "field " + c.getSimpleName() + "." + f.getName() + " is a " + t.getName());
                    if (!t.isPrimitive() && !t.getName().startsWith("java."))
                        todo.add(t);
                }
            }
        });
    }

    // ================================================================ Part B:
    // removing

    private static void partRemoving() {
        header(1);
        test("remove() takes one occurrence away", () -> {
            WordStats s = of("to be or not to be");
            s.remove("be");
            eq(1, s.count("be"), "count(\"be\") after one remove");
            eq(2, s.count("to"), "count(\"to\")");
            eq(4, s.size(), "size()");
            eq(5, s.total(), "total()");
        });
        test("a word whose count becomes 0 is forgotten", () -> {
            WordStats s = of("to be or not to be");
            s.remove("or");
            eq(0, s.count("or"), "count(\"or\")");
            eq(3, s.size(), "size()");
            eq(5, s.total(), "total()");
            eq("be:2 to:2 not:1", list(s), "the list");
            s.remove("be");
            s.remove("be");
            s.remove("to");
            s.remove("to");
            s.remove("not");
            eq(0, s.size(), "size() after removing everything");
            eq(0, s.total(), "total() after removing everything");
            check(!s.iterator().hasNext(), "the list must be empty after removing everything");
        });
        test("removing a word that is not there", () -> {
            WordStats s = of("red green red");
            throwsEx(NoSuchElementException.class, () -> s.remove("blue"), "remove(\"blue\")");
            throwsEx(NoSuchElementException.class, () -> s.remove("re"), "remove(\"re\"): only a beginning of \"red\"");
            throwsEx(NoSuchElementException.class, () -> s.remove("reds"), "remove(\"reds\")");
            s.remove("green");
            throwsEx(NoSuchElementException.class, () -> s.remove("green"), "remove(\"green\") a second time");
            eq(2, s.count("red"), "count(\"red\")");
            eq(1, s.size(), "size()");
            eq(2, s.total(), "total()");
        });
        test("removing a word does not hurt the words that share its beginning", () -> {
            WordStats s = of("a an and ant another");
            s.remove("and");
            eq(0, s.count("and"), "count(\"and\")");
            eq(1, s.count("an"), "count(\"an\") after removing \"and\"");
            eq(1, s.count("ant"), "count(\"ant\") after removing \"and\"");
            s.remove("an");
            eq(0, s.count("an"), "count(\"an\")");
            eq(1, s.count("a"), "count(\"a\") after removing \"an\"");
            eq(1, s.count("ant"), "count(\"ant\") after removing \"an\"");
            eq(1, s.count("another"), "count(\"another\") after removing \"an\"");
            s.remove("another");
            eq(1, s.count("ant"), "count(\"ant\") after removing \"another\"");
            eq("a:1 ant:1", list(s), "the list");
            WordStats t = of("go going gone");
            t.remove("going");
            t.remove("gone");
            eq(1, t.count("go"), "count(\"go\") after removing \"going\" and \"gone\"");
            t.add("go");
            eq("go:2", list(t), "the list after add(\"go\")");
        });
        test("a forgotten word can come back", () -> {
            WordStats s = of("sun moon sun");
            s.remove("sun");
            s.remove("sun");
            eq(0, s.count("sun"), "count(\"sun\")");
            s.add("sun");
            eq(1, s.count("sun"), "count(\"sun\") after it came back");
            s.add("sun");
            s.add("sun");
            eq("sun:3 moon:1", list(s), "the list");
            eq(2, s.size(), "size()");
            eq(4, s.total(), "total()");
        });
    }

    // ================================================================ Part C: the
    // list in order

    private static void partOrder() {
        header(2);
        test("the most used word first; equal counts in alphabetical order", () -> {
            WordStats s = of("the cat saw the dog and the dog saw the cat");
            eq("the:4 cat:2 dog:2 saw:2 and:1", list(s), "the list");
            eq("b:1 b1:1 ba:1 c:1 z:1 zebra:1", list(of("zebra c b ba z b1")), "the list (all counts equal)");
            eq("7:2 77:2 a:2 0:1", list(of("a 77 7 0 a 7 77")), "the list (digits come before letters)");
        });
        test("a word moves in the list when its count changes", () -> {
            WordStats s = of("a b c d e");
            s.add("d");
            eq("d:2 a:1 b:1 c:1 e:1", list(s), "after add(\"d\")");
            s.add("b");
            eq("b:2 d:2 a:1 c:1 e:1", list(s), "after add(\"b\")");
            s.add("d");
            s.add("e");
            s.add("e");
            eq("d:3 e:3 b:2 a:1 c:1", list(s), "after three more adds");
            s.remove("d");
            eq("e:3 b:2 d:2 a:1 c:1", list(s), "after remove(\"d\")");
            s.remove("d");
            s.remove("e");
            eq("b:2 e:2 a:1 c:1 d:1", list(s), "after two more removes");
            s.remove("a");
            eq("b:2 e:2 c:1 d:1", list(s), "after \"a\" disappeared");
        });
        test("4000 random changes, the whole list compared after every change", () -> {
            Random rnd = new Random(2026);
            String[] voc = new String[48];
            String[] stems = { "a", "an", "and", "the", "th", "to", "x", "data", "tree", "list", "7", "42" };
            for (int i = 0; i < voc.length; i++)
                voc[i] = stems[i % stems.length] + (i < stems.length ? "" : Integer.toString(i / stems.length, 36));
            WordStats s = new LiveWordStats();
            Model m = new Model();
            for (int step = 1; step <= 4000; step++) {
                String w = voc[rnd.nextInt(voc.length)];
                boolean grow = (step / 500) % 2 == 0; // growing and shrinking periods
                if (!m.counts.containsKey(w) || rnd.nextInt(100) < (grow ? 70 : 30)) {
                    s.add(w);
                    m.add(w);
                } else {
                    s.remove(w);
                    m.remove(w);
                }
                eq(m.list(), list(s), "the list after change " + step);
                eq(m.counts.size(), s.size(), "size() after change " + step);
                eq(m.total, s.total(), "total() after change " + step);
            }
            for (String w : voc)
                eq(m.counts.getOrDefault(w, 0), s.count(w), "count(\"" + w + "\") at the end");
        });
        test("reading the list changes nothing", () -> {
            WordStats s = of("b a c b a b d");
            String first = list(s);
            eq("b:3 a:2 c:1 d:1", first, "the list");
            eq(first, list(s), "the list, read a second time");
            Iterator<WordCount> half = s.iterator();
            half.next();
            half.next(); // an iterator that is left in the middle
            eq(first, list(s), "the list, after another iterator read two rows");
            eq(3, s.count("b"), "count(\"b\") after reading the list");
            eq(4, s.size(), "size() after reading the list");
            s.add("d");
            s.add("d");
            s.remove("b");
            eq("d:3 a:2 b:2 c:1", list(s), "the list after later changes");
        });
        test("two iterators at the same time, hasNext() and the end of the list", () -> {
            WordStats s = of("p q q r r r");
            Iterator<WordCount> x = s.iterator(), y = s.iterator();
            eq("r:3", String.valueOf(x.next()), "first row of iterator 1");
            eq("r:3", String.valueOf(y.next()), "first row of iterator 2");
            eq("q:2", String.valueOf(x.next()), "second row of iterator 1");
            check(x.hasNext() && x.hasNext() && x.hasNext(), "hasNext() must not move the iterator");
            eq("p:1", String.valueOf(x.next()), "third row of iterator 1");
            check(!x.hasNext(), "iterator 1 must be at the end");
            eq("q:2", String.valueOf(y.next()), "second row of iterator 2");
            throwsEx(NoSuchElementException.class, x::next, "next() at the end of the list");
            check(y.hasNext(), "iterator 2 still has a row");
        });
    }

    // ================================================================ Part D:
    // speed

    private static final int N = 200_000;
    private static final int MANY = 400_000; // for the test of new words
    private static String bigFailure; // set when making the N words was too slow

    /** Different words of four letters: word(0) = "aaaa", word(1) = "aaab", ... */
    private static String word(int i) {
        char[] c = new char[4];
        for (int k = 3; k >= 0; k--) {
            c[k] = (char) ('a' + i % 26);
            i /= 26;
        }
        return new String(c);
    }

    /** The k-th word in a mixed (not alphabetical) order. */
    private static String mixed(int k) {
        return word((int) (k * 7919L % N));
    }

    /** The same, for MANY words. */
    private static String mixedMany(int k) {
        return word((int) (k * 7919L % MANY));
    }

    /**
     * Runs body for i = 0 .. times-1 and returns the seconds it took. The clock is
     * read after
     * every 500 calls; when the limit is passed the test fails at once.
     */
    private static double timed(String what, int times, double limit, IntConsumer body) {
        long start = System.nanoTime();
        for (int i = 0; i < times; i++) {
            body.accept(i);
            if (i % 500 == 499) {
                double s = (System.nanoTime() - start) / 1e9;
                if (s > limit) {
                    throw new AssertionError(
                            String.format("%s: stopped after %.1f s with only %d%% done (limit %.0f s)",
                                    what, s, (int) (100L * (i + 1) / times), limit));
                }
            }
        }
        return (System.nanoTime() - start) / 1e9;
    }

    /**
     * A structure with N different words; word mixed(k) is used 1 + k % 5 times.
     */
    private static WordStats big() {
        if (bigFailure != null)
            throw new AssertionError(bigFailure + " (seen in an earlier test)");
        WordStats s = new LiveWordStats();
        try {
            timed("making " + N + " different words", N, 15, k -> s.add(mixed(k)));
            timed("using them 600 000 times in total", N, 15, k -> {
                for (int j = k % 5; j > 0; j--)
                    s.add(mixed(k));
            });
        } catch (AssertionError e) {
            bigFailure = e.getMessage();
            throw e;
        }
        return s;
    }

    private static void partSpeed() {
        header(3);
        test("count() with 200 000 different words: 2 000 000 calls", () -> {
            WordStats s = big();
            long[] sum = { 0 };
            timed("2 000 000 calls of count()", 2_000_000, 3, i -> {
                sum[0] += s.count(mixed(i % N));
                sum[0] += s.count((i % 2 == 0) ? "zzzzz" : "aaa"); // words that are not there
            });
            eq(30L * N, sum[0], "sum of the counts");
        });
        test("changing the count of a word that is already there: 1 000 000 changes", () -> {
            WordStats s = big();
            Random rnd = new Random(5);
            int[] pick = new int[500_000];
            for (int i = 0; i < pick.length; i++)
                pick[i] = rnd.nextInt(N);
            timed("500 000 calls of add() for old words", pick.length, 3, i -> s.add(mixed(pick[i])));
            eq(3 * N + pick.length, s.total(), "total() after the adds");
            eq(N, s.size(), "size() after the adds");
            timed("500 000 calls of remove() for old words", pick.length, 3, i -> s.remove(mixed(pick[i])));
            eq(3 * N, s.total(), "total() after the removes");
            eq(1 + (pick[0] % 5), s.count(mixed(pick[0])), "a count after the removes");
            Iterator<WordCount> it = s.iterator();
            eq(5, it.next().count(), "count of the first row after the removes");
        });
        test("new words, and words that disappear: 400 000 of each", () -> {
            WordStats s = new LiveWordStats();
            timed("400 000 calls of add() for new words", MANY, 3, k -> s.add(mixedMany(k)));
            eq(MANY, s.size(), "size()");
            timed("400 000 calls of remove() for words used once", MANY, 3, k -> s.remove(mixedMany(MANY - 1 - k)));
            eq(0, s.size(), "size() at the end");
            eq(0, s.count(mixed(1)), "count() of a word that disappeared");
        });
        test("the first 20 rows after a change, 30 000 times, with 200 000 different words", () -> {
            WordStats s = big();
            String[] last = new String[20];
            int[] lastCount = new int[20];
            timed("30 000 times: one change, a new iterator, 20 rows", 30_000, 3, i -> {
                s.add(mixed(i * 13 % N));
                Iterator<WordCount> it = s.iterator();
                for (int r = 0; r < 20; r++) {
                    WordCount wc = it.next();
                    last[r] = wc.word();
                    lastCount[r] = wc.count();
                }
            });
            for (int r = 1; r < 20; r++) {
                boolean ordered = lastCount[r - 1] > lastCount[r]
                        || (lastCount[r - 1] == lastCount[r] && last[r - 1].compareTo(last[r]) < 0);
                check(ordered, "rows " + r + " and " + (r + 1) + " are in the wrong order: "
                        + last[r - 1] + ":" + lastCount[r - 1] + " then " + last[r] + ":" + lastCount[r]);
            }
            check(lastCount[0] >= 6, "the first row must be a word that is used at least 6 times");
        });
        test("the whole list of 200 000 different words", () -> {
            WordStats s = big();
            Iterator<WordCount> it = s.iterator();
            WordCount[] prev = { null };
            int[] rows = { 0 };
            timed("reading 200 000 rows", N, 4, i -> {
                WordCount wc = it.next();
                WordCount p = prev[0];
                if (p != null && !(p.count() > wc.count()
                        || (p.count() == wc.count() && p.word().compareTo(wc.word()) < 0))) {
                    throw new AssertionError("wrong order at row " + (i + 1) + ": " + p + " then " + wc);
                }
                prev[0] = wc;
                rows[0]++;
            });
            check(!it.hasNext(), "the list must end after " + N + " rows");
            eq(1, prev[0].count(), "count of the last row");
        });
    }

    // ================================================================ Part F:
    // optional

    private static void partOptional() {
        header(OPTIONAL);
        test("an iterator notices that the words changed after it was made", () -> {
            WordStats s = of("a b b c c c");
            Iterator<WordCount> it = s.iterator();
            eq("c:3", String.valueOf(it.next()), "first row");
            s.add("a");
            throwsEx(ConcurrentModificationException.class, it::next, "next() after add()");
            Iterator<WordCount> it2 = s.iterator();
            s.remove("b");
            throwsEx(ConcurrentModificationException.class, it2::next, "next() after remove()");
            Iterator<WordCount> it3 = s.iterator();
            try {
                s.remove("nothing");
            } catch (NoSuchElementException expected) {
                // a refused call changes nothing
            }
            eq("c:3", String.valueOf(it3.next()), "next() after a refused remove()");
            eq("c:3 a:2 b:1", list(s), "the list");
        });
    }

    // ================================================================ helpers

    private static void header(int p) {
        part = p;
        System.out.println();
        System.out.println("---- " + TITLES[p] + " ----");
    }

    private static void test(String name, Test t) {
        total[part]++;
        boolean optional = part == OPTIONAL;
        try {
            t.run();
            passed[part]++;
            System.out.println("[PASS] " + name);
        } catch (UnsupportedOperationException e) {
            System.out.println("[TODO] " + name + "  -> not implemented: " + where(e));
        } catch (AssertionError e) {
            System.out.println((optional ? "[ -- ] " : "[FAIL] ") + name + "  -> " + e.getMessage());
        } catch (Throwable e) {
            System.out.println((optional ? "[ -- ] " : "[FAIL] ") + name + "  -> "
                    + e.getClass().getSimpleName() + ": " + e.getMessage() + "  at " + where(e));
        }
    }

    private static String where(Throwable e) {
        for (StackTraceElement s : e.getStackTrace()) {
            String c = s.getClassName();
            if (c.startsWith("stats.") && !c.equals("stats.WordCount")) {
                String simple = c.substring(c.lastIndexOf('.') + 1).replace('$', '.');
                return simple + "." + s.getMethodName() + "() line " + s.getLineNumber();
            }
        }
        return "?";
    }

    private static void check(boolean ok, String message) {
        if (!ok)
            throw new AssertionError(message);
    }

    private static void eq(Object expected, Object actual, String what) {
        boolean same = (expected == null) ? actual == null : expected.equals(actual);
        if (!same)
            throw new AssertionError(what + ": expected <" + expected + "> but got <" + actual + ">");
    }

    private static void throwsEx(Class<? extends Throwable> type, Runnable r, String what) {
        try {
            r.run();
        } catch (UnsupportedOperationException e) {
            throw e;
        } catch (Throwable e) {
            if (type.isInstance(e))
                return;
            throw new AssertionError(
                    what + ": expected " + type.getSimpleName() + " but got " + e.getClass().getSimpleName());
        }
        throw new AssertionError(what + ": expected " + type.getSimpleName() + " but nothing was thrown");
    }
}
