package gui;

import java.awt.Color;
import java.awt.Font;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Lightweight, fast per-line syntax tokenizer for code editing in TextCanvas.
 * Supports multi-line block comments and docstrings via line-end state
 * tracking.
 */
final class SyntaxHighlighter {
    enum Language {
        PLAIN("Plain Text"),
        JAVA("Java"),
        PYTHON("Python"),
        C_CPP("C / C++"),
        JS_TS("JavaScript / TypeScript"),
        JSON("JSON"),
        MARKUP("HTML / XML");

        private final String displayName;

        Language(String displayName) {
            this.displayName = displayName;
        }

        String displayName() {
            return displayName;
        }

        static Language fromFileName(String name) {
            if (name == null) {
                return PLAIN;
            }
            String lower = name.toLowerCase();
            if (lower.endsWith(".java"))
                return JAVA;
            if (lower.endsWith(".py") || lower.endsWith(".pyw"))
                return PYTHON;
            if (lower.endsWith(".c") || lower.endsWith(".h") || lower.endsWith(".cpp")
                    || lower.endsWith(".hpp") || lower.endsWith(".cc") || lower.endsWith(".cxx"))
                return C_CPP;
            if (lower.endsWith(".js") || lower.endsWith(".jsx") || lower.endsWith(".ts")
                    || lower.endsWith(".tsx") || lower.endsWith(".mjs"))
                return JS_TS;
            if (lower.endsWith(".json"))
                return JSON;
            if (lower.endsWith(".html") || lower.endsWith(".htm") || lower.endsWith(".xml")
                    || lower.endsWith(".svg"))
                return MARKUP;
            return PLAIN;
        }
    }

    enum TokenType {
        PLAIN,
        KEYWORD,
        TYPE,
        FUNCTION,
        STRING,
        COMMENT,
        NUMBER,
        CONSTANT,
        ANNOTATION,
        OPERATOR,
        PROPERTY
    }

    static final int STATE_NORMAL = 0;
    static final int STATE_BLOCK_COMMENT = 1; // /* ... */ or <!-- ... -->
    static final int STATE_PY_TRIPLE_DOUBLE = 2; // """ ... """
    static final int STATE_PY_TRIPLE_SINGLE = 3; // ''' ... '''

    static final class Token {
        final int start;
        final int end;
        final TokenType type;

        Token(int start, int end, TokenType type) {
            this.start = start;
            this.end = end;
            this.type = type;
        }
    }

    static final class LineResult {
        final List<Token> tokens;
        final int endState;

        LineResult(List<Token> tokens, int endState) {
            this.tokens = tokens;
            this.endState = endState;
        }
    }

    private static final Set<String> JAVA_KEYWORDS = set(
            "abstract", "assert", "break", "case", "catch", "class", "const", "continue",
            "default", "do", "else", "enum", "extends", "final", "finally", "for", "goto",
            "if", "implements", "import", "instanceof", "interface", "native", "new",
            "package", "private", "protected", "public", "record", "return", "sealed",
            "static", "strictfp", "super", "switch", "synchronized", "this", "throw",
            "throws", "transient", "try", "var", "volatile", "while", "yield", "permits");

    private static final Set<String> JAVA_TYPES = set(
            "boolean", "byte", "char", "double", "float", "int", "long", "short", "void",
            "String", "Object", "Integer", "Long", "Double", "Boolean", "List", "Map", "Set");

    private static final Set<String> JAVA_CONSTANTS = set("true", "false", "null");

    private static final Set<String> PYTHON_KEYWORDS = set(
            "and", "as", "assert", "async", "await", "break", "class", "continue", "def",
            "del", "elif", "else", "except", "finally", "for", "from", "global", "if",
            "import", "in", "is", "lambda", "nonlocal", "not", "or", "pass", "raise",
            "return", "try", "while", "with", "yield", "match", "case");

    private static final Set<String> PYTHON_TYPES = set(
            "self", "cls", "int", "float", "str", "bool", "list", "dict", "set", "tuple",
            "print", "len", "range", "Exception");

    private static final Set<String> PYTHON_CONSTANTS = set("True", "False", "None");

    private static final Set<String> C_KEYWORDS = set(
            "alignas", "alignof", "and", "asm", "auto", "break", "case", "catch", "class",
            "concept", "const", "consteval", "constexpr", "constinit", "continue", "co_await",
            "co_return", "co_yield", "decltype", "default", "delete", "do", "else", "enum",
            "explicit", "export", "extern", "for", "friend", "goto", "if", "inline",
            "mutable", "namespace", "new", "noexcept", "not", "operator", "or",
            "private", "protected", "public", "register", "reinterpret_cast", "requires",
            "return", "sizeof", "static", "static_assert", "static_cast", "struct", "switch",
            "template", "this", "throw", "try", "typedef", "typeid", "typename", "union",
            "using", "virtual", "volatile", "while");

    private static final Set<String> C_TYPES = set(
            "bool", "char", "char8_t", "char16_t", "char32_t", "double", "float", "int",
            "long", "short", "signed", "unsigned", "void", "wchar_t", "size_t", "uint8_t",
            "uint16_t", "uint32_t", "uint64_t", "int32_t", "int64_t", "std", "string", "vector");

    private static final Set<String> C_CONSTANTS = set("true", "false", "NULL", "nullptr");

    private static final Set<String> JS_KEYWORDS = set(
            "async", "await", "break", "case", "catch", "class", "const", "continue",
            "debugger", "default", "delete", "do", "else", "enum", "export", "extends",
            "finally", "for", "from", "function", "if", "implements", "import", "in",
            "instanceof", "interface", "let", "new", "of", "package", "private",
            "protected", "public", "return", "static", "super", "switch", "this",
            "throw", "try", "type", "typeof", "var", "void", "while", "with", "yield");

    private static final Set<String> JS_TYPES = set(
            "number", "string", "boolean", "object", "symbol", "bigint", "any", "unknown",
            "never", "Array", "Object", "Promise", "Map", "Set", "console", "Math", "JSON");

    private static final Set<String> JS_CONSTANTS = set("true", "false", "null", "undefined", "NaN", "Infinity");

    private static final Set<String> JSON_CONSTANTS = set("true", "false", "null");

    private static Set<String> set(String... items) {
        return new HashSet<>(Arrays.asList(items));
    }

    private SyntaxHighlighter() {
    }

    static Color colorFor(TokenType type, Theme theme) {
        switch (type) {
            case KEYWORD:
                return theme.synKeyword();
            case TYPE:
                return theme.synType();
            case FUNCTION:
                return theme.synFunction();
            case STRING:
                return theme.synString();
            case COMMENT:
                return theme.synComment();
            case NUMBER:
            case CONSTANT:
                return theme.synNumber();
            case ANNOTATION:
                return theme.synAnnotation();
            case OPERATOR:
                return theme.synOperator();
            case PROPERTY:
                return theme.synProperty();
            default:
                return theme.text();
        }
    }

    static int fontStyleFor(TokenType type) {
        return type == TokenType.COMMENT ? Font.ITALIC : Font.PLAIN;
    }

    static LineResult tokenize(String line, Language lang, int startState) {
        List<Token> tokens = new ArrayList<>();
        int n = line.length();
        if (lang == Language.PLAIN || n == 0) {
            if (n > 0) {
                tokens.add(new Token(0, n, TokenType.PLAIN));
            }
            return new LineResult(tokens, STATE_NORMAL);
        }

        if (lang == Language.MARKUP) {
            return tokenizeMarkup(line, startState);
        }

        int i = 0;
        int state = startState;

        if (state == STATE_BLOCK_COMMENT) {
            int close = line.indexOf("*/");
            if (close < 0) {
                tokens.add(new Token(0, n, TokenType.COMMENT));
                return new LineResult(tokens, STATE_BLOCK_COMMENT);
            }
            tokens.add(new Token(0, close + 2, TokenType.COMMENT));
            i = close + 2;
            state = STATE_NORMAL;
        } else if (state == STATE_PY_TRIPLE_DOUBLE || state == STATE_PY_TRIPLE_SINGLE) {
            String delim = state == STATE_PY_TRIPLE_DOUBLE ? "\"\"\"" : "'''";
            int close = line.indexOf(delim);
            if (close < 0) {
                tokens.add(new Token(0, n, TokenType.STRING));
                return new LineResult(tokens, state);
            }
            tokens.add(new Token(0, close + 3, TokenType.STRING));
            i = close + 3;
            state = STATE_NORMAL;
        }

        boolean afterDot = false;

        while (i < n) {
            char c = line.charAt(i);

            if (Character.isWhitespace(c)) {
                int start = i;
                while (i < n && Character.isWhitespace(line.charAt(i)))
                    i++;
                tokens.add(new Token(start, i, TokenType.PLAIN));
                continue;
            }

            if (lang == Language.PYTHON && c == '#') {
                tokens.add(new Token(i, n, TokenType.COMMENT));
                break;
            }
            if (lang == Language.C_CPP && c == '#' && isLineLeading(line, i)) {
                tokens.add(new Token(i, n, TokenType.ANNOTATION));
                break;
            }
            if (lang != Language.PYTHON && lang != Language.JSON && c == '/' && i + 1 < n) {
                char next = line.charAt(i + 1);
                if (next == '/') {
                    tokens.add(new Token(i, n, TokenType.COMMENT));
                    break;
                }
                if (next == '*') {
                    int close = line.indexOf("*/", i + 2);
                    if (close < 0) {
                        tokens.add(new Token(i, n, TokenType.COMMENT));
                        return new LineResult(tokens, STATE_BLOCK_COMMENT);
                    }
                    tokens.add(new Token(i, close + 2, TokenType.COMMENT));
                    i = close + 2;
                    afterDot = false;
                    continue;
                }
            }

            if (lang == Language.PYTHON && (c == '"' || c == '\'') && i + 2 < n
                    && line.charAt(i + 1) == c && line.charAt(i + 2) == c) {
                String delim = c == '"' ? "\"\"\"" : "'''";
                int close = line.indexOf(delim, i + 3);
                if (close < 0) {
                    tokens.add(new Token(i, n, TokenType.STRING));
                    return new LineResult(tokens, c == '"' ? STATE_PY_TRIPLE_DOUBLE : STATE_PY_TRIPLE_SINGLE);
                }
                tokens.add(new Token(i, close + 3, TokenType.STRING));
                i = close + 3;
                afterDot = false;
                continue;
            }

            if (c == '"' || c == '\'' || (lang == Language.JS_TS && c == '`')) {
                int start = i++;
                while (i < n) {
                    char sc = line.charAt(i++);
                    if (sc == '\\' && i < n) {
                        i++;
                    } else if (sc == c) {
                        break;
                    }
                }
                TokenType strType = (lang == Language.JSON && nextNonSpace(line, i) == ':')
                        ? TokenType.PROPERTY
                        : TokenType.STRING;
                tokens.add(new Token(start, i, strType));
                afterDot = false;
                continue;
            }

            if ((lang == Language.JAVA || lang == Language.PYTHON || lang == Language.JS_TS) && c == '@') {
                int start = i++;
                while (i < n && (Character.isLetterOrDigit(line.charAt(i)) || line.charAt(i) == '_'
                        || line.charAt(i) == '.')) {
                    i++;
                }
                tokens.add(new Token(start, i, TokenType.ANNOTATION));
                afterDot = false;
                continue;
            }

            if (Character.isDigit(c) || (c == '.' && i + 1 < n && Character.isDigit(line.charAt(i + 1)))) {
                int start = i;
                while (i < n && isNumberChar(line.charAt(i))) {
                    i++;
                }
                tokens.add(new Token(start, i, TokenType.NUMBER));
                afterDot = false;
                continue;
            }

            if (Character.isLetter(c) || c == '_' || c == '$') {
                int start = i;
                while (i < n && (Character.isLetterOrDigit(line.charAt(i)) || line.charAt(i) == '_'
                        || line.charAt(i) == '$')) {
                    i++;
                }
                String word = line.substring(start, i);
                boolean isCall = nextNonSpace(line, i) == '(';
                tokens.add(new Token(start, i, classifyWord(word, lang, isCall, afterDot)));
                afterDot = false;
                continue;
            }

            if (isOperatorChar(c)) {
                int start = i++;
                while (i < n && isOperatorChar(line.charAt(i)) && !(line.charAt(i) == '/' && i + 1 < n
                        && (line.charAt(i + 1) == '/' || line.charAt(i + 1) == '*'))) {
                    i++;
                }
                tokens.add(new Token(start, i, TokenType.OPERATOR));
                afterDot = false;
                continue;
            }

            afterDot = (c == '.');
            tokens.add(new Token(i, i + 1, TokenType.PLAIN));
            i++;
        }

        return new LineResult(tokens, STATE_NORMAL);
    }

    private static char nextNonSpace(String line, int idx) {
        for (int k = idx; k < line.length(); k++) {
            char c = line.charAt(k);
            if (!Character.isWhitespace(c)) {
                return c;
            }
        }
        return 0;
    }

    private static boolean isOperatorChar(char c) {
        return c == '+' || c == '-' || c == '*' || c == '/' || c == '%' || c == '='
                || c == '!' || c == '<' || c == '>' || c == '&' || c == '|' || c == '^'
                || c == '~' || c == '?' || c == ':';
    }

    private static LineResult tokenizeMarkup(String line, int startState) {
        List<Token> tokens = new ArrayList<>();
        int n = line.length();
        int i = 0;
        if (startState == STATE_BLOCK_COMMENT) {
            int close = line.indexOf("-->");
            if (close < 0) {
                tokens.add(new Token(0, n, TokenType.COMMENT));
                return new LineResult(tokens, STATE_BLOCK_COMMENT);
            }
            tokens.add(new Token(0, close + 3, TokenType.COMMENT));
            i = close + 3;
        }
        while (i < n) {
            char c = line.charAt(i);
            if (c == '<') {
                if (line.startsWith("<!--", i)) {
                    int close = line.indexOf("-->", i + 4);
                    if (close < 0) {
                        tokens.add(new Token(i, n, TokenType.COMMENT));
                        return new LineResult(tokens, STATE_BLOCK_COMMENT);
                    }
                    tokens.add(new Token(i, close + 3, TokenType.COMMENT));
                    i = close + 3;
                    continue;
                }
                int start = i++;
                while (i < n && (Character.isLetterOrDigit(line.charAt(i)) || line.charAt(i) == '/'
                        || line.charAt(i) == '!' || line.charAt(i) == '-')) {
                    i++;
                }
                tokens.add(new Token(start, i, TokenType.KEYWORD));
                while (i < n && line.charAt(i) != '>') {
                    char tc = line.charAt(i);
                    if (tc == '"' || tc == '\'') {
                        int sStart = i++;
                        while (i < n && line.charAt(i++) != tc) {
                            // scan string
                        }
                        tokens.add(new Token(sStart, i, TokenType.STRING));
                    } else if (Character.isLetter(tc)) {
                        int aStart = i;
                        while (i < n && (Character.isLetterOrDigit(line.charAt(i)) || line.charAt(i) == '-'
                                || line.charAt(i) == ':')) {
                            i++;
                        }
                        tokens.add(new Token(aStart, i, TokenType.TYPE));
                    } else {
                        int pStart = i++;
                        tokens.add(new Token(pStart, i, TokenType.OPERATOR));
                    }
                }
                if (i < n && line.charAt(i) == '>') {
                    tokens.add(new Token(i, i + 1, TokenType.KEYWORD));
                    i++;
                }
            } else {
                int start = i;
                while (i < n && line.charAt(i) != '<') {
                    i++;
                }
                tokens.add(new Token(start, i, TokenType.PLAIN));
            }
        }
        return new LineResult(tokens, STATE_NORMAL);
    }

    private static boolean isLineLeading(String line, int pos) {
        for (int k = 0; k < pos; k++) {
            if (!Character.isWhitespace(line.charAt(k))) {
                return false;
            }
        }
        return true;
    }

    private static boolean isNumberChar(char c) {
        return Character.isLetterOrDigit(c) || c == '.' || c == '_';
    }

    private static boolean isAllCapsConstant(String word) {
        if (word.length() < 2)
            return false;
        boolean hasLetter = false;
        for (int i = 0; i < word.length(); i++) {
            char c = word.charAt(i);
            if (Character.isLetter(c)) {
                if (!Character.isUpperCase(c))
                    return false;
                hasLetter = true;
            } else if (!Character.isDigit(c) && c != '_') {
                return false;
            }
        }
        return hasLetter;
    }

    private static TokenType classifyWord(String word, Language lang, boolean isCall, boolean afterDot) {
        switch (lang) {
            case JAVA:
                if (JAVA_KEYWORDS.contains(word))
                    return TokenType.KEYWORD;
                if (JAVA_CONSTANTS.contains(word) || isAllCapsConstant(word))
                    return TokenType.CONSTANT;
                if (JAVA_TYPES.contains(word) || (!word.isEmpty() && Character.isUpperCase(word.charAt(0)))) {
                    return TokenType.TYPE;
                }
                if (isCall)
                    return TokenType.FUNCTION;
                if (afterDot)
                    return TokenType.PROPERTY;
                return TokenType.PLAIN;
            case PYTHON:
                if (PYTHON_KEYWORDS.contains(word))
                    return TokenType.KEYWORD;
                if (PYTHON_CONSTANTS.contains(word) || isAllCapsConstant(word))
                    return TokenType.CONSTANT;
                if (PYTHON_TYPES.contains(word) || (!word.isEmpty() && Character.isUpperCase(word.charAt(0)))) {
                    return TokenType.TYPE;
                }
                if (isCall)
                    return TokenType.FUNCTION;
                if (afterDot)
                    return TokenType.PROPERTY;
                return TokenType.PLAIN;
            case C_CPP:
                if (C_KEYWORDS.contains(word))
                    return TokenType.KEYWORD;
                if (C_CONSTANTS.contains(word) || isAllCapsConstant(word))
                    return TokenType.CONSTANT;
                if (C_TYPES.contains(word))
                    return TokenType.TYPE;
                if (isCall)
                    return TokenType.FUNCTION;
                if (afterDot)
                    return TokenType.PROPERTY;
                return TokenType.PLAIN;
            case JS_TS:
                if (JS_KEYWORDS.contains(word))
                    return TokenType.KEYWORD;
                if (JS_CONSTANTS.contains(word) || isAllCapsConstant(word))
                    return TokenType.CONSTANT;
                if (JS_TYPES.contains(word) || (!word.isEmpty() && Character.isUpperCase(word.charAt(0)))) {
                    return TokenType.TYPE;
                }
                if (isCall)
                    return TokenType.FUNCTION;
                if (afterDot)
                    return TokenType.PROPERTY;
                return TokenType.PLAIN;
            case JSON:
                if (JSON_CONSTANTS.contains(word))
                    return TokenType.CONSTANT;
                return TokenType.PLAIN;
            default:
                return TokenType.PLAIN;
        }
    }

    /**
     * Heuristic language detection from pasted or untitled code content.
     */
    static Language detectFromContent(String text) {
        if (text == null) {
            return Language.PLAIN;
        }
        String trimmed = text.trim();
        if (trimmed.length() < 8) {
            return Language.PLAIN;
        }

        // Markup (HTML / XML)
        String lower = trimmed.toLowerCase();
        if (lower.startsWith("<!doctype html") || lower.startsWith("<html") || lower.startsWith("<?xml")
                || (trimmed.startsWith("<") && trimmed.endsWith(">") && trimmed.contains("</"))) {
            return Language.MARKUP;
        }

        // JSON
        if ((trimmed.startsWith("{") && trimmed.endsWith("}") || trimmed.startsWith("[") && trimmed.endsWith("]"))
                && trimmed.contains("\"") && trimmed.contains(":") && !trimmed.contains(";")) {
            return Language.JSON;
        }

        int javaScore = 0, pyScore = 0, cScore = 0, jsScore = 0;

        // Java signals
        if (text.contains("public class ") || text.contains("private class "))
            javaScore += 4;
        if (text.contains("public static void main"))
            javaScore += 5;
        if (text.contains("System.out.print"))
            javaScore += 4;
        if (text.contains("import java."))
            javaScore += 5;
        if (text.contains("package ") && text.contains(";"))
            javaScore += 3;
        if (text.contains("@Override"))
            javaScore += 4;
        if (text.contains("implements ") || text.contains("extends "))
            javaScore += 2;

        // Python signals
        if (text.contains("def ") && text.contains(":"))
            pyScore += 4;
        if (text.contains("elif "))
            pyScore += 4;
        if (text.contains("if __name__ =="))
            pyScore += 5;
        if (text.contains("from ") && text.contains(" import "))
            pyScore += 4;
        if (text.contains("print(") && !text.contains(";"))
            pyScore += 2;
        if (text.contains("self.") || text.contains("(self"))
            pyScore += 3;
        if (text.contains("import ") && !text.contains(";"))
            pyScore += 2;

        // C / C++ signals
        if (text.contains("#include <") || text.contains("#include \""))
            cScore += 5;
        if (text.contains("std::") || text.contains("cout <<") || text.contains("cin >>"))
            cScore += 4;
        if (text.contains("int main("))
            cScore += 4;
        if (text.contains("printf(") || text.contains("malloc("))
            cScore += 3;
        if (text.contains("nullptr") || text.contains("->"))
            cScore += 2;

        // JS / TS signals
        if (text.contains("console.log("))
            jsScore += 4;
        if (text.contains("function ") && text.contains("{"))
            jsScore += 3;
        if (text.contains(" => ") || text.contains("=>{"))
            jsScore += 3;
        if ((text.contains("const ") || text.contains("let ")) && (text.contains("=") || text.contains(";")))
            jsScore += 3;
        if (text.contains("export default") || text.contains("export const")
                || text.contains("import ") && text.contains(" from "))
            jsScore += 4;

        int best = Math.max(Math.max(javaScore, pyScore), Math.max(cScore, jsScore));
        if (best < 4) {
            return Language.PLAIN;
        }
        if (best == javaScore)
            return Language.JAVA;
        if (best == pyScore)
            return Language.PYTHON;
        if (best == cScore)
            return Language.C_CPP;
        return Language.JS_TS;
    }
}
