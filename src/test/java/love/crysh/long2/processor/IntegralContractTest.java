package love.crysh.long2.processor;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.lang.reflect.Type;
import java.lang.reflect.TypeVariable;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import love.crysh.long2.util.interfaces.Integral;

class IntegralContractTest extends ProcessorTestSupport {
    private static final String DECLARATIONS = """
            public static final love.crysh.long2.util.interfaces.Integral.Format FORMAT = null;
            public static final Target ZERO = null;
            public static final Target ONE = null;
            public static final Target MAX_VALUE = null;
            public static final Target MIN_VALUE = null;
            public static Target of(long value) { return null; }
            public static Target of(float value) { return null; }
            public static Target of(double value) { return null; }
            public static Target of(long[] value) { return null; }
            public static Target of(byte[] value) { return null; }
            public static Target of(love.crysh.long2.util.interfaces.Integral<?> value) { return null; }
            public static Target of(love.crysh.long2.util.interfaces.Binary<?> value) { return null; }
            public static Target parseInt(java.lang.String value) { return null; }
            public static Target parseHexInt(java.lang.String value) { return null; }
            public static boolean isValid(java.lang.String value) { return false; }
            public static boolean isHexValid(java.lang.String value) { return false; }
            """;

    @Test
    void acceptsTheNewStaticAndInstanceContracts() throws IOException {
        assertCompiles(fixture(DECLARATIONS, "") + """
                class Caller {
                    static Target restore(byte[] bytes) { return Target.of(bytes); }
                    static byte[] encode(love.crysh.long2.util.interfaces.Integral<?> value) { return value.toBytes(); }
                    static boolean decimal(String value) { return Target.isValid(value); }
                    static boolean hex(String value) { return Target.isHexValid(value); }
                    static love.crysh.long2.util.interfaces.Integral.Format format(love.crysh.long2.util.interfaces.Integral<?> value) { return value.format(); }
                    static Target integer(love.crysh.long2.util.interfaces.Integral<?> value) { return Target.of(value); }
                    static Target binary(love.crysh.long2.util.interfaces.Binary<?> value) { return Target.of(value); }
                    static int primitiveInt(love.crysh.long2.util.interfaces.Integral<?> value) { return value.toInt(); }
                    static long primitiveLong(love.crysh.long2.util.interfaces.Integral<?> value) { return value.toLong(); }
                    static float primitiveFloat(love.crysh.long2.util.interfaces.Integral<?> value) { return value.toFloat(); }
                    static Target fromFloat(float value) { return Target.of(value); }
                }
                """);
    }

    @ParameterizedTest
    @ValueSource(strings = {"bytes", "isValid", "isHexValid"})
    void rejectsMissingDirectStaticDeclarations(String member) throws IOException {
        String declaration = member.equals("bytes") ? "public static Target of(byte[] value) { return null; }"
                : "public static boolean " + member + "(java.lang.String value) { return false; }";
        Compilation result = compile(fixture(DECLARATIONS.replace(declaration, ""), ""));
        assertFalse(result.success(), result.messages());
        String signature = member.equals("bytes") ? "public static fixture.Target of(byte[] "
                : "public static boolean " + member + "(java.lang.String ";
        assertTrue(result.messages().contains("must declare: " + signature), result.messages());
    }

    @ParameterizedTest
    @ValueSource(strings = {"isValid", "isHexValid"})
    void rejectsBoxedBooleanInsteadOfPrimitive(String member) throws IOException {
        Compilation result = compile(fixture(DECLARATIONS.replace("boolean " + member + "(",
                "java.lang.Boolean " + member + "("), ""));
        assertFalse(result.success(), result.messages());
        assertTrue(result.messages().contains("public static boolean " + member + "("), result.messages());
    }

    @ParameterizedTest
    @ValueSource(strings = {"isValid", "isHexValid"})
    void rejectsInheritedStaticValidators(String member) throws IOException {
        String declaration = "public static boolean " + member + "(java.lang.String value) { return false; }";
        String source = "class Base { " + declaration + " }\n" + fixture(DECLARATIONS.replace(declaration, ""), "")
                .replace("class Target implements", "class Target extends Base implements");
        Compilation result = compile(source);
        assertFalse(result.success(), result.messages());
        assertTrue(result.messages().contains("public static boolean " + member + "("), result.messages());
    }

    @Test
    void rejectsVarargsInsteadOfTheByteArrayFactory() throws IOException {
        Compilation result = compile(fixture(DECLARATIONS.replace("of(byte[] value)", "of(byte... value)"), ""));
        assertFalse(result.success(), result.messages());
        assertTrue(result.messages().contains("public static fixture.Target of(byte[] "), result.messages());
    }

    @Test
    void requiresTheByteConversionInstanceMethod() throws IOException {
        Compilation result = compile(fixture(DECLARATIONS, "toBytes"));
        assertFalse(result.success(), result.messages());
        assertTrue(result.messages().contains("toBytes()"), result.messages());
    }

    @Test
    void requiresTheFormatInstanceMethod() throws IOException {
        Compilation result = compile(fixture(DECLARATIONS, "format"));
        assertFalse(result.success(), result.messages());
        assertTrue(result.messages().contains("format()"), result.messages());
    }

    @ParameterizedTest
    @ValueSource(strings = {"toInt", "toLong", "toFloat"})
    void requiresPrimitiveConversionInstanceMethods(String method) throws IOException {
        Compilation result = compile(fixture(DECLARATIONS, method));
        assertFalse(result.success(), result.messages());
        assertTrue(result.messages().contains(method + "()"), result.messages());
    }

    @ParameterizedTest
    @ValueSource(strings = {"missing", "inherited", "boxed", "wrongReturn"})
    void requiresADirectPrimitiveFloatFactory(String variant) throws IOException {
        String declaration = "public static Target of(float value) { return null; }";
        String replacement = switch (variant) {
            case "boxed" -> "public static Target of(java.lang.Float value) { return null; }";
            case "wrongReturn" -> "public static love.crysh.long2.util.interfaces.Integral<?> of(float value) { return null; }";
            default -> "";
        };
        String source = fixture(DECLARATIONS.replace(declaration, replacement), "");
        if (variant.equals("inherited")) {
            source = "class Base { " + declaration + " }\n"
                    + source.replace("class Target implements", "class Target extends Base implements");
        }
        assertMissingFactory(compile(source), "float");
    }

    @ParameterizedTest
    @ValueSource(strings = {"missing", "wrongType", "inherited"})
    void requiresTheDirectFormatConstant(String variant) throws IOException {
        String declaration = "public static final love.crysh.long2.util.interfaces.Integral.Format FORMAT = null;";
        String replacement = variant.equals("wrongType") ? "public static final Object FORMAT = null;" : "";
        String source = fixture(DECLARATIONS.replace(declaration, replacement), "");
        if (variant.equals("inherited")) {
            source = "class Base { " + declaration + " }\n"
                    + source.replace("class Target implements", "class Target extends Base implements");
        }
        Compilation result = compile(source);
        assertFalse(result.success(), result.messages());
        assertTrue(result.messages().contains("public static love.crysh.long2.util.interfaces.Integral.Format FORMAT"), result.messages());
    }

    @ParameterizedTest
    @ValueSource(strings = {"love.crysh.long2.util.interfaces.Integral<?>", "love.crysh.long2.util.interfaces.Binary<?>"})
    void requiresDirectInterfaceSourceFactories(String sourceType) throws IOException {
        String declaration = "public static Target of(" + sourceType + " value) { return null; }";
        Compilation missing = compile(fixture(DECLARATIONS.replace(declaration, ""), ""));
        assertMissingFactory(missing, sourceType);
        Compilation inherited = compile("class Base { " + declaration + " }\n"
                + fixture(DECLARATIONS.replace(declaration, ""), "")
                        .replace("class Target implements", "class Target extends Base implements"));
        assertMissingFactory(inherited, sourceType);
        Compilation wrongReturn = compile(fixture(DECLARATIONS.replace(declaration,
                declaration.replace("Target of(", "love.crysh.long2.util.interfaces.Integral<?> of(")), ""));
        assertMissingFactory(wrongReturn, sourceType);
    }

    @ParameterizedTest
    @ValueSource(strings = {"Target", "Object", "love.crysh.long2.util.interfaces.Integral", "love.crysh.long2.util.interfaces.Integral<Target>",
            "love.crysh.long2.integrals.Int256"})
    void preservesTheCompleteIntegerSourceInterface(String sourceType) throws IOException {
        Compilation result = compile(fixture(DECLARATIONS.replace("of(love.crysh.long2.util.interfaces.Integral<?> value)",
                "of(" + sourceType + " value)"), ""));
        assertMissingFactory(result, "love.crysh.long2.util.interfaces.Integral<?>");
    }

    @ParameterizedTest
    @ValueSource(strings = {"Object", "love.crysh.long2.util.interfaces.Binary", "love.crysh.long2.util.interfaces.Binary<love.crysh.long2.binaries.binary256.Binary256>",
            "love.crysh.long2.binaries.binary256.Binary256"})
    void requiresTheCompleteBinarySourceInterface(String sourceType) throws IOException {
        Compilation result = compile(fixture(DECLARATIONS.replace("of(love.crysh.long2.util.interfaces.Binary<?> value)",
                "of(" + sourceType + " value)"), ""));
        assertMissingFactory(result, "love.crysh.long2.util.interfaces.Binary<?>");
    }

    private static void assertMissingFactory(Compilation result, String sourceType) {
        assertFalse(result.success(), result.messages());
        assertTrue(result.messages().contains("must declare: public static fixture.Target of(" + sourceType + " "),
                result.messages());
    }

    private static String fixture(String declarations, String omittedMethod) {
        StringBuilder source = new StringBuilder("class Target implements love.crysh.long2.util.interfaces.Integral<Target> {\n");
        source.append(declarations);
        for (Method method : Integral.class.getMethods()) {
            if (!Modifier.isAbstract(method.getModifiers()) || method.isSynthetic()
                    || method.getName().equals(omittedMethod)) {
                continue;
            }
            source.append("public ").append(typeName(method.getGenericReturnType())).append(' ')
                    .append(method.getName()).append('(');
            Type[] parameters = method.getGenericParameterTypes();
            for (int i = 0; i < parameters.length; i++) {
                if (i != 0) {
                    source.append(", ");
                }
                source.append(typeName(parameters[i])).append(" value").append(i);
            }
            source.append(") { throw new UnsupportedOperationException(); }\n");
        }
        return source.append("}\n").toString();
    }

    private static String typeName(Type type) {
        if (type instanceof TypeVariable<?>) {
            return "Target";
        }
        if (type instanceof Class<?> raw) {
            return raw.getCanonicalName();
        }
        throw new IllegalArgumentException("Unsupported fixture type: " + type);
    }
}
