package love.crysh.long2.processor;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import javax.lang.model.element.TypeElement;
import javax.lang.model.type.DeclaredType;
import javax.lang.model.type.TypeMirror;
import javax.lang.model.util.Types;

/** Collects a concrete type's resolved supertype hierarchy once per type use. */
final class ContractHierarchy {
    private final Types types;

    ContractHierarchy(Types types) {
        this.types = types;
    }

    List<Supertype> of(TypeMirror implementation) {
        List<Supertype> result = new ArrayList<>();
        collect(implementation, new HashSet<>(), result);
        return List.copyOf(result);
    }

    private void collect(TypeMirror current, Set<String> visited, List<Supertype> result) {
        for (TypeMirror parentType : types.directSupertypes(current)) {
            if (!(parentType instanceof DeclaredType declared)
                    || !(declared.asElement() instanceof TypeElement parent)
                    || !visited.add(parentType.toString())) {
                continue;
            }

            result.add(new Supertype(declared, parent));
            collect(parentType, visited, result);
        }
    }

    record Supertype(DeclaredType declaredType, TypeElement element) {
    }
}
