package com.nova.backend.tools;

import com.nova.backend.agent.ToolDefinition;
import com.nova.backend.agent.ToolResult;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

/**
 * Calculator tool for NOVA AI Agent.
 *
 * Evaluates basic mathematical expressions safely using a custom recursive descent parser.
 * STRICTLY FORBIDDEN: eval(), ScriptEngine, ProcessBuilder, or arbitrary code execution.
 */
@Component
public class CalculatorTool implements Tool {

    @Override
    public String getName() {
        return "calculator";
    }

    @Override
    public ToolDefinition getDefinition() {
        Map<String, Object> expressionProp = new HashMap<>();
        expressionProp.put("type", "string");
        expressionProp.put("description", "Mathematical expression to evaluate, e.g., '25 * 17', '(100 + 50) / 3', '15%'");

        Map<String, Object> props = new HashMap<>();
        props.put("expression", expressionProp);

        Map<String, Object> parameters = new HashMap<>();
        parameters.put("type", "object");
        parameters.put("properties", props);
        parameters.put("required", new String[]{"expression"});

        return new ToolDefinition(
                getName(),
                "Performs safe mathematical calculations (+, -, *, /, %, parentheses, decimals).",
                parameters
        );
    }

    @Override
    public ToolResult execute(Map<String, Object> arguments) {
        if (arguments == null || !arguments.containsKey("expression")) {
            return ToolResult.error(getName(), "Missing required parameter 'expression'");
        }

        Object exprObj = arguments.get("expression");
        if (exprObj == null || exprObj.toString().trim().isEmpty()) {
            return ToolResult.error(getName(), "Expression cannot be empty");
        }

        String expression = exprObj.toString().trim();

        try {
            double result = evaluate(expression);

            // Format cleanly (e.g. 42.0 -> "42", 42.5 -> "42.5")
            String formattedResult;
            if (result == (long) result) {
                formattedResult = String.valueOf((long) result);
            } else {
                formattedResult = String.valueOf(result);
            }

            return ToolResult.ok(getName(), formattedResult);

        } catch (ArithmeticException e) {
            return ToolResult.error(getName(), "Error: " + e.getMessage());
        } catch (IllegalArgumentException e) {
            return ToolResult.error(getName(), "Invalid expression: " + e.getMessage());
        } catch (Exception e) {
            return ToolResult.error(getName(), "Failed to evaluate expression: " + e.getMessage());
        }
    }

    /**
     * Safe mathematical parser implementing a recursive descent parser.
     * Grammars:
     *   expression = term { ('+' | '-') term }
     *   term       = factor { ('*' | '/' | '%') factor }
     *   factor     = [ '+' | '-' ] ( number | '(' expression ')' ) [ '%' ]
     */
    public static double evaluate(String expression) {
        if (expression == null || expression.isBlank()) {
            throw new IllegalArgumentException("Expression is empty");
        }

        // Sanitize: allow only numbers, basic operators, spaces, parentheses, dot, and percent
        for (int i = 0; i < expression.length(); i++) {
            char c = expression.charAt(i);
            if (!Character.isDigit(c) && c != '+' && c != '-' && c != '*' && c != '/' && c != '%' && c != '(' && c != ')' && c != '.' && !Character.isWhitespace(c)) {
                throw new IllegalArgumentException("Unsupported character '" + c + "' in expression");
            }
        }

        Parser parser = new Parser(expression);
        double result = parser.parseExpression();

        if (parser.pos < parser.str.length()) {
            throw new IllegalArgumentException("Unexpected character at end of expression");
        }

        return result;
    }

    private static class Parser {
        private final String str;
        private int pos = 0;

        public Parser(String str) {
            this.str = str;
        }

        private void skipWhitespace() {
            while (pos < str.length() && Character.isWhitespace(str.charAt(pos))) {
                pos++;
            }
        }

        public double parseExpression() {
            skipWhitespace();
            double result = parseTerm();
            while (true) {
                skipWhitespace();
                if (pos >= str.length()) break;
                char op = str.charAt(pos);
                if (op != '+' && op != '-') break;
                pos++;
                double nextTerm = parseTerm();
                if (op == '+') result += nextTerm;
                else result -= nextTerm;
            }
            return result;
        }

        private double parseTerm() {
            skipWhitespace();
            double result = parseFactor();
            while (true) {
                skipWhitespace();
                if (pos >= str.length()) break;
                char op = str.charAt(pos);
                if (op != '*' && op != '/' && op != '%') break;
                pos++;
                double nextFactor = parseFactor();
                if (op == '*') {
                    result *= nextFactor;
                } else if (op == '/') {
                    if (nextFactor == 0) {
                        throw new ArithmeticException("Division by zero");
                    }
                    result /= nextFactor;
                } else { // '%'
                    if (nextFactor == 0) {
                        throw new ArithmeticException("Modulo by zero");
                    }
                    result %= nextFactor;
                }
            }
            return result;
        }

        private double parseFactor() {
            skipWhitespace();
            if (pos >= str.length()) {
                throw new IllegalArgumentException("Unexpected end of expression");
            }

            int startPos = pos;
            char ch = str.charAt(pos);

            // Handle unary + / -
            if (ch == '+' || ch == '-') {
                pos++;
                skipWhitespace();
                double factor = parseFactor();
                return (ch == '-') ? -factor : factor;
            }

            double result;

            if (ch == '(') {
                pos++; // consume '('
                result = parseExpression();
                skipWhitespace();
                if (pos >= str.length() || str.charAt(pos) != ')') {
                    throw new IllegalArgumentException("Missing closing parenthesis ')'");
                }
                pos++; // consume ')'
            } else if (Character.isDigit(ch) || ch == '.') {
                while (pos < str.length() && (Character.isDigit(str.charAt(pos)) || str.charAt(pos) == '.')) {
                    pos++;
                }
                String numStr = str.substring(startPos, pos);
                try {
                    result = Double.parseDouble(numStr);
                } catch (NumberFormatException e) {
                    throw new IllegalArgumentException("Invalid number format: " + numStr);
                }
            } else {
                throw new IllegalArgumentException("Unexpected character '" + ch + "'");
            }

            // Optional trailing percent '%'
            skipWhitespace();
            if (pos < str.length() && str.charAt(pos) == '%') {
                pos++;
                result /= 100.0;
            }

            return result;
        }
    }
}
