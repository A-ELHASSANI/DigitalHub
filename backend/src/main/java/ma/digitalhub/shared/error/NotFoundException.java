package ma.digitalhub.shared.error;

import org.springframework.http.HttpStatus;

public class NotFoundException extends BusinessException {

    public NotFoundException(String code, String message) {
        super(HttpStatus.NOT_FOUND, code, message);
    }

    public static NotFoundException of(String entity, Object id) {
        return new NotFoundException(entity.toUpperCase() + "_NOT_FOUND",
                entity + " '" + id + "' was not found");
    }
}
