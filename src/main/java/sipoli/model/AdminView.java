package sipoli.model;

/** DTO baca admin untuk layar Datamaster (profil + akun login). */
public record AdminView(
        long id,
        long userId,
        String username,
        String nama,
        String nimNip,
        boolean superAdmin,
        String noHp,
        String email,
        boolean emailVerified,
        boolean active) {
}
