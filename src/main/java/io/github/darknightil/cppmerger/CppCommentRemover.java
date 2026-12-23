package io.github.darknightil.cppmerger;

public class CppCommentRemover {

    private enum State {
        NORMAL, STRING, CHARACTER, LINE_COMMENT, BLOCK_COMMENT
    }

    public static String remove(String source) throws MergeException {

        char[] result = source.toCharArray();

        State state = State.NORMAL;
        boolean escaped = false;

        for (int i = 0; i < result.length; i++) {
            char c = result[i];
            char next = i + 1 < result.length ? result[i + 1] : '\0';

            if (c == '\\' && (next == '\n' || next == '\r')) {
                throw new MergeException("Line continuations are unsupported");
            }

            switch (state) {
                case NORMAL -> {
                    if (c == 'R' && next == '"') {
                        throw new MergeException("Raw strings are unsupported");
                    }

                    if (c == '"') {
                        state = State.STRING;
                    } else if (c == '\'') {
                        if (i > 0 && Character.isDigit(result[i - 1]) && Character.isLetterOrDigit(next)) {
                            continue;
                        }

                        state = State.CHARACTER;

                    } else if (c == '/' && (next == '/' || next == '*')) {
                        state = next == '/' ? State.LINE_COMMENT : State.BLOCK_COMMENT;

                        result[i] = ' ';
                        result[++i] = ' ';
                    }
                }

                case STRING, CHARACTER -> {
                    char closing = state == State.STRING ? '"' : '\'';

                    if (c == '\n' || c == '\r') {
                        throw new MergeException("Unterminated literal");
                    }

                    if (escaped) {
                        escaped = false;
                    } else if (c == '\\') {
                        escaped = true;
                    } else if (c == closing) {
                        state = State.NORMAL;
                    }
                }

                case LINE_COMMENT -> {
                    if (c == '\n' || c == '\r') {
                        state = State.NORMAL;
                    } else {
                        result[i] = ' ';
                    }
                }

                case BLOCK_COMMENT -> {
                    result[i] = ' ';

                    if (c == '*' && next == '/') {
                        result[++i] = ' ';
                        state = State.NORMAL;
                    }
                }
            }
        }

        if (state != State.NORMAL && state != State.LINE_COMMENT) {
            throw new MergeException("Unterminated comment or literal");
        }

        return new String(result);
    }
}