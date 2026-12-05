abstract class Question {
    final int id;
    final String prompt;
    final String answer;

    Question(int id, String prompt, String answer) {
        this.id = id;
        this.prompt = prompt;
        this.answer = answer;
    }

    static String checked(String input) throws InvalidAnswerException {
        if (input == null || input.isBlank()) throw new InvalidAnswerException("Answer cannot be empty.");
        return input.strip().replaceAll("\\s+", " ");
    }

    abstract boolean matches(String input) throws InvalidAnswerException;
}

class ChoiceQuestion extends Question {
    final String[] options;

    ChoiceQuestion(int id, String prompt, String answer, String[] options) {
        super(id, prompt, answer);
        this.options = options;
    }

    boolean matches(String input) throws InvalidAnswerException {
        String value = checked(input);
        for (String option : options) if (option.equalsIgnoreCase(value)) return answer.equalsIgnoreCase(value);
        throw new InvalidAnswerException("Choose one of the listed answers.");
    }
}

class RecallQuestion extends Question {
    RecallQuestion(int id, String prompt, String answer) {
        super(id, prompt, answer);
    }

    boolean matches(String input) throws InvalidAnswerException {
        return checked(answer).equalsIgnoreCase(checked(input));
    }
}
