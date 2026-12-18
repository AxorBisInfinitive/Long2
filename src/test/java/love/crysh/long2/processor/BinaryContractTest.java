package love.crysh.long2.processor;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.lang.reflect.TypeVariable;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import love.crysh.long2.util.interfaces.Binary;
import love.crysh.long2.util.interfaces.ImmutableBinary;
import love.crysh.long2.util.interfaces.MutableBinary;

class BinaryContractTest extends ProcessorTestSupport {
    private static final String BINARY_DECLARATIONS = """
            public static final love.crysh.long2.util.interfaces.Binary.Format FORMAT = null;
            public static Target of(long value) { return null; }
            public static Target of(float value) { return null; }
            public static Target of(double value) { return null; }
            public static Target of(java.lang.String value) { return null; }
            public static Target of(byte[] value) { return null; }
            public static Target of(love.crysh.long2.util.interfaces.Integral<?> value) { return null; }
            public static Target of(love.crysh.long2.util.interfaces.Binary<?> value) { return null; }
            public static boolean isValid(java.lang.String value) { return false; }
            """;
    private static final String IMMUTABLE_DECLARATIONS = BINARY_DECLARATIONS + """
            public static final Target ZERO = null;
            public static final Target NEGATIVE_ZERO = null;
            public static final Target ONE = null;
            public static final Target MIN_VALUE = null;
            public static final Target MIN_NORMAL = null;
            public static final Target MAX_VALUE = null;
            public static final Target POSITIVE_INFINITY = null;
            public static final Target NEGATIVE_INFINITY = null;
            public static final Target NaN = null;
            """;

    @Test
    void acceptsContractAndCrossFormatCallsWithoutNumericImplementation() throws IOException {
        assertCompiles(fixture(BINARY_DECLARATIONS) + fixture(BINARY_DECLARATIONS).replace("Target", "Peer") + """
                class Caller {
                    static Target convert(long integer, float single, double binary64,
                            love.crysh.long2.util.interfaces.Integral<?> wide, Peer peer) {
                        Target a = Target.of(integer);
                        Target b = Target.of(single);
                        Target c = Target.of(binary64);
                        Target d = Target.of(wide);
                        return Target.of(peer);
                    }
                    static <T extends love.crysh.long2.util.interfaces.Binary<T>> int compare(T left, T right) {
                        return switch (left.compareNumerically(right)) {
                            case LESS -> -1;
                            case EQUAL -> 0;
                            case GREATER -> 1;
                            case UNORDERED -> 2;
                        };
                    }
                    static <T extends love.crysh.long2.util.interfaces.Binary<T>> String format(T value, int digits) {
                        return value.toString(digits) + value.toScientificString(digits);
                    }
                    static byte[] bytes(love.crysh.long2.util.interfaces.Binary<?> value) {
                        return value.toBytes();
                    }
                    static Target restore(byte[] value) {
                        return Target.of(value);
                    }
                    static boolean valid(String value) {
                        return Target.isValid(value);
                    }
                    static <T extends love.crysh.long2.util.interfaces.Binary<T>> T ulp(T value) {
                        return value.ulp();
                    }
                }
                """);
    }

    @Test
    void acceptsMutableImplementationWithoutConstantsAndAsCrossFormatSource() throws IOException {
        assertCompiles(fixture(BINARY_DECLARATIONS, "", MutableBinary.class) + """
                class Caller {
                    static <T extends love.crysh.long2.util.interfaces.MutableBinary<T>> T update(T left, T right) {
                        return left.set(right).addAssign(right);
                    }
                    static void convert(Target source) {
                        love.crysh.long2.util.interfaces.Binary<?> value = source;
                        Target mutable = Target.of(value);
                        love.crysh.long2.binaries.binary256.Binary256 binary =
                                love.crysh.long2.binaries.binary256.Binary256.of(source);
                        love.crysh.long2.integrals.Int256 integer = love.crysh.long2.integrals.Int256.of(source);
                        love.crysh.long2.integrals.Int256 floor = love.crysh.long2.integrals.Int256.ofFloor(source);
                    }
                    static void interoperate(Target mutable,
                            love.crysh.long2.binaries.binary256.Binary256 immutable) {
                        mutable.add(immutable);
                        immutable.add(mutable);
                        mutable.addAssign(immutable);
                    }
                }
                """);
    }

    @Test
    void acceptsImplementationOfBothMarkersWithoutSpecialApRule() throws IOException {
        String source = fixture(IMMUTABLE_DECLARATIONS, "", ImmutableBinary.class)
                .replace("implements love.crysh.long2.util.interfaces.ImmutableBinary<Target>",
                        "implements love.crysh.long2.util.interfaces.ImmutableBinary<Target>, "
                                + "love.crysh.long2.util.interfaces.MutableBinary<Target>");
        StringBuilder combined = new StringBuilder(source);
        combined.setLength(combined.length() - 2);
        appendInstanceMethods(combined, MutableBinary.class, "");
        combined.append("}\n");
        assertCompiles(combined.toString());
    }

    @Test
    void immutableValuesCannotBeAssignedToMutableInterfaceVariables() throws IOException {
        Compilation result = compile("""
                class Caller {
                    static void check(love.crysh.long2.util.interfaces.ImmutableBinary<?> immutable) {
                        love.crysh.long2.util.interfaces.MutableBinary<?> value = immutable;
                    }
                }
                """, false, null);
        assertFalse(result.success(), result.messages());
        assertTrue(result.messages().contains("incompatible types")
                || result.messages().contains("not applicable")
                || result.messages().contains("cannot convert"), result.messages());
    }

    @Test
    void requiresFormatOnMutableImplementation() throws IOException {
        Compilation result = compile(fixture(BINARY_DECLARATIONS.replace(
                "public static final love.crysh.long2.util.interfaces.Binary.Format FORMAT = null;", ""), "", MutableBinary.class));
        assertFalse(result.success(), result.messages());
        assertTrue(result.messages().contains("must declare: public static love.crysh.long2.util.interfaces.Binary.Format FORMAT"),
                result.messages());
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "public static love.crysh.long2.util.interfaces.Binary<?> of(love.crysh.long2.util.interfaces.Binary<?> value) { return null; }"})
    void requiresMutableFactoryWithConcreteReturnType(String replacement) throws IOException {
        String declarations = BINARY_DECLARATIONS.replace(
                "public static Target of(love.crysh.long2.util.interfaces.Binary<?> value) { return null; }", replacement);
        assertMissingFactory(compile(fixture(declarations, "", MutableBinary.class)), "love.crysh.long2.util.interfaces.Binary<?>");
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "ZERO", "NEGATIVE_ZERO", "ONE", "MIN_VALUE", "MIN_NORMAL",
            "MAX_VALUE", "POSITIVE_INFINITY", "NEGATIVE_INFINITY", "NaN"
    })
    void immutableBinaryRequiresDirectConstants(String name) throws IOException {
        String declarations = IMMUTABLE_DECLARATIONS.lines()
                .filter(line -> !line.contains(" " + name + " ="))
                .collect(Collectors.joining("\n"));
        Compilation result = compile(fixture(declarations, "", ImmutableBinary.class));
        assertFalse(result.success(), result.messages());
        assertTrue(result.messages().contains("must declare: public static fixture.Target " + name),
                result.messages());
    }

    @ParameterizedTest
    @ValueSource(strings = {"long", "float", "double", "java.lang.String", "byte[]", "love.crysh.long2.util.interfaces.Integral<?>", "love.crysh.long2.util.interfaces.Binary<?>"})
    void rejectsMissingStaticFactory(String parameterType) throws IOException {
        String declarations = BINARY_DECLARATIONS.replace(
                "public static Target of(" + parameterType + " value) { return null; }", "");
        assertMissingFactory(compile(fixture(declarations)), parameterType);
    }

    @ParameterizedTest
    @ValueSource(strings = {"Target", "Object", "love.crysh.long2.util.interfaces.Binary", "love.crysh.long2.util.interfaces.Binary<Target>"})
    void rejectsChangedCrossFormatSourceType(String parameterType) throws IOException {
        String declarations = BINARY_DECLARATIONS.replace("of(love.crysh.long2.util.interfaces.Binary<?> value)",
                "of(" + parameterType + " value)");
        assertMissingFactory(compile(fixture(declarations)), "love.crysh.long2.util.interfaces.Binary<?>");
    }

    @Test
    void rejectsContractReturnTypeInsteadOfTargetType() throws IOException {
        String declarations = BINARY_DECLARATIONS.replace("Target of(love.crysh.long2.util.interfaces.Binary<?> value)",
                "love.crysh.long2.util.interfaces.Binary<?> of(love.crysh.long2.util.interfaces.Binary<?> value)");
        assertMissingFactory(compile(fixture(declarations)), "love.crysh.long2.util.interfaces.Binary<?>");
    }

    @Test
    void rejectsWrongFormatFieldType() throws IOException {
        Compilation result = compile(fixture(BINARY_DECLARATIONS.replace(
                "love.crysh.long2.util.interfaces.Binary.Format FORMAT", "Object FORMAT")));
        assertFalse(result.success(), result.messages());
        assertTrue(result.messages().contains("must declare: public static love.crysh.long2.util.interfaces.Binary.Format FORMAT"),
                result.messages());
    }

    @ParameterizedTest
    @ValueSource(strings = {"equals", "hashCode", "toString"})
    void requiresExplicitObjectMethodContracts(String methodName) throws IOException {
        for (Class<?> contract : new Class<?>[] {Binary.class, ImmutableBinary.class, MutableBinary.class}) {
            String declarations = contract == ImmutableBinary.class
                    ? IMMUTABLE_DECLARATIONS : BINARY_DECLARATIONS;
            Compilation result = compile(fixture(declarations, methodName, contract));
            assertFalse(result.success(), result.messages());
            assertTrue(result.messages().contains("must explicitly declare an instance method overriding:"), result.messages());
            assertTrue(result.messages().contains(methodName + "("), result.messages());
        }
    }

    private static void assertMissingFactory(Compilation result, String parameterType) {
        assertFalse(result.success(), result.messages());
        assertTrue(result.messages().contains("must declare: public static fixture.Target of(" + parameterType + " "),
                result.messages());
    }

    @ParameterizedTest
    @ValueSource(strings = {"missing", "wrongReturn", "wrongParameter", "inherited"})
    void requiresDirectStaticStringValidation(String variant) throws IOException {
        String declaration = "public static boolean isValid(java.lang.String value) { return false; }";
        String replacement = switch (variant) {
            case "wrongReturn" -> "public static java.lang.Boolean isValid(java.lang.String value) { return false; }";
            case "wrongParameter" -> "public static boolean isValid(java.lang.Object value) { return false; }";
            default -> "";
        };
        String source = fixture(BINARY_DECLARATIONS.replace(declaration, replacement));
        if (variant.equals("inherited")) {
            source = "class Base { " + declaration + " }\n"
                    + source.replace("class Target implements", "class Target extends Base implements");
        }
        Compilation result = compile(source);
        assertFalse(result.success(), result.messages());
        assertTrue(result.messages().contains("must declare: public static boolean isValid(java.lang.String "),
                result.messages());
    }

    @Test
    void requiresTheRawByteConversion() throws IOException {
        Compilation result = compile(fixture(BINARY_DECLARATIONS, "toBytes"));
        assertFalse(result.success(), result.messages());
        assertTrue(result.messages().contains("toBytes()"), result.messages());
    }

    @Test
    void requiresTheUlpInstanceMethod() throws IOException {
        Compilation result = compile(fixture(BINARY_DECLARATIONS, "ulp"));
        assertFalse(result.success(), result.messages());
        assertTrue(result.messages().contains("ulp()"), result.messages());
    }

    @ParameterizedTest
    @ValueSource(strings = {"toString", "toScientificString"})
    void requiresTheFixedFractionOverloads(String methodName) throws IOException {
        String declaration = "public java.lang.String " + methodName
                + "(int value0) { throw new UnsupportedOperationException(); }\n";
        String source = fixture(BINARY_DECLARATIONS);
        assertTrue(source.contains(declaration));
        Compilation result = compile(source.replace(declaration, ""));
        assertFalse(result.success(), result.messages());
        assertTrue(result.messages().contains(methodName + "(int)"), result.messages());
    }

    private static String fixture(String declarations) {
        return fixture(declarations, "");
    }

    private static String fixture(String declarations, String omittedMethod) {
        return fixture(declarations, omittedMethod, Binary.class);
    }

    private static String fixture(String declarations, String omittedMethod, Class<?> contract) {
        StringBuilder source = new StringBuilder("class Target implements ")
                .append(contract.getCanonicalName()).append("<Target> {\n");
        source.append(declarations);
        // 实例方法仅用于通过声明检查，调用即失败，避免把编译夹具误用作浮点实现。
        appendInstanceMethods(source, Binary.class, omittedMethod);
        if (contract == MutableBinary.class) {
            appendInstanceMethods(source, MutableBinary.class, omittedMethod);
        }
        return source.append("}\n").toString();
    }

    private static void appendInstanceMethods(StringBuilder source, Class<?> contract, String omittedMethod) {
        for (Method method : contract.getDeclaredMethods()) {
            if (!Modifier.isAbstract(method.getModifiers()) || method.isSynthetic()
                    || method.getName().equals(omittedMethod)) {
                continue;
            }
            source.append("public ");
            TypeVariable<Method>[] typeParameters = method.getTypeParameters();
            if (typeParameters.length > 0) {
                source.append('<');
                for (int i = 0; i < typeParameters.length; i++) {
                    if (i > 0) {
                        source.append(", ");
                    }
                    TypeVariable<Method> typeParameter = typeParameters[i];
                    source.append(typeParameter.getName());
                    Type[] bounds = typeParameter.getBounds();
                    if (bounds.length > 0) {
                        source.append(" extends ");
                        for (int j = 0; j < bounds.length; j++) {
                            if (j > 0) {
                                source.append(" & ");
                            }
                            source.append(typeName(bounds[j]));
                        }
                    }
                }
                source.append("> ");
            }
            source.append(typeName(method.getGenericReturnType())).append(' ')
                    .append(method.getName()).append('(');
            Type[] parameters = method.getGenericParameterTypes();
            for (int i = 0; i < parameters.length; i++) {
                if (i > 0) {
                    source.append(", ");
                }
                source.append(typeName(parameters[i], method)).append(" value").append(i);
            }
            source.append(") { throw new UnsupportedOperationException(); }\n");
        }
    }

    private static String typeName(Type type) {
        if (type instanceof TypeVariable<?>) {
            return "Target";
        }
        if (type instanceof Class<?> raw) {
            return raw.getCanonicalName();
        }
        if (type instanceof ParameterizedType) {
            return type.getTypeName();
        }
        throw new IllegalArgumentException("Unsupported fixture type: " + type);
    }

    private static String typeName(Type type, Method method) {
        if (type instanceof TypeVariable<?> variable
                && variable.getGenericDeclaration().equals(method)) {
            return variable.getName();
        }
        return typeName(type);
    }
}
