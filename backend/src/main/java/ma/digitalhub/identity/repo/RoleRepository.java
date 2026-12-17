package ma.digitalhub.identity.repo;

import ma.digitalhub.identity.Role;
import ma.digitalhub.identity.RoleName;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface RoleRepository extends JpaRepository<Role, Short> {

    Optional<Role> findByName(RoleName name);
}
