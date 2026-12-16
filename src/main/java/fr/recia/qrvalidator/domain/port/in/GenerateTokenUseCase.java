package fr.recia.qrvalidator.domain.port.in;

import fr.recia.qrvalidator.domain.model.Uid;

public interface GenerateTokenUseCase {
    GeneratedToken execute(Uid uid);

    record GeneratedToken(String token, String code, int expiresIn) {}
}
