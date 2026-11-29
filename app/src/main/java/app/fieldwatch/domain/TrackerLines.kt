package app.fieldwatch.domain

/** Copy for Tracker monitoring. English stays here. Packs carry the other languages. */
internal object TrackerLines {
    val all: List<EnglishLine> = listOf(
        en("settings.topic.tracker", "Tracker monitoring", LanguageSlot.CONTROL),
        en("tracker.follow", "Separated tag with you", LanguageSlot.CONTROL),
        en(
            "tracker.follow.note",
            "A tag that says it is away from its owner, heard for 30 minutes with no gap over 20 minutes, at 3 places at least 100 m apart. This needs Tag detections with GPS.",
            LanguageSlot.BODY,
        ),
        en("tracker.pass", "Ignore tags that pass by", LanguageSlot.CONTROL),
        en(
            "tracker.pass.note",
            "On a fast drive, with a High performance scan, the warning waits until the tag was heard for most of the 30 minutes. A slower drive still needs the 3 places. Otherwise the usual warning is used. The radio stays on the list.",
            LanguageSlot.BODY,
        ),
        en("tracker.trace", "Record separated hears", LanguageSlot.CONTROL),
        en(
            "tracker.trace.note",
            "Saves one line each time a separated tag is heard. The file stays on this phone.",
            LanguageSlot.BODY,
        ),
        en("tracker.places", "Heard at two places", LanguageSlot.CONTROL),
        en(
            "tracker.places.note",
            "A finder with a stable address that this phone hears at two stops. This needs Places. The list stays either way.",
            LanguageSlot.BODY,
        ),
        en(
            "tracker.voice.note",
            "Says separated tag with you, or heard at two places.",
            LanguageSlot.BODY,
        ),
        en(
            "tracker.separated.for",
            "A tracking tag says it is away from its owner. This phone has heard it for {minutes} minutes, at {places} places.",
            LanguageSlot.BODY,
        ),
        en(
            "tracker.seen.count",
            "A tracking tag was heard at {n} places where this phone was.",
            LanguageSlot.BODY,
        ),
        en(
            "tracker.seen.streets",
            "A tracking tag was heard at {places}, where this phone was.",
            LanguageSlot.BODY,
        ),
        en("tracker.also.places", "Also heard at {n} places.", LanguageSlot.BODY),
        en("tracker.open", "Open radio", LanguageSlot.CONTROL),
    )
}
