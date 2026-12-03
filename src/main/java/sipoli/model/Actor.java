package sipoli.model;

public record Actor(long userId, long adminId) {
    public static Actor from(User user) {
        long adminId = user.getProfileId() == null ? 0L : user.getProfileId();
        return new Actor(user.getId(), adminId);
    }

    /** Nilai NULL untuk kolom admin_id bila profil admin tidak tersedia. */
    public Long adminIdOrNull() {
        return adminId > 0 ? adminId : null;
    }
}
