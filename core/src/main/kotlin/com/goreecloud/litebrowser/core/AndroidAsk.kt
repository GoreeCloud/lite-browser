package com.goreecloud.litebrowser.core

/** Which Android permissions still have to be asked for. */
object AndroidAsk {
    /**
     * Camera and microphone need everything asked for. For location, approximate alone is a complete answer:
     * once a person has chosen it, Lite Browser doesn't ask again for the precise one.
     */
    fun missing(wanted: List<String>, anyIsEnough: Boolean, held: (String) -> Boolean): List<String> =
        if (anyIsEnough && wanted.any(held)) emptyList() else wanted.filterNot(held)
}
