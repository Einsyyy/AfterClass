package com.afterclass;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/** Year 1 demo map. Lesson text is short on purpose; the screen shows it in sections. */
public final class AcademicCatalog {

    public static final String YEAR = "Year 1";
    public static final String SEMESTER = "Semester 1";
    public static final String EXAM_ID = "exam.year1";

    public static final int LESSON_SIZE = 10;
    public static final int EXAM_SIZE = 10;
    public static final int LESSON_PASS = 6;
    public static final int EXAM_PASS = 7;

    public static final int PASS_XP = 20;
    public static final int PASS_COINS = 5;
    public static final int PERFECT_XP = 15;
    public static final int PERFECT_COINS = 5;
    public static final int SUBJECT_XP = 30;
    public static final int SUBJECT_COINS = 10;
    public static final int EXAM_PASS_XP = 50;
    public static final int EXAM_PASS_COINS = 15;
    public static final int EXAM_PERFECT_XP = 25;
    public static final int EXAM_PERFECT_COINS = 10;

    public record Lesson(
            String id,
            String subjectId,
            String title,
            String explanation,
            String example,
            List<String> takeaways,
            QuestionBank.Subject bank,
            Difficulty difficulty) {
    }

    public record SubjectTrack(String id, String label, List<Lesson> lessons) {
    }

    private static final List<SubjectTrack> SUBJECTS = List.of(
            track("mathematics", "Mathematics",
                    lesson("math.l1", "mathematics", "Adding whole numbers",
                            "Add the ones first, then the tens. Carry when a column is 10 or more.",
                            "27 + 15. Ones: 7 + 5 = 12, write 2 and carry 1. Tens: 2 + 1 + 1 = 4. The sum is 42.",
                            List.of("Start at the ones place.", "Carry the extra ten.", "Check by adding the other way."),
                            QuestionBank.Subject.MATHEMATICS, Difficulty.EASY),
                    lesson("math.l2", "mathematics", "Subtract and multiply",
                            "Subtract from the ones place. Regroup if you need a larger digit. Multiply by repeating equal groups.",
                            "40 − 16. Tens become 3, ones become 10. 10 − 6 = 4, so the answer is 24. 4 × 3 is three groups of 4, which is 12.",
                            List.of("Regroup when the top digit is smaller.", "Multiplication is equal groups.", "A quick check is to add the groups."),
                            QuestionBank.Subject.MATHEMATICS, Difficulty.MODERATE)),
            track("science", "Science",
                    lesson("science.l1", "science", "Living things",
                            "Living things grow, need food or energy, and respond to what is around them.",
                            "A plant grows toward light and needs water. A rock does neither, so the rock is not alive.",
                            List.of("Living things grow.", "They need energy.", "They respond to their surroundings."),
                            QuestionBank.Subject.SCIENCE, Difficulty.EASY),
                    lesson("science.l2", "science", "States of matter",
                            "Matter can be a solid, a liquid, or a gas. Heating or cooling can change the state.",
                            "Ice is solid water. It melts into liquid. The liquid boils into water vapor, a gas.",
                            List.of("Solids keep their shape.", "Liquids flow.", "Gases spread out to fill space."),
                            QuestionBank.Subject.SCIENCE, Difficulty.MODERATE)),
            track("english", "English",
                    lesson("english.l1", "english", "Nouns",
                            "A noun names a person, a place, a thing, or an idea.",
                            "In \"Maya reads in the library,\" Maya and library are nouns.",
                            List.of("Nouns name people and places.", "They also name things and ideas.", "A sentence needs at least one noun."),
                            QuestionBank.Subject.ENGLISH, Difficulty.EASY),
                    lesson("english.l2", "english", "Verbs",
                            "A verb tells what someone does or what something is.",
                            "In \"The bell rings,\" rings is the verb. In \"The room is quiet,\" is is the verb.",
                            List.of("Verbs show action.", "Some verbs show a state, like is or are.", "Every sentence needs a verb."),
                            QuestionBank.Subject.ENGLISH, Difficulty.MODERATE)));

    private AcademicCatalog() {
    }

    public static List<SubjectTrack> subjects() {
        return SUBJECTS;
    }

    public static List<Lesson> lessons() {
        List<Lesson> all = new ArrayList<>();
        for (SubjectTrack subject : SUBJECTS) {
            all.addAll(subject.lessons());
        }
        return List.copyOf(all);
    }

    public static Lesson lesson(String id) {
        for (Lesson lesson : lessons()) {
            if (lesson.id().equals(id)) {
                return lesson;
            }
        }
        return null;
    }

    public static SubjectTrack subject(String id) {
        for (SubjectTrack subject : SUBJECTS) {
            if (subject.id().equals(id)) {
                return subject;
            }
        }
        return null;
    }

    public static boolean isExam(String activityId) {
        return EXAM_ID.equals(activityId);
    }

    /** The other lesson in the same subject, used to unlock lesson 2. */
    public static Lesson previous(Lesson lesson) {
        SubjectTrack subject = subject(lesson.subjectId());
        if (subject == null) {
            return null;
        }
        Lesson prior = null;
        for (Lesson candidate : subject.lessons()) {
            if (candidate.id().equals(lesson.id())) {
                return prior;
            }
            prior = candidate;
        }
        return null;
    }

    public static Lesson next(Lesson lesson) {
        SubjectTrack subject = subject(lesson.subjectId());
        if (subject == null) {
            return null;
        }
        boolean found = false;
        for (Lesson candidate : subject.lessons()) {
            if (found) {
                return candidate;
            }
            if (candidate.id().equals(lesson.id())) {
                found = true;
            }
        }
        return null;
    }

    /** 0–2 correct is 0 stars. 3, 4, and 5 correct keep that many stars. */
    public static int stars(int correct) {
        if (correct < LESSON_PASS) {
            return 0;
        }
        return Math.min(LESSON_SIZE, correct);
    }

    public static boolean lessonPassed(int correct) {
        return correct >= LESSON_PASS;
    }

    public static boolean lessonPerfect(int correct) {
        return correct >= LESSON_SIZE;
    }

    public static boolean examPassed(int correct) {
        return correct >= EXAM_PASS;
    }

    public static boolean examPerfect(int correct) {
        return correct >= EXAM_SIZE;
    }

    /** Below 7 is no mark. 7 or 8 is three marks, 9 is four, and 10 is five. */
    public static int examStars(int correct) {
        if (correct >= EXAM_SIZE) {
            return 5;
        }
        if (correct == EXAM_SIZE - 1) {
            return 4;
        }
        if (correct >= EXAM_PASS) {
            return 3;
        }
        return 0;
    }

    public static String passRewardKey(String activityId) {
        return activityId + ".pass";
    }

    public static String perfectRewardKey(String activityId) {
        return activityId + ".perfect";
    }

    public static String subjectRewardKey(String subjectId) {
        return "subject." + subjectId;
    }

    public static List<Question> questionsFor(String activityId) throws IOException {
        if (isExam(activityId)) {
            return examQuestions();
        }
        Lesson lesson = lesson(activityId);
        if (lesson == null) {
            throw new IOException("Unknown lesson: " + activityId);
        }
        return slice(QuestionBank.load(lesson.bank(), lesson.difficulty()), LESSON_SIZE, lesson.title());
    }

    public static List<Question> examQuestions() throws IOException {
        List<Question> exam = new ArrayList<>();
        exam.addAll(slice(QuestionBank.load(QuestionBank.Subject.MATHEMATICS, Difficulty.DIFFICULT), 4, "Mathematics"));
        exam.addAll(slice(QuestionBank.load(QuestionBank.Subject.SCIENCE, Difficulty.DIFFICULT), 3, "Science"));
        exam.addAll(slice(QuestionBank.load(QuestionBank.Subject.ENGLISH, Difficulty.DIFFICULT), 3, "English"));
        return List.copyOf(exam);
    }

    public static String examIntro() {
        return "Ten questions from Mathematics, Science, and English. "
                + "Score at least 7 to pass. You can take it after every lesson is passed.";
    }

    private static List<Question> slice(List<Question> source, int count, String label) throws IOException {
        if (source.size() < count) {
            throw new IOException(label + " needs " + count + " questions, found " + source.size());
        }
        return List.copyOf(source.subList(0, count));
    }

    private static SubjectTrack track(String id, String label, Lesson first, Lesson second) {
        return new SubjectTrack(id, label, List.of(first, second));
    }

    private static Lesson lesson(
            String id,
            String subjectId,
            String title,
            String explanation,
            String example,
            List<String> takeaways,
            QuestionBank.Subject bank,
            Difficulty difficulty) {
        return new Lesson(id, subjectId, title, explanation, example, List.copyOf(takeaways), bank, difficulty);
    }
}
