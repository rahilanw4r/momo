package io.github.rahilanw4r.momo.ai.api

import io.github.rahilanw4r.momo.core.model.DestinationType
import io.github.rahilanw4r.momo.core.model.ProviderConfig

sealed interface RouteResult {
    data class Selected(val config: ProviderConfig) : RouteResult
    data class Rejected(val reason: String) : RouteResult
}

/**
 * Selects an eligible configured provider while enforcing ADR-006:
 * a local-only request must NEVER silently fall back to a cloud provider.
 */
object ProviderRouter {

    fun selectProvider(
        providers: List<ProviderConfig>,
        preferredProviderId: String? = null,
        localOnly: Boolean = false,
    ): RouteResult {
        val enabled = providers.filter { it.isEnabled }
        if (enabled.isEmpty()) {
            return RouteResult.Rejected("No enabled AI providers are configured.")
        }

        val candidates = if (localOnly) {
            enabled.filter {
                val dest = it.destinationType()
                dest == DestinationType.ON_DEVICE || dest == DestinationType.LOCAL_NETWORK
            }
        } else {
            enabled
        }

        if (localOnly && candidates.isEmpty()) {
            return RouteResult.Rejected(
                "Local-only mode is enabled, but no on-device or local-network provider is configured. Refusing to fall back to a cloud provider.",
            )
        }

        val preferred = preferredProviderId?.let { id -> candidates.firstOrNull { it.id == id } }
        if (preferred != null) return RouteResult.Selected(preferred)

        if (preferredProviderId != null && localOnly) {
            return RouteResult.Rejected(
                "The selected provider uses a cloud endpoint and cannot be used while local-only mode is enabled.",
            )
        }

        val defaultCandidate = candidates.firstOrNull { it.isDefault } ?: candidates.first()
        return RouteResult.Selected(defaultCandidate)
    }
}
