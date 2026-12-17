package ma.digitalhub.identity;

import ma.digitalhub.identity.dto.UserDto;

import java.util.LinkedHashSet;
import java.util.stream.Collectors;

/** DTO mapping for the identity module (kept explicit, no reflection). */
public final class UserMapper {

    private UserMapper() {
    }

    public static UserDto toDto(User user) {
        return new UserDto(
                user.getId(),
                user.getEmail(),
                user.getFullName(),
                user.getRoles().stream()
                        .map(role -> role.getName().name())
                        .collect(Collectors.toCollection(LinkedHashSet::new)),
                user.getCreatedAt());
    }
}
