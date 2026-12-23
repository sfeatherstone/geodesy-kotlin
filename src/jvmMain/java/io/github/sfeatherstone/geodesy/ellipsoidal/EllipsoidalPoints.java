package io.github.sfeatherstone.geodesy.ellipsoidal;

import io.github.sfeatherstone.geodesy.Dms;
import io.github.sfeatherstone.geodesy.DmsFormat;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Shorter ways to format an {@link EllipsoidalPoint} from Java, which has no optional parameters. Kotlin code should call
 * {@code point.format()} and {@code point.formatNumeric()} instead.
 */
public final class EllipsoidalPoints {
    private EllipsoidalPoints() {}

    /** Formats as decimal degrees with compass directions: {@code 51.4779° N, 000.0015° W}. */
    public static @NotNull String format(@NotNull EllipsoidalPoint point) {
        return format(point, DmsFormat.DEGREES);
    }

    /** Formats as degrees, minutes and/or seconds, with the usual number of decimals for the format. */
    public static @NotNull String format(@NotNull EllipsoidalPoint point, @NotNull DmsFormat format) {
        return format(point, format, format.getDefaultDecimals());
    }

    /** Formats as degrees, minutes and/or seconds, with the given number of decimals. */
    public static @NotNull String format(@NotNull EllipsoidalPoint point, @NotNull DmsFormat format, int decimals) {
        return format(point, format, decimals, null);
    }

    /** Formats as degrees, minutes and/or seconds, followed by the height if {@code heightDecimals} is not null. */
    public static @NotNull String format(
        @NotNull EllipsoidalPoint point, @NotNull DmsFormat format, int decimals, @Nullable Integer heightDecimals) {
        return point.format(format, decimals, heightDecimals, Dms.DEFAULT_SEPARATOR);
    }

    /** Formats as signed decimal degrees, to 4 decimals: {@code 51.4779, -0.0015}. */
    public static @NotNull String formatNumeric(@NotNull EllipsoidalPoint point) {
        return formatNumeric(point, 4);
    }

    /** Formats as signed decimal degrees, with the given number of decimals. */
    public static @NotNull String formatNumeric(@NotNull EllipsoidalPoint point, int decimals) {
        return point.formatNumeric(decimals, null);
    }
}
