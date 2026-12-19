package dev.everbound.core.progression;

public record ProgressionTrack(int level, long progress) {
    public static final int MAX_LEVEL = 50;
    public static final ProgressionTrack INITIAL = new ProgressionTrack(0, 0);

    public ProgressionTrack {
        if (level < 0 || level > MAX_LEVEL) {
            throw new IllegalArgumentException("Track level must be between 0 and " + MAX_LEVEL);
        }
        if (progress < 0 || (level == MAX_LEVEL && progress != 0)) {
            throw new IllegalArgumentException("Progress must be nonnegative and zero at the maximum level");
        }
    }
}