package ma.digitalhub.identity;

import ma.digitalhub.identity.dto.UserDto;
import ma.digitalhub.shared.error.NotFoundException;
import ma.digitalhub.shared.security.AuthHelper;
import ma.digitalhub.identity.repo.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
public class UserController {

    private final UserRepository userRepository;

    @GetMapping("/me")
    public UserDto me() {
        return userRepository.findById(AuthHelper.requireCurrent().userId())
                .map(UserMapper::toDto)
                .orElseThrow(() -> NotFoundException.of("user", "me"));
    }
}
