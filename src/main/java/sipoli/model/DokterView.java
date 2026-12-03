package sipoli.model;

/** DTO baca dokter untuk layar Datamaster (profil + akun login). */
public record DokterView(
        long id,
        long userId,
        String username,
        String nama,
        int poliId,
        String poli,
        String profesi,
        String noStr,
        String noHp,
        String email,
        boolean emailVerified,
        boolean active) {
}
