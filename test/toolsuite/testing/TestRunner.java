package toolsuite.testing;

import java.io.IOException;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Discovers every compiled class whose name ends in "Test" under the given
 * class directory, runs each @Test method on a fresh instance, and exits
 * non-zero if any fail. Needs nothing beyond the JDK.
 */
public final class TestRunner {

    private TestRunner() {
    }

    public static void main(String[] args) throws Exception {
        Path root = Paths.get(args.length > 0 ? args[0] : "build/test-classes");
        int passed = 0;
        List<String> failures = new ArrayList<>();
        for (String className : discover(root)) {
            Class<?> type = Class.forName(className);
            for (Method method : testMethods(type)) {
                String name = type.getSimpleName() + "." + method.getName();
                long started = System.nanoTime();
                try {
                    method.invoke(type.getDeclaredConstructor().newInstance());
                    passed++;
                    System.out.printf("  pass  %s (%d ms)%n", name, (System.nanoTime() - started) / 1_000_000);
                } catch (InvocationTargetException e) {
                    failures.add(name + ": " + e.getCause());
                    System.out.printf("  FAIL  %s%n        %s%n", name, e.getCause());
                }
            }
        }
        System.out.printf("%n%d passed, %d failed%n", passed, failures.size());
        if (!failures.isEmpty()) {
            System.exit(1);
        }
    }

    private static List<String> discover(Path root) throws IOException {
        try (Stream<Path> files = Files.walk(root)) {
            return files
                    .map(path -> root.relativize(path).toString())
                    .filter(name -> name.endsWith("Test.class"))
                    .map(name -> name.substring(0, name.length() - ".class".length())
                            .replace('/', '.').replace('\\', '.'))
                    .sorted()
                    .collect(Collectors.toList());
        }
    }

    private static List<Method> testMethods(Class<?> type) {
        List<Method> methods = new ArrayList<>();
        for (Method method : type.getDeclaredMethods()) {
            if (method.isAnnotationPresent(Test.class) && Modifier.isPublic(method.getModifiers())) {
                methods.add(method);
            }
        }
        Collections.sort(methods, (a, b) -> a.getName().compareTo(b.getName()));
        return methods;
    }
}
