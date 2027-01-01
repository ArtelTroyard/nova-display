// Nova Display: written by Artel Troyard (ArtelTroyard). Builds on Dream Displays by arnodoelinger; LGPL-3.0.
package com.dreamdisplays.util

import org.semver4j.Semver

/**
 * A Nova Display version: `1.0.2`, `1.0.2-beta.4`, or `1.0.2.1` for the first hotfix of 1.0.2.
 *
 * [Semver] only knows three numbers and drops the [hotfix] one, so 1.0.2.1 would count as the same version
 * as 1.0.2 and nobody would be told about the hotfix.
 */
class ModVersion private constructor(private val base: Semver, private val hotfix: Int) : Comparable<ModVersion> {
    val isStable: Boolean get() = base.isStable

    override fun compareTo(other: ModVersion): Int = compareValuesBy(this, other, { it.base }, { it.hotfix })

    override fun equals(other: Any?): Boolean = other is ModVersion && base == other.base && hotfix == other.hotfix

    override fun hashCode(): Int = 31 * base.hashCode() + hotfix

    override fun toString(): String = if (hotfix > 0) "$base.$hotfix" else base.toString()

    companion object {
        private val HOTFIX = Regex("""^[vV]?[0-9]+\.[0-9]+\.[0-9]+\.([0-9]+)$""")

        /** @return the version in [raw] (a leading "v" is fine), or `null` if there is none. */
        fun parseOrNull(raw: String): ModVersion? {
            val base = Semver.coerce(raw) ?: return null
            return ModVersion(base, HOTFIX.find(raw)?.groupValues?.get(1)?.toIntOrNull() ?: 0)
        }
    }
}
