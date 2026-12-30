package io.github.rahilanw4r.momo.core.model

/**
 * The two forms of Momo, derived from persisted state rather than timers.
 * See docs/design/MASCOT.md.
 */
enum class MascotForm {
    COZY,
    ACTIVE,
}

enum class MascotState(val form: MascotForm, val label: String) {
    IDLE(MascotForm.COZY, "Momo"),
    LISTENING(MascotForm.COZY, "Listening"),
    THINKING(MascotForm.COZY, "Thinking"),
    HAPPY(MascotForm.COZY, "Ready"),
    CURIOUS(MascotForm.COZY, "Needs detail"),
    CONFUSED(MascotForm.COZY, "Unclear"),
    WAITING_FOR_APPROVAL(MascotForm.COZY, "Waiting for approval"),
    WORKING(MascotForm.ACTIVE, "Working"),
    PAUSED(MascotForm.COZY, "Paused"),
    COMPLETED(MascotForm.COZY, "Completed"),
    ERROR(MascotForm.COZY, "Error"),
    OFFLINE(MascotForm.COZY, "Offline");

    companion object {
        /**
         * Derives mascot state strictly from task status and verification state.
         * Unverified completion uses IDLE rather than COMPLETED (per MASCOT.md).
         */
        fun fromTask(status: TaskStatus, verified: Boolean = false): MascotState = when (status) {
            TaskStatus.CREATED, TaskStatus.QUEUED, TaskStatus.CANCELLED -> IDLE
            TaskStatus.PLANNING, TaskStatus.EXECUTING, TaskStatus.VERIFYING -> WORKING
            TaskStatus.WAITING_FOR_APPROVAL -> WAITING_FOR_APPROVAL
            TaskStatus.PAUSED -> PAUSED
            TaskStatus.COMPLETED -> if (verified) COMPLETED else IDLE
            TaskStatus.FAILED -> ERROR
        }
    }
}
