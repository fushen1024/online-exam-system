package com.exam.common;

import java.time.LocalDateTime;

/** The earlier of a paper's personal limit and the current exam end is authoritative. */
public final class PaperDeadline {
    private PaperDeadline() {}

    public static LocalDateTime effective(LocalDateTime personal, LocalDateTime examEnd) {
        if (personal == null) return null;
        return examEnd != null && examEnd.isBefore(personal) ? examEnd : personal;
    }

    /** Returns null while the student still has time, or the canonical automatic reason. */
    public static String automaticReason(LocalDateTime personal, LocalDateTime examEnd, LocalDateTime now) {
        LocalDateTime cutoff = effective(personal, examEnd);
        if (cutoff != null && now.isBefore(cutoff)) return null;
        return personal != null && examEnd != null && examEnd.isBefore(personal)
                ? PaperStatus.SUBMIT_TEACHER_FORCE : PaperStatus.SUBMIT_TIMEOUT;
    }
}
