package com.myra.ai.ai

sealed class LocalIntent {
    object DateTimeQuery : LocalIntent()
    data class OpenSite(val label: String, val url: String) : LocalIntent()
    data class AddTask(val title: String) : LocalIntent()
    data class Remind(val title: String, val minutes: Int) : LocalIntent()
    data class Remember(val text: String) : LocalIntent()
}

/** Handles simple device-side commands locally (no AI call needed). Returns null to let the AI answer. */
object IntentRouter {
    private val sites = mapOf(
        "youtube" to "https://www.youtube.com",
        "google" to "https://www.google.com",
        "gmail" to "https://mail.google.com",
        "wikipedia" to "https://www.wikipedia.org",
        "github" to "https://github.com",
        "facebook" to "https://www.facebook.com",
        "instagram" to "https://www.instagram.com",
        "whatsapp" to "https://web.whatsapp.com",
        "twitter" to "https://x.com",
        "x" to "https://x.com",
        "reddit" to "https://www.reddit.com",
        "linkedin" to "https://www.linkedin.com",
        "maps" to "https://maps.google.com",
        "google maps" to "https://maps.google.com",
        "netflix" to "https://www.netflix.com",
        "amazon" to "https://www.amazon.com",
        "daraz" to "https://www.daraz.pk",
        "gemini" to "https://gemini.google.com",
        "google drive" to "https://drive.google.com",
        "drive" to "https://drive.google.com",
        "stack overflow" to "https://stackoverflow.com"
    )

    private val unit = "(?:minutes?|mins?|hours?|hrs?)"
    private val remindRx = Regex("^(?:please )?remind me (?:in (\\d+)\\s*($unit)\\s+)?to (.+?)(?:\\s+in (\\d+)\\s*($unit))?$")
    private val taskRx = Regex(
        "^(?:please )?(?:(?:add|create) (?:a )?(?:new )?(?:task|todo|to-do)(?: to| for)?\\s*[:\\-]?\\s*|new task\\s*[:\\-]?\\s*|task add karo\\s*[:\\-]?\\s*|(?:task|todo|to-do)\\s*:\\s*)(.+)$"
    )
    private val rememberRx = Regex(
        "^(?:please )?(?:remember that|remember:|yaad rakho ke|yaad rakho|yaad rakhna|save to memory)\\s+(.+)$",
        RegexOption.IGNORE_CASE
    )
    private val openRx1 = Regex("^(?:please )?(?:open|launch|go to|kholo|khol do|khol dein)\\s+(?:the )?(.+?)(?: website| site| please)?$")
    private val openRx2 = Regex("^(.+?)\\s+(?:kholo|khol do|khol dein|open karo|open kar do)$")
    private val domainRx = Regex("^[a-z0-9-]+(\\.[a-z0-9-]+)+(/\\S*)?$")
    private val dateTimeRx = Regex(
        "^(?:please )?(?:tell me )?(?:what(?:'s| is)? (?:the )?(?:current |today's )?(?:time|date)(?: and (?:time|date))?(?: is it)?|what time is it|what day is (?:it|today)|today's date|current (?:time|date)|time kya (?:hai|hua hai)|kitne baje (?:hain|hai|hue hain)|abhi (?:kya )?time (?:hai|hua hai)|aaj (?:ki )?tarikh (?:kya hai|batao)|aaj kaun sa din hai|time batao|date batao|time aur date batao)(?: please| now| right now)?$"
    )

    private fun minutes(num: String, u: String): Int {
        val n = num.toIntOrNull() ?: return 0
        return if (u.startsWith("h")) n * 60 else n
    }

    fun parse(raw: String): LocalIntent? {
        val t = raw.trim().replace('’', '\'').lowercase().trimEnd('.', '!', '?', ' ')
        if (t.isEmpty()) return null

        remindRx.matchEntire(t)?.let { m ->
            val g = m.groupValues
            val title = g[3].trim()
            val mins = when {
                g[1].isNotEmpty() -> minutes(g[1], g[2])
                g[4].isNotEmpty() -> minutes(g[4], g[5])
                else -> 0
            }
            if (title.isNotEmpty()) {
                return if (mins > 0) LocalIntent.Remind(title, mins) else LocalIntent.AddTask(title)
            }
        }
        taskRx.matchEntire(t)?.let { m ->
            val title = m.groupValues[1].trim()
            if (title.isNotEmpty()) return LocalIntent.AddTask(title)
        }
        rememberRx.matchEntire(raw.trim().replace('’', '\'').trimEnd('.', '!', ' '))?.let { m ->
            val text = m.groupValues[1].trim()
            if (text.isNotEmpty()) return LocalIntent.Remember(text)
        }
        val name = openRx1.matchEntire(t)?.groupValues?.get(1)?.trim()
            ?: openRx2.matchEntire(t)?.groupValues?.get(1)?.trim()
        if (name != null) {
            val clean = name.removePrefix("the ").trim()
            sites[clean]?.let { return LocalIntent.OpenSite(clean, it) }
            if (domainRx.matches(clean)) return LocalIntent.OpenSite(clean, "https://$clean")
        }
        if (dateTimeRx.matches(t)) return LocalIntent.DateTimeQuery
        return null
    }
}
