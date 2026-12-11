package love.crysh.long2.processor;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;

import org.junit.jupiter.api.Test;

class RequiredStaticMethodTest extends ProcessorTestSupport {
    @Test
    void onlyMarkedStaticMethodsAreContracts() throws IOException {
        assertCompiles("""
                interface Contract {
                    static void helper() {}
                    @RequiredStaticMethod
                    static Contract create(Contract value) { return null; }
                }
                class Impl implements Contract {
                    public static Impl create(Impl value) { return null; }
                }
                """);
    }

    @Test
    void requiresTheMarkedMethodWithoutAnInterfaceLevelMarker() throws IOException {
        var result = compile("""
                interface Contract {
                    @RequiredStaticMethod
                    static Contract create(Contract value) { return null; }
                }
                class Impl implements Contract {}
                """);
        assertFalse(result.success(), result.messages());
        assertTrue(result.messages().contains(
                "must declare: public static fixture.Impl create(fixture.Impl value)"), result.messages());
    }

    @Test
    void rejectsTheAnnotationOnAnInterfaceInstanceMethod() throws IOException {
        var result = compile("""
                interface Invalid {
                    @RequiredStaticMethod
                    void create();
                }
                """);
        assertFalse(result.success(), result.messages());
        assertTrue(result.messages().contains(
                "may only annotate public static non-private methods declared in interfaces"), result.messages());
    }

    @Test
    void rejectsTheAnnotationOnAClassMethod() throws IOException {
        var result = compile("""
                class Invalid {
                    @RequiredStaticMethod
                    public static void create() {}
                }
                """);
        assertFalse(result.success(), result.messages());
        assertTrue(result.messages().contains(
                "may only annotate public static non-private methods declared in interfaces"), result.messages());
    }
}
