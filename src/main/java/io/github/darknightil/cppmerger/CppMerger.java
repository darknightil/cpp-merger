package io.github.darknightil.cppmerger;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;

/**
 * Merges C++ source files and their local dependencies.
 */
public class CppMerger {

    private final Set<Path> active = new HashSet<>();
    private final Set<Path> includedOnce = new HashSet<>();
    private final StringBuilder result = new StringBuilder();

    /**
     * Merges the specified file and its local dependencies.
     *
     * @param file path to the main source file
     * @return merged source code
     * @throws IOException    if a file cannot be accessed
     * @throws MergeException if merging fails
     */
    public String merge(Path file) throws IOException, MergeException {
        active.clear();
        includedOnce.clear();
        result.setLength(0);

        dfs(file);

        return result.toString();
    }

    /**
     * Recursively processes local dependencies using DFS.
     *
     * @param file path to the current file
     * @throws IOException    if a file cannot be accessed
     * @throws MergeException if an unsupported dependency is found
     */
    private void dfs(Path file) throws IOException, MergeException {
        file = file.toRealPath();

        if (includedOnce.contains(file)) {
            return;
        }

        if (!active.add(file)) {
            throw new MergeException("Cyclic dependency: " + file);
        }

        try {
            String source = Files.readString(file);
            String code = CppCommentRemover.remove(source);

            int depth = 0;

            for (String line : code.lines().toList()) {
                String text = line.strip();

                if (!text.startsWith("#")) {
                    result.append(line).append('\n');
                    continue;
                }

                text = text.substring(1).stripLeading();

                int pos = 0;

                while (pos < text.length() && Character.isJavaIdentifierPart(text.charAt(pos))) {
                    pos++;
                }

                String name = text.substring(0, pos);
                String arg = text.substring(pos).strip();

                switch (name) {
                    case "if", "ifdef", "ifndef" -> depth++;

                    case "endif" -> {
                        if (depth == 0) {
                            throw new MergeException("Unexpected #endif in " + file);
                        }

                        depth--;
                    }

                    case "pragma" -> {
                        if (arg.equals("once")) {
                            if (depth != 0) {
                                throw new MergeException("Conditional pragma once in " + file);
                            }

                            includedOnce.add(file);
                            continue;
                        }
                    }

                    case "include" -> {
                        if (arg.startsWith("<") && arg.endsWith(">")) {
                            break;
                        }

                        if (depth != 0) {
                            throw new MergeException("Conditional include in " + file);
                        }

                        if (arg.length() < 3 || !arg.startsWith("\"") || arg.indexOf('"', 1) != arg.length() - 1) {
                            throw new MergeException("Unsupported include: " + line);
                        }

                        String path = arg.substring(1, arg.length() - 1);

                        dfs(file.getParent().resolve(path));
                        continue;
                    }
                }

                result.append(line).append('\n');
            }

            if (depth != 0) {
                throw new MergeException("Unclosed conditional block in " + file);
            }

        } finally {
            active.remove(file);
        }
    }
}